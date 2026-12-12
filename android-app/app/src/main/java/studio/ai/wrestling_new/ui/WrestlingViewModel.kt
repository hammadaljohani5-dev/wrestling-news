package studio.ai.wrestling_new.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Patterns
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.UnknownHostException
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import studio.ai.wrestling_new.BuildConfig
import studio.ai.wrestling_new.WrestlingApplication
import studio.ai.wrestling_new.data.ClipType
import studio.ai.wrestling_new.data.Comment
import studio.ai.wrestling_new.data.FeedFilterTab
import studio.ai.wrestling_new.data.FirebaseRestAuthException
import studio.ai.wrestling_new.data.NavTab
import studio.ai.wrestling_new.data.Post
import studio.ai.wrestling_new.data.PostCategory
import studio.ai.wrestling_new.data.PromotionFilter
import studio.ai.wrestling_new.data.PublicProfile
import studio.ai.wrestling_new.data.RestAuthSession
import studio.ai.wrestling_new.data.UserInteractions
import studio.ai.wrestling_new.data.WrestlingRepository
import studio.ai.wrestling_new.data.parseVideoLink

data class WrestlingUiState(
    val isDarkTheme: Boolean = true,
    val authLoading: Boolean = false,
    val showAuthDialog: Boolean = false,
    val currentProfile: PublicProfile? = null,
    val isAdmin: Boolean = false,
    val posts: List<Post> = emptyList(),
    val postsLoading: Boolean = true,
    val profiles: List<PublicProfile> = emptyList(),
    val interactions: UserInteractions = UserInteractions(),
    val navTab: NavTab = NavTab.HOME,
    val feedTab: FeedFilterTab = FeedFilterTab.LATEST,
    val selectedPromotion: PromotionFilter = PromotionFilter.ALL,
    val searchQuery: String = "",
    val viewedProfileId: String? = null,
    val activeCommentPost: Post? = null,
    val comments: List<Comment> = emptyList(),
    val commentsLoading: Boolean = false,
    val showComposeSheet: Boolean = false,
    val composeClipMode: Boolean = false,
    val uploadingMedia: Boolean = false,
    val publishingPost: Boolean = false,
    val seedingStarter: Boolean = false,
    val bannerMessage: String? = null,
    val authError: String? = null,
    val authNotice: String? = null,
    val authStep: String = "",
    val pendingVerificationEmail: String? = null,
    val appSha1: String = "",
    val appSha256: String = ""
)

class WrestlingViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("wn_prefs", Context.MODE_PRIVATE)
    private val auth: FirebaseAuth = WrestlingApplication.auth()
    private val repository = WrestlingRepository(application)

    private val _uiState = MutableStateFlow(
        WrestlingUiState(
            isDarkTheme = prefs.getBoolean("dark_theme", true),
            appSha1 = readAppFingerprint(application, "SHA-1"),
            appSha256 = readAppFingerprint(application, "SHA-256")
        )
    )
    val uiState: StateFlow<WrestlingUiState> = _uiState.asStateFlow()

    private var postsJob: Job? = null
    private var signInJob: Job? = null
    private var accountSyncJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            if (!user.isEmailVerified) {
                accountSyncJob?.cancel()
                if (signInJob?.isActive != true) {
                    _uiState.update {
                        it.copy(
                            currentProfile = null,
                            isAdmin = false,
                            interactions = UserInteractions(),
                            pendingVerificationEmail = user.email ?: "بريدك الإلكتروني",
                            authLoading = false,
                            authStep = ""
                        )
                    }
                }
                return@AuthStateListener
            }
            if (_uiState.value.currentProfile?.uid == user.uid) return@AuthStateListener
            accountSyncJob?.cancel()
            accountSyncJob = viewModelScope.launch {
                syncSignedInUser(user)
            }
        } else if (repository.restoreAuthSession() == null) {
            accountSyncJob?.cancel()
            _uiState.update {
                it.copy(
                    currentProfile = null,
                    isAdmin = false,
                    interactions = UserInteractions(),
                    pendingVerificationEmail = null
                )
            }
        }
    }

    private suspend fun syncSignedInUser(user: FirebaseUser) {
        syncUserAccount(user.uid) { repository.ensureUserAccount(user) }
    }

    private suspend fun syncRestSignedInUser(session: RestAuthSession) {
        syncUserAccount(session.uid) { repository.ensureRestUserAccount(session) }
    }

    private suspend fun syncUserAccount(
        uid: String,
        ensureAccount: suspend () -> Pair<PublicProfile, Boolean>
    ) {
        _uiState.update { it.copy(authStep = "جاري تجهيز ملفك الشخصي...") }
        try {
            withTimeout(25_000L) {
                coroutineScope {
                    val accountDeferred = async { ensureAccount() }
                    val interactionsDeferred = async {
                        runCatching { repository.fetchUserInteractions(uid) }
                            .getOrDefault(UserInteractions())
                    }
                    val (profile, admin) = accountDeferred.await()
                    val interactions = interactionsDeferred.await()
                    _uiState.update {
                        it.copy(
                            currentProfile = profile,
                            isAdmin = admin,
                            interactions = interactions,
                            showAuthDialog = false,
                            authLoading = false,
                            authStep = "",
                            authError = null,
                            authNotice = null,
                            pendingVerificationEmail = null
                        )
                    }
                    if (postsJob?.isActive != true || _uiState.value.posts.isEmpty()) {
                        subscribeToPosts()
                    } else {
                        repository.triggerPostsRefresh()
                    }
                    refreshProfiles()
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: TimeoutCancellationException) {
            _uiState.update {
                it.copy(
                    authLoading = false,
                    authStep = "",
                    authError = "استغرق تحميل بيانات الحساب وقتاً طويلاً. تحقق من الإنترنت وأعد المحاولة.",
                    bannerMessage = "استغرق تحميل بيانات الحساب وقتاً طويلاً."
                )
            }
        } catch (err: Exception) {
            val msg = err.localizedMessage ?: "تعذر تحميل الحساب."
            _uiState.update {
                it.copy(
                    authLoading = false,
                    authStep = "",
                    authError = msg,
                    bannerMessage = msg
                )
            }
        }
    }

    init {
        auth.addAuthStateListener(authListener)
        val savedRest = if (auth.currentUser == null) repository.restoreAuthSession() else null
        if (savedRest != null) {
            if (savedRest.emailVerified) {
                accountSyncJob = viewModelScope.launch {
                    syncRestSignedInUser(savedRest)
                }
            } else {
                _uiState.update { it.copy(pendingVerificationEmail = savedRest.email) }
            }
        }
        subscribeToPosts()
        refreshProfiles()
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
        postsJob?.cancel()
    }

    private fun subscribeToPosts() {
        postsJob?.cancel()
        postsJob = viewModelScope.launch {
            repository.observePublicPosts()
                .retryWhen { err, _ ->
                    val friendly = if (err is UnknownHostException ||
                        err.message?.contains("Unable to resolve host", ignoreCase = true) == true
                    ) {
                        "تعذر الوصول للخادم على هذه الشبكة. جرّب التبديل إلى بيانات الجوال أو إيقاف DNS الخاص."
                    } else {
                        err.message ?: "تعذر تحميل أخبار المصارعة."
                    }
                    _uiState.update {
                        it.copy(
                            postsLoading = false,
                            bannerMessage = friendly
                        )
                    }
                    delay(10_000L)
                    true
                }
                .catch { err ->
                    _uiState.update {
                        it.copy(
                            postsLoading = false,
                            bannerMessage = err.message ?: "تعذر تحميل أخبار المصارعة."
                        )
                    }
                }
                .collect { items ->
                    _uiState.update { state ->
                        val updatedCommentPost = state.activeCommentPost?.let { active ->
                            items.firstOrNull { it.postId == active.postId } ?: active
                        }
                        state.copy(
                            posts = items,
                            postsLoading = false,
                            bannerMessage = if (state.bannerMessage?.contains("الشبكة") == true) null else state.bannerMessage,
                            activeCommentPost = updatedCommentPost
                        )
                    }
                }
        }
    }

    private fun refreshProfiles() {
        viewModelScope.launch {
            runCatching { repository.fetchPublicProfiles(30) }
                .onSuccess { list -> _uiState.update { it.copy(profiles = list) } }
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        prefs.edit().putBoolean("dark_theme", next).apply()
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun setNavTab(tab: NavTab) {
        if (tab == NavTab.PROFILE && _uiState.value.currentProfile == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        _uiState.update {
            it.copy(
                navTab = tab,
                viewedProfileId = if (tab == NavTab.PROFILE && it.viewedProfileId == null) {
                    it.currentProfile?.uid
                } else {
                    it.viewedProfileId
                }
            )
        }
    }

    fun setFeedTab(tab: FeedFilterTab) {
        _uiState.update { it.copy(feedTab = tab) }
    }

    fun setPromotion(filter: PromotionFilter) {
        _uiState.update { it.copy(selectedPromotion = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openHashtag(tag: String) {
        _uiState.update {
            it.copy(searchQuery = tag, navTab = NavTab.EXPLORE)
        }
    }

    fun openAuthorProfile(uid: String) {
        _uiState.update {
            it.copy(viewedProfileId = uid, navTab = NavTab.PROFILE)
        }
    }

    fun openCompose(clipMode: Boolean) {
        if (_uiState.value.currentProfile == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        _uiState.update { it.copy(showComposeSheet = true, composeClipMode = clipMode) }
    }

    fun closeCompose() {
        _uiState.update { it.copy(showComposeSheet = false) }
    }

    fun openAuthDialog() {
        val unverifiedEmail = auth.currentUser?.takeIf { !it.isEmailVerified }?.email
            ?: repository.restoreAuthSession()?.takeIf { !it.emailVerified }?.email
        _uiState.update {
            it.copy(
                showAuthDialog = true,
                authError = null,
                authNotice = null,
                authStep = "",
                pendingVerificationEmail = unverifiedEmail
            )
        }
    }

    fun closeAuthDialog() {
        signInJob?.cancel()
        signInJob = null
        _uiState.update {
            it.copy(
                showAuthDialog = false,
                authLoading = false,
                authStep = "",
                authError = null,
                authNotice = null
            )
        }
    }

    fun signInWithEmail(email: String, password: String) {
        val cleanEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update { it.copy(authError = "أدخل بريداً إلكترونياً صحيحاً.", authNotice = null) }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(authError = "كلمة المرور يجب أن تكون 6 أحرف على الأقل.", authNotice = null) }
            return
        }
        signInJob?.cancel()
        signInJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authLoading = true,
                    authStep = "جاري تسجيل الدخول بالبريد الإلكتروني...",
                    authError = null,
                    authNotice = null,
                    bannerMessage = null
                )
            }
            var completed = false
            try {
                val session = withTimeout(25_000L) {
                    repository.restSignInWithEmail(cleanEmail, password)
                }
                if (!session.emailVerified) {
                    _uiState.update {
                        it.copy(
                            pendingVerificationEmail = session.email,
                            authNotice = "حسابك بانتظار التفعيل. تم إرسال رابط التفعيل إلى ${session.email}."
                        )
                    }
                    return@launch
                }
                accountSyncJob?.cancel()
                syncRestSignedInUser(session)
                completed = true
            } catch (cancel: CancellationException) {
                if (cancel is TimeoutCancellationException) {
                    _uiState.update { it.copy(authError = "استغرق الاتصال وقتاً طويلاً. تحقق من الإنترنت وأعد المحاولة.") }
                } else {
                    throw cancel
                }
            } catch (err: Exception) {
                _uiState.update { it.copy(authError = mapEmailAuthError(err)) }
            } finally {
                if (!completed) {
                    _uiState.update { it.copy(authLoading = false, authStep = "") }
                }
            }
        }
    }

    fun signUpWithEmail(displayName: String, email: String, password: String) {
        val cleanName = displayName.trim().ifEmpty { "مشجع مصارعة" }
        val cleanEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update { it.copy(authError = "أدخل بريداً إلكترونياً صحيحاً.", authNotice = null) }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(authError = "كلمة المرور يجب أن تكون 6 أحرف على الأقل.", authNotice = null) }
            return
        }
        signInJob?.cancel()
        signInJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authLoading = true,
                    authStep = "جاري إنشاء الحساب وإرسال رابط التفعيل...",
                    authError = null,
                    authNotice = null,
                    bannerMessage = null
                )
            }
            try {
                val session = withTimeout(25_000L) {
                    repository.restSignUpWithEmail(cleanName, cleanEmail, password)
                }
                _uiState.update {
                    it.copy(
                        pendingVerificationEmail = session.email,
                        authNotice = "تم إنشاء الحساب وإرسال رابط التفعيل إلى ${session.email}. افتح الرسالة واضغط الرابط ثم اضغط «تحققت من بريدي — دخول الآن»."
                    )
                }
            } catch (cancel: CancellationException) {
                if (cancel is TimeoutCancellationException) {
                    _uiState.update { it.copy(authError = "استغرق الاتصال وقتاً طويلاً. تحقق من الإنترنت وأعد المحاولة.") }
                } else {
                    throw cancel
                }
            } catch (err: Exception) {
                _uiState.update { it.copy(authError = mapEmailAuthError(err)) }
            } finally {
                _uiState.update { it.copy(authLoading = false, authStep = "") }
            }
        }
    }

    fun verifyEmailAndContinue() {
        signInJob?.cancel()
        signInJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authLoading = true,
                    authStep = "جاري التحقق من تفعيل البريد...",
                    authError = null,
                    authNotice = null
                )
            }
            var completed = false
            try {
                val session = withTimeout(20_000L) {
                    repository.restVerifyEmailAndRefresh()
                }
                if (session == null) {
                    _uiState.update {
                        it.copy(
                            pendingVerificationEmail = null,
                            authError = "انتهت الجلسة، سجل الدخول بالبريد مرة أخرى."
                        )
                    }
                    return@launch
                }
                if (session.emailVerified) {
                    accountSyncJob?.cancel()
                    syncRestSignedInUser(session)
                    completed = true
                } else {
                    _uiState.update {
                        it.copy(
                            authError = "لم يتم تأكيد البريد بعد. افتح رسالة التفعيل في بريدك (تحقق أيضاً من مجلد Spam) واضغط الرابط ثم أعد المحاولة."
                        )
                    }
                }
            } catch (cancel: CancellationException) {
                if (cancel is TimeoutCancellationException) {
                    _uiState.update { it.copy(authError = "انتهت مهلة التحقق. تأكد من الإنترنت وجرّب مرة أخرى.") }
                } else {
                    throw cancel
                }
            } catch (err: Exception) {
                _uiState.update { it.copy(authError = mapEmailAuthError(err)) }
            } finally {
                if (!completed) {
                    _uiState.update { it.copy(authLoading = false, authStep = "") }
                }
            }
        }
    }

    fun resendVerificationEmail() {
        signInJob?.cancel()
        signInJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authLoading = true,
                    authStep = "جاري إعادة إرسال رابط التفعيل...",
                    authError = null,
                    authNotice = null
                )
            }
            try {
                withTimeout(20_000L) {
                    repository.restResendVerificationEmail()
                }
                val targetEmail = _uiState.value.pendingVerificationEmail ?: "بريدك"
                _uiState.update {
                    it.copy(authNotice = "تمت إعادة إرسال رابط التفعيل إلى $targetEmail.")
                }
            } catch (cancel: CancellationException) {
                if (cancel is TimeoutCancellationException) {
                    _uiState.update { it.copy(authError = "تعذر إرسال الرابط بسبب بطء الاتصال.") }
                } else {
                    throw cancel
                }
            } catch (err: Exception) {
                _uiState.update { it.copy(authError = mapEmailAuthError(err)) }
            } finally {
                _uiState.update { it.copy(authLoading = false, authStep = "") }
            }
        }
    }

    fun cancelPendingVerification() {
        repository.clearAuthSession()
        auth.signOut()
        _uiState.update {
            it.copy(
                pendingVerificationEmail = null,
                authError = null,
                authNotice = null,
                authStep = "",
                authLoading = false
            )
        }
    }

    fun sendPasswordReset(email: String) {
        val cleanEmail = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _uiState.update { it.copy(authError = "اكتب بريدك الإلكتروني أولاً ثم اضغط «نسيت كلمة المرور؟».", authNotice = null) }
            return
        }
        signInJob?.cancel()
        signInJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authLoading = true,
                    authStep = "جاري إرسال رابط استعادة كلمة المرور...",
                    authError = null,
                    authNotice = null
                )
            }
            try {
                withTimeout(20_000L) {
                    repository.restSendPasswordReset(cleanEmail)
                }
                _uiState.update {
                    it.copy(authNotice = "تم إرسال رابط تغيير كلمة المرور إلى $cleanEmail.")
                }
            } catch (cancel: CancellationException) {
                if (cancel is TimeoutCancellationException) {
                    _uiState.update { it.copy(authError = "استغرق الإرسال وقتاً طويلاً. جرّب مرة أخرى.") }
                } else {
                    throw cancel
                }
            } catch (err: Exception) {
                _uiState.update { it.copy(authError = mapEmailAuthError(err)) }
            } finally {
                _uiState.update { it.copy(authLoading = false, authStep = "") }
            }
        }
    }

    private fun mapEmailAuthError(err: Exception): String {
        val restCode = (err as? FirebaseRestAuthException)?.code.orEmpty()
        val sdkCode = (err as? FirebaseAuthException)?.errorCode.orEmpty()
        val code = restCode.ifBlank { sdkCode }
        val msg = err.localizedMessage.orEmpty()
        return when {
            code.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                code.contains("PASSWORD_LOGIN_DISABLED", ignoreCase = true) ||
                msg.contains("PASSWORD_LOGIN_DISABLED", ignoreCase = true) ->
                "تسجيل الدخول بالبريد الإلكتروني غير مفعّل بعد في Firebase. فعّل خيار Email/Password في Authentication ثم أعد المحاولة."
            code.contains("INVALID_EMAIL", ignoreCase = true) ->
                "صيغة البريد الإلكتروني غير صحيحة."
            code.contains("WRONG_PASSWORD", ignoreCase = true) ||
                code.contains("INVALID_PASSWORD", ignoreCase = true) ||
                code.contains("INVALID_CREDENTIAL", ignoreCase = true) ||
                code.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ->
                "البريد الإلكتروني أو كلمة المرور غير صحيحة."
            code.contains("USER_NOT_FOUND", ignoreCase = true) ||
                code.contains("EMAIL_NOT_FOUND", ignoreCase = true) ->
                "لا يوجد حساب مسجّل بهذا البريد. اختر «حساب جديد» لإنشاء حساب."
            code.contains("EMAIL_ALREADY_IN_USE", ignoreCase = true) ||
                code.contains("EMAIL_EXISTS", ignoreCase = true) ->
                "هذا البريد مسجّل مسبقاً. اختر «تسجيل الدخول» وأدخل كلمة المرور."
            code.contains("WEAK_PASSWORD", ignoreCase = true) ->
                "كلمة المرور ضعيفة، استخدم 6 أحرف على الأقل."
            code.contains("TOO_MANY_REQUESTS", ignoreCase = true) ||
                code.contains("TOO_MANY_ATTEMPTS", ignoreCase = true) ->
                "محاولات كثيرة متتالية، انتظر لحظة ثم أعد المحاولة."
            err is FirebaseNetworkException ||
                err is UnknownHostException ||
                msg.contains("network", ignoreCase = true) ||
                msg.contains("resolve host", ignoreCase = true) ->
                "تعذر الاتصال بخادم التسجيل من هذه الشبكة. تأكد من الإنترنت أو جرّب التبديل بين الواي فاي وبيانات الجوال."
            msg.isNotBlank() ->
                "تعذر تسجيل الدخول: $msg"
            else ->
                "تعذر إتمام العملية عبر البريد الإلكتروني."
        }
    }

    @Suppress("DEPRECATION")
    fun buildGoogleSignInIntent(context: Context): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .requestEmail()
            .build()
        val host = context.findActivity() ?: context
        return GoogleSignIn.getClient(host, gso).signInIntent
    }

    fun beginGoogleSignInLoading() {
        signInJob?.cancel()
        _uiState.update {
            it.copy(
                authLoading = true,
                authStep = "جاري فتح نافذة حسابات Google...",
                authError = null,
                bannerMessage = null
            )
        }
        signInJob = viewModelScope.launch {
            delay(15_000L)
            _uiState.update {
                if (it.authLoading) {
                    it.copy(
                        authLoading = false,
                        authStep = "",
                        authError = "تأخرت استجابة Google على هذا الجهاز. اضغط زر «الدخول عبر المتصفح (بديل سريع)» بالأسفل."
                    )
                } else {
                    it
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    fun handleGoogleSignInResult(resultCode: Int, data: Intent?) {
        signInJob?.cancel()
        signInJob = viewModelScope.launch {
            if (resultCode != Activity.RESULT_OK && data == null) {
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        authStep = "",
                        authError = "تم إلغاء اختيار حساب Google."
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    authLoading = true,
                    authStep = "جاري تأكيد الحساب مع Firebase...",
                    authError = null,
                    bannerMessage = null
                )
            }
            try {
                val task = GoogleSignIn.getSignedInAccountFromIntent(data)
                val account = task.getResult(ApiException::class.java)
                val idToken = account?.idToken
                if (idToken.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(authError = "تعذر الحصول على رمز دخول Google. اضغط زر «الدخول عبر المتصفح (بديل سريع)».")
                    }
                    return@launch
                }
                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = withTimeout(15_000L) {
                    auth.signInWithCredential(firebaseCred).await()
                }
                val signedInUser = authResult.user ?: auth.currentUser
                if (signedInUser != null) {
                    accountSyncJob?.cancel()
                    syncSignedInUser(signedInUser)
                } else {
                    _uiState.update { it.copy(authError = "تعذر إتمام المصادقة مع Firebase.") }
                }
            } catch (apiEx: ApiException) {
                val msg = when (apiEx.statusCode) {
                    CommonStatusCodes.CANCELED,
                    GoogleSignInStatusCodes.SIGN_IN_CANCELLED -> "تم إلغاء اختيار حساب Google."
                    CommonStatusCodes.NETWORK_ERROR -> "تعذر الاتصال بالإنترنت. تحقق من الشبكة وجرب مرة أخرى."
                    CommonStatusCodes.DEVELOPER_ERROR ->
                        "خطأ ربط بصمة التطبيق (SHA-1) في Firebase (كود 10). استخدم زر «الدخول عبر المتصفح (بديل سريع)» بالأسفل."
                    else ->
                        "لم يكتمل تسجيل الدخول عبر Google (كود ${apiEx.statusCode}). جرّب زر «الدخول عبر المتصفح (بديل سريع)»."
                }
                _uiState.update { it.copy(authError = msg) }
            } catch (_: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(authError = "استغرق الاتصال بـ Firebase وقتاً طويلاً. جرّب «الدخول عبر المتصفح (بديل سريع)».")
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (err: Exception) {
                val detail = err.localizedMessage?.takeIf { it.isNotBlank() } ?: err.javaClass.simpleName
                _uiState.update { it.copy(authError = "تعذر تسجيل الدخول: $detail") }
            } finally {
                _uiState.update { it.copy(authLoading = false, authStep = "") }
            }
        }
    }

    fun signInWithGoogleSmart(activityContext: Context) {
        val activity = activityContext.findActivity() ?: run {
            _uiState.update { it.copy(authError = "تعذر فتح نافذة تسجيل الدخول على هذا الجهاز.") }
            return
        }
        signInJob?.cancel()
        signInJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    authLoading = true,
                    authStep = "جاري فتح صفحة تسجيل الدخول بحساب Google...",
                    authError = null,
                    bannerMessage = null
                )
            }
            var completed = false
            try {
                val existingUser = auth.currentUser
                if (existingUser != null) {
                    accountSyncJob?.cancel()
                    syncSignedInUser(existingUser)
                    completed = true
                    return@launch
                }

                // Step 1: Try Firebase Browser OAuth (GenericIdpActivity) first
                val oauthResult = runCatching {
                    val provider = OAuthProvider.newBuilder("google.com")
                        .addCustomParameter("prompt", "select_account")
                        .build()
                    val pendingResult = runCatching {
                        auth.pendingAuthResult?.let { withTimeout(6_000L) { it.await() } }
                    }.getOrNull()
                    pendingResult ?: withTimeout(90_000L) {
                        auth.startActivityForSignInWithProvider(activity, provider).await()
                    }
                }

                val oauthErr = oauthResult.exceptionOrNull()
                if (oauthErr is CancellationException && oauthErr !is TimeoutCancellationException) {
                    throw oauthErr
                }

                val oauthUser = oauthResult.getOrNull()?.user ?: auth.currentUser
                if (oauthUser != null) {
                    accountSyncJob?.cancel()
                    syncSignedInUser(oauthUser)
                    completed = true
                    return@launch
                }

                // Step 2: Rescue fallback via native Credential Manager (only if OAuth didn't succeed)
                val rawOauth = oauthErr?.localizedMessage.orEmpty()
                if (!rawOauth.contains("headful", ignoreCase = true)) {
                    _uiState.update {
                        it.copy(authStep = "جاري محاولة الدخول المباشر بحساب Google...")
                    }
                    val credentialUser = tryCredentialManagerSignIn(activity)
                    if (credentialUser != null) {
                        accountSyncJob?.cancel()
                        syncSignedInUser(credentialUser)
                        completed = true
                        return@launch
                    }
                }

                if (oauthErr is TimeoutCancellationException) {
                    _uiState.update {
                        it.copy(authError = "انتهت مهلة تسجيل الدخول. تأكد من الإنترنت وجرّب مرة أخرى.")
                    }
                } else {
                    val friendly = when {
                        rawOauth.contains("certificate hash", ignoreCase = true) ||
                            rawOauth.contains("INVALID_CERT_HASH", ignoreCase = true) ->
                            "بصمة التطبيق (SHA-1) غير مسجّلة أو غير مطابقة في Firebase للتطبيق (studio.ai.wrestling_new). انسخ البصمة بالأسفل وأضفها في إعدادات التطبيق داخل Firebase ثم اضغط حفظ."
                        rawOauth.contains("canceled", ignoreCase = true) ||
                            rawOauth.contains("cancelled", ignoreCase = true) ->
                            "لم يكتمل تسجيل الدخول عبر المتصفح. إذا ظهرت صفحة خطأ في المتصفح جرّب بيانات الجوال (4G/5G) أو إيقاف DNS الخاص ثم أعد المحاولة."
                        rawOauth.contains("headful", ignoreCase = true) ->
                            "نافذة تسجيل الدخول مفتوحة بالفعل، أكمل تسجيل الدخول أو أعد المحاولة بعد لحظة."
                        rawOauth.contains("network", ignoreCase = true) ||
                            rawOauth.contains("resolve host", ignoreCase = true) ->
                            "تعذر الاتصال بخادم المصادقة من هذه الشبكة. جرّب التبديل إلى بيانات الجوال (4G/5G) أو إيقاف DNS الخاص."
                        rawOauth.isNotBlank() ->
                            "تعذر تسجيل الدخول: $rawOauth"
                        else ->
                            "تعذر إتمام تسجيل الدخول بحساب Google."
                    }
                    _uiState.update { it.copy(authError = friendly) }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (err: Exception) {
                val raw = err.localizedMessage.orEmpty()
                _uiState.update {
                    it.copy(authError = "تعذر تسجيل الدخول: ${raw.ifBlank { err.javaClass.simpleName }}")
                }
            } finally {
                if (!completed) {
                    _uiState.update { it.copy(authLoading = false, authStep = "") }
                }
            }
        }
    }

    private suspend fun tryCredentialManagerSignIn(activity: Activity): FirebaseUser? {
        return try {
            val credentialManager = CredentialManager.create(activity)
            val signInOption = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                .build()
            val primaryRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val result = try {
                withTimeout(15_000L) {
                    credentialManager.getCredential(
                        context = activity,
                        request = primaryRequest
                    )
                }
            } catch (_: NoCredentialException) {
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                withTimeout(15_000L) {
                    credentialManager.getCredential(
                        context = activity,
                        request = fallbackRequest
                    )
                }
            }

            val cred = result.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleTokenCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleTokenCred.idToken, null)
                val authResult = withTimeout(15_000L) {
                    auth.signInWithCredential(firebaseCred).await()
                }
                authResult.user ?: auth.currentUser
            } else {
                null
            }
        } catch (cancel: CancellationException) {
            if (cancel is TimeoutCancellationException) null else throw cancel
        } catch (_: Exception) {
            null
        }
    }

    fun signInWithGoogleWebFallback(activityContext: Context) {
        signInWithGoogleSmart(activityContext)
    }

    fun signInWithGoogle(activityContext: Context) {
        signInJob?.cancel()
        signInJob = viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null, bannerMessage = null) }
            val hostContext = activityContext.findActivity() ?: activityContext
            try {
                val credentialManager = CredentialManager.create(hostContext)
                val signInOption = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                    .build()
                val primaryRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()

                val result = try {
                    withTimeout(25_000L) {
                        credentialManager.getCredential(
                            context = hostContext,
                            request = primaryRequest
                        )
                    }
                } catch (_: NoCredentialException) {
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    withTimeout(20_000L) {
                        credentialManager.getCredential(
                            context = hostContext,
                            request = fallbackRequest
                        )
                    }
                }

                val cred = result.credential
                if (cred is CustomCredential &&
                    cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleTokenCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val firebaseCred = GoogleAuthProvider.getCredential(googleTokenCred.idToken, null)
                    val authResult = withTimeout(15_000L) {
                        auth.signInWithCredential(firebaseCred).await()
                    }
                    val signedInUser = authResult.user ?: auth.currentUser
                    if (signedInUser != null) {
                        accountSyncJob?.cancel()
                        syncSignedInUser(signedInUser)
                    } else {
                        _uiState.update { it.copy(authError = "تعذر إتمام المصادقة مع Firebase.") }
                    }
                } else {
                    _uiState.update { it.copy(authError = "تعذر الحصول على رمز دخول Google.") }
                }
            } catch (_: GetCredentialCancellationException) {
                _uiState.update { it.copy(authError = "تم إلغاء اختيار حساب Google.") }
            } catch (_: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(
                        authError = "استغرق الاتصال بخدمات Google وقتاً طويلاً. تأكد من الإنترنت وجرّب مرة أخرى."
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (err: Exception) {
                val detail = err.localizedMessage?.takeIf { it.isNotBlank() } ?: err.javaClass.simpleName
                _uiState.update {
                    it.copy(
                        authError = "لم يكتمل تسجيل الدخول عبر Google. تأكد من تفعيل Google في Firebase Authentication ومطابقة بصمة SHA-1.\n\nالتفاصيل: $detail"
                    )
                }
            } finally {
                _uiState.update { it.copy(authLoading = false) }
            }
        }
    }

    fun signOut() {
        accountSyncJob?.cancel()
        repository.clearAuthSession()
        auth.signOut()
        _uiState.update {
            val base = it.copy(
                currentProfile = null,
                isAdmin = false,
                interactions = UserInteractions(),
                pendingVerificationEmail = null
            )
            if (base.navTab == NavTab.BOOKMARKS ||
                (base.navTab == NavTab.PROFILE && base.viewedProfileId == it.currentProfile?.uid)
            ) {
                base.copy(navTab = NavTab.HOME, viewedProfileId = null)
            } else {
                base
            }
        }
    }

    fun toggleLike(post: Post) {
        val profile = _uiState.value.currentProfile ?: run {
            openAuthDialog()
            return
        }
        val prev = _uiState.value.interactions
        val liked = prev.likedIds.contains(post.postId)
        val nextLiked = if (liked) prev.likedIds - post.postId else prev.likedIds + post.postId
        _uiState.update { it.copy(interactions = prev.copy(likedIds = nextLiked)) }

        viewModelScope.launch {
            runCatching { repository.toggleLike(post.postId, profile.uid, liked) }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            interactions = prev,
                            bannerMessage = err.message ?: "تعذر تحديث الإعجاب."
                        )
                    }
                }
        }
    }

    fun toggleRepost(post: Post) {
        val profile = _uiState.value.currentProfile ?: run {
            openAuthDialog()
            return
        }
        val prev = _uiState.value.interactions
        val reposted = prev.repostedIds.contains(post.postId)
        val nextReposted = if (reposted) prev.repostedIds - post.postId else prev.repostedIds + post.postId
        _uiState.update { it.copy(interactions = prev.copy(repostedIds = nextReposted)) }

        viewModelScope.launch {
            runCatching { repository.toggleRepost(post.postId, profile.uid, reposted) }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            interactions = prev,
                            bannerMessage = err.message ?: "تعذر تحديث إعادة النشر."
                        )
                    }
                }
        }
    }

    fun toggleBookmark(post: Post) {
        val profile = _uiState.value.currentProfile ?: run {
            openAuthDialog()
            return
        }
        val prev = _uiState.value.interactions
        val bookmarked = prev.bookmarkedIds.contains(post.postId)
        val nextBookmarked = if (bookmarked) prev.bookmarkedIds - post.postId else prev.bookmarkedIds + post.postId
        _uiState.update { it.copy(interactions = prev.copy(bookmarkedIds = nextBookmarked)) }

        viewModelScope.launch {
            runCatching { repository.toggleBookmark(post.postId, profile.uid, bookmarked) }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            interactions = prev,
                            bannerMessage = err.message ?: "تعذر تحديث المحفوظات."
                        )
                    }
                }
        }
    }

    fun deletePost(post: Post) {
        val uid = _uiState.value.currentProfile?.uid ?: return
        viewModelScope.launch {
            runCatching { repository.deletePost(post, uid) }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.message ?: "تعذر حذف المنشور.") }
                }
        }
    }

    fun togglePin(post: Post) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            runCatching { repository.togglePinPost(post) }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.message ?: "تعذر تحديث التثبيت.") }
                }
        }
    }

    fun toggleFollow(targetUid: String) {
        val profile = _uiState.value.currentProfile ?: run {
            openAuthDialog()
            return
        }
        if (profile.uid == targetUid) return
        val prev = _uiState.value.interactions
        val following = prev.followingIds.contains(targetUid)
        val nextFollowing = if (following) prev.followingIds - targetUid else prev.followingIds + targetUid
        _uiState.update { it.copy(interactions = prev.copy(followingIds = nextFollowing)) }

        viewModelScope.launch {
            runCatching {
                repository.toggleFollow(profile.uid, targetUid, following)
                refreshProfiles()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        interactions = prev,
                        bannerMessage = err.message ?: "تعذر تحديث المتابعة."
                    )
                }
            }
        }
    }

    fun openComments(post: Post) {
        _uiState.update {
            it.copy(activeCommentPost = post, comments = emptyList(), commentsLoading = true)
        }
        viewModelScope.launch {
            runCatching { repository.fetchComments(post.postId) }
                .onSuccess { list ->
                    _uiState.update { it.copy(comments = list, commentsLoading = false) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            commentsLoading = false,
                            bannerMessage = err.message ?: "تعذر تحميل التعليقات."
                        )
                    }
                }
        }
    }

    fun closeComments() {
        _uiState.update { it.copy(activeCommentPost = null, comments = emptyList()) }
    }

    fun addComment(content: String) {
        val post = _uiState.value.activeCommentPost ?: return
        val profile = _uiState.value.currentProfile ?: run {
            openAuthDialog()
            return
        }
        viewModelScope.launch {
            runCatching { repository.addComment(post.postId, profile, content) }
                .onSuccess { added ->
                    _uiState.update { it.copy(comments = listOf(added) + it.comments) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.message ?: "تعذر إرسال التعليق.") }
                }
        }
    }

    fun deleteComment(comment: Comment) {
        val post = _uiState.value.activeCommentPost ?: return
        viewModelScope.launch {
            runCatching { repository.deleteComment(post.postId, comment.commentId) }
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(comments = state.comments.filterNot { it.commentId == comment.commentId })
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.message ?: "تعذر حذف التعليق.") }
                }
        }
    }

    fun uploadClip(context: Context, uri: Uri, onResult: (String, ClipType) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(uploadingMedia = true, bannerMessage = null) }
            try {
                val (url, type) = repository.uploadMediaClip(context, uri)
                onResult(url, type)
            } catch (err: Exception) {
                _uiState.update { it.copy(bannerMessage = err.message ?: "تعذر رفع الملف.") }
            } finally {
                _uiState.update { it.copy(uploadingMedia = false) }
            }
        }
    }

    fun publishPost(
        content: String,
        promotion: String,
        category: PostCategory,
        rawVideoLink: String,
        uploadedUrl: String,
        uploadedType: ClipType
    ) {
        val profile = _uiState.value.currentProfile ?: run {
            openAuthDialog()
            return
        }
        val finalUrl: String
        val finalType: ClipType
        if (uploadedUrl.isNotBlank() && uploadedType != ClipType.NONE) {
            finalUrl = uploadedUrl
            finalType = uploadedType
        } else if (rawVideoLink.isNotBlank()) {
            val parsed = parseVideoLink(rawVideoLink)
            if (!parsed.valid) {
                _uiState.update { it.copy(bannerMessage = "يرجى إدخال رابط يوتيوب أو فيديو/صورة صحيح.") }
                return
            }
            finalUrl = parsed.normalizedUrl
            finalType = parsed.clipType
        } else {
            finalUrl = ""
            finalType = ClipType.NONE
        }

        viewModelScope.launch {
            _uiState.update { it.copy(publishingPost = true, bannerMessage = null) }
            try {
                repository.createPost(
                    profile = profile,
                    content = content,
                    promotion = promotion,
                    category = category,
                    clipUrl = finalUrl,
                    clipType = finalType
                )
                _uiState.update { it.copy(showComposeSheet = false) }
            } catch (err: Exception) {
                _uiState.update { it.copy(bannerMessage = err.message ?: "تعذر نشر المشاركة.") }
            } finally {
                _uiState.update { it.copy(publishingPost = false) }
            }
        }
    }

    fun publishStarterPack() {
        val profile = _uiState.value.currentProfile ?: run {
            openAuthDialog()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(seedingStarter = true, bannerMessage = null) }
            runCatching { repository.publishStarterPack(profile) }
                .onFailure { err ->
                    _uiState.update { it.copy(bannerMessage = err.message ?: "تعذر نشر الأخبار الافتتاحية.") }
                }
            _uiState.update { it.copy(seedingStarter = false) }
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        favoritePromotion: String
    ) {
        val profile = _uiState.value.currentProfile ?: return
        viewModelScope.launch {
            runCatching {
                repository.updateProfile(
                    uid = profile.uid,
                    displayName = displayName,
                    handle = handle,
                    bio = bio,
                    favoritePromotion = favoritePromotion,
                    avatarUrl = profile.avatarUrl
                )
            }.onSuccess { updated ->
                _uiState.update { state ->
                    state.copy(
                        currentProfile = updated,
                        profiles = state.profiles.map { if (it.uid == updated.uid) updated else it }
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(bannerMessage = err.message ?: "تعذر تحديث الملف الشخصي.") }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun readAppFingerprint(context: Context, algorithm: String): String {
        return runCatching {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                info.signingInfo?.apkContentsSigners
            } else {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                info.signatures
            }
            val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return@runCatching ""
            val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrDefault("")
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
