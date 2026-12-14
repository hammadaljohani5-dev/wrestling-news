package studio.ai.wrestling_new.ui.components

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.ai.wrestling_new.data.QUIZ_LEVELS
import studio.ai.wrestling_new.data.QuizLevelInfo
import studio.ai.wrestling_new.data.QuizLevelProgress
import studio.ai.wrestling_new.data.QuizQuestion
import studio.ai.wrestling_new.data.WrestlingQuizBank
import studio.ai.wrestling_new.ui.theme.ChampionshipGold
import studio.ai.wrestling_new.ui.theme.EmeraldAction
import studio.ai.wrestling_new.ui.theme.appAccent
import studio.ai.wrestling_new.ui.theme.appAppearance
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class QuizScreenState {
    TITLE_MENU,
    PLAYING,
    ROUND_SUMMARY
}

private const val ROUND_SIZE = 10
private val ARABIC_OPTION_LETTERS = listOf("أ", "ب", "ج", "د")

@Composable
fun WrestlingQuizScreen(
    progressByLevel: Map<Int, QuizLevelProgress>,
    onAnswerRecorded: (level: Int, questionId: String, isCorrect: Boolean, roundScore: Int, streak: Int) -> Unit,
    onResetLevel: (level: Int) -> Unit
) {
    val accent = MaterialTheme.appAccent
    val appearance = MaterialTheme.appAppearance

    var screen by rememberSaveable { mutableStateOf(QuizScreenState.TITLE_MENU) }
    var activeLevelId by rememberSaveable { mutableIntStateOf(1) }
    var roundQuestions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var questionIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedOption by rememberSaveable { mutableStateOf<Int?>(null) }
    var roundScore by rememberSaveable { mutableIntStateOf(0) }
    var roundCorrect by rememberSaveable { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var maxRoundStreak by rememberSaveable { mutableIntStateOf(0) }
    var muted by rememberSaveable { mutableStateOf(false) }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { toneGenerator?.release() }
        }
    }

    fun playTone(kind: String) {
        if (muted || toneGenerator == null) return
        runCatching {
            when (kind) {
                "correct" -> toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 160)
                "wrong" -> toneGenerator.startTone(ToneGenerator.TONE_PROP_NACK, 200)
                else -> toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
            }
        }
    }

    fun startRound(levelId: Int, resetFirst: Boolean) {
        val currentSeen = if (resetFirst) emptySet() else progressByLevel[levelId]?.seenIds.orEmpty()
        if (resetFirst) {
            onResetLevel(levelId)
        }
        val drawn = WrestlingQuizBank.drawUnseenRoundQuestions(levelId, currentSeen, ROUND_SIZE)
        if (drawn.isEmpty()) return
        activeLevelId = levelId
        roundQuestions = drawn
        questionIndex = 0
        selectedOption = null
        roundScore = 0
        roundCorrect = 0
        streak = 0
        maxRoundStreak = 0
        screen = QuizScreenState.PLAYING
    }

    val totalQuestionsAll = remember { WrestlingQuizBank.totalQuestionCount() }
    val totalSeenAll = progressByLevel.values.sumOf { it.seenIds.size }
    val totalCorrectAll = progressByLevel.values.sumOf { it.totalCorrect }

    when (screen) {
        QuizScreenState.TITLE_MENU -> {
            LazyColumn(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "quiz_header") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.border.copy(alpha = 0.65f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SportsEsports,
                                        contentDescription = null,
                                        tint = accent.bright,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "تحدي أخبار المصارعة",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "4 مستويات · $totalQuestionsAll سؤال بصور حصرية بدون تكرار",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(onClick = { muted = !muted }) {
                            Icon(
                                imageVector = if (muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = if (muted) "تشغيل الصوت" else "كتم الصوت",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "quiz_summary_strip") {
                    Surface(
                        shape = RoundedCornerShape(appearance.cardRadiusDp.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "رصيدك الكلي في بنك الأسئلة",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "تم حل $totalSeenAll / $totalQuestionsAll · إجابات صحيحة: $totalCorrectAll",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "منع التكرار مفعّل",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent.bright
                            )
                        }
                    }
                }

                items(QUIZ_LEVELS, key = { it.id }) { levelInfo ->
                    val totalInLevel = WrestlingQuizBank.getQuestionsForLevel(levelInfo.id).size
                    val lvlProgress = progressByLevel[levelInfo.id] ?: QuizLevelProgress()
                    QuizLevelCard(
                        levelInfo = levelInfo,
                        totalInLevel = totalInLevel,
                        progress = lvlProgress,
                        onStart = { startRound(levelInfo.id, false) },
                        onResetAndStart = { startRound(levelInfo.id, true) },
                        onResetOnly = { onResetLevel(levelInfo.id) }
                    )
                }
            }
        }

        QuizScreenState.PLAYING -> {
            val currentQ = roundQuestions.getOrNull(questionIndex)
            val levelInfo = QUIZ_LEVELS.firstOrNull { it.id == activeLevelId } ?: QUIZ_LEVELS.first()
            if (currentQ == null) {
                LaunchedEffect(Unit) {
                    screen = QuizScreenState.TITLE_MENU
                }
                return
            }
            val totalInRound = roundQuestions.size
            val isAnswered = selectedOption != null
            val levelTotal = WrestlingQuizBank.getQuestionsForLevel(activeLevelId).size
            val levelSeen = progressByLevel[activeLevelId]?.seenIds?.size ?: 0
            val levelRemaining = max(0, levelTotal - levelSeen)
            val progressFrac = ((questionIndex + if (isAnswered) 1 else 0).toFloat() / totalInRound.toFloat()).coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // HUD Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { screen = QuizScreenState.TITLE_MENU },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("المستويات", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${questionIndex + 1} / $totalInRound",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "$roundScore نقطة",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent.bright
                        )
                        if (streak > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${streak}x",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ChampionshipGold
                                )
                            }
                        }
                    }

                    IconButton(onClick = { muted = !muted }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Level + Unseen Bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "المستوى ${levelInfo.id} · ${levelInfo.title}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "متبقي بالمستوى: $levelRemaining سؤال جديد",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressFrac },
                        color = accent.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }

                // Question Card with 16:9 Image
                Surface(
                    shape = RoundedCornerShape(appearance.cardRadiusDp.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            Image(
                                painter = painterResource(id = currentQ.imageKey.drawableRes),
                                contentDescription = currentQ.topic,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.25f),
                                                Color.Black.copy(alpha = 0.86f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = "${currentQ.promotion} · ${currentQ.topic}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "سؤال #${questionIndex + 1}",
                                    color = ChampionshipGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = currentQ.question,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 24.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            currentQ.options.forEachIndexed { idx, optionText ->
                                val isThisSelected = selectedOption == idx
                                val isThisCorrect = idx == currentQ.correctIndex

                                val containerColor = when {
                                    !isAnswered -> MaterialTheme.colorScheme.background
                                    isThisCorrect -> EmeraldAction.copy(alpha = 0.14f)
                                    isThisSelected -> Color(0xFFDC2626).copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                                }
                                val borderColor = when {
                                    !isAnswered -> MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)
                                    isThisCorrect -> EmeraldAction
                                    isThisSelected -> Color(0xFFDC2626)
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                }
                                val badgeColor = when {
                                    !isAnswered -> MaterialTheme.colorScheme.surfaceVariant
                                    isThisCorrect -> EmeraldAction
                                    isThisSelected -> Color(0xFFDC2626)
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                }
                                val badgeTextColor = if (isAnswered && (isThisCorrect || isThisSelected)) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = containerColor,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isAnswered) {
                                            selectedOption = idx
                                            val correct = idx == currentQ.correctIndex
                                            val nextStreak = if (correct) streak + 1 else 0
                                            val bonus = if (correct) min(nextStreak * 5, 25) else 0
                                            val nextScore = roundScore + if (correct) (100 + bonus) else 0
                                            streak = nextStreak
                                            maxRoundStreak = max(maxRoundStreak, nextStreak)
                                            roundScore = nextScore
                                            if (correct) roundCorrect += 1
                                            playTone(if (correct) "correct" else "wrong")
                                            onAnswerRecorded(activeLevelId, currentQ.id, correct, nextScore, nextStreak)
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(badgeColor)
                                            ) {
                                                Text(
                                                    text = ARABIC_OPTION_LETTERS.getOrElse(idx) { "${idx + 1}" },
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = badgeTextColor
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = optionText,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isAnswered && !isThisCorrect && !isThisSelected) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }

                                        if (isAnswered && isThisCorrect) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldAction,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else if (isAnswered && isThisSelected && !isThisCorrect) {
                                            Icon(
                                                imageVector = Icons.Filled.Cancel,
                                                contentDescription = null,
                                                tint = Color(0xFFDC2626),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (isAnswered) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Text(
                                            text = if (selectedOption == currentQ.correctIndex) {
                                                "إجابة صحيحة! معلومة إضافية:"
                                            } else {
                                                "الإجابة الصحيحة: ${currentQ.options[currentQ.correctIndex]}"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accent.bright
                                        )
                                        Text(
                                            text = currentQ.fact,
                                            fontSize = 12.5.sp,
                                            lineHeight = 19.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (questionIndex + 1 < totalInRound) {
                                            questionIndex += 1
                                            selectedOption = null
                                        } else {
                                            playTone("finish")
                                            screen = QuizScreenState.ROUND_SUMMARY
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent.primary,
                                        contentColor = accent.onPrimary
                                    ),
                                    border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                                    shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(
                                        text = if (questionIndex + 1 < totalInRound) "السؤال التالي" else "عرض نتيجة الجولة",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        QuizScreenState.ROUND_SUMMARY -> {
            val levelInfo = QUIZ_LEVELS.firstOrNull { it.id == activeLevelId } ?: QUIZ_LEVELS.first()
            val totalInRound = max(1, roundQuestions.size)
            val accuracy = ((roundCorrect.toFloat() / totalInRound.toFloat()) * 100f).roundToInt()
            val levelTotal = WrestlingQuizBank.getQuestionsForLevel(activeLevelId).size
            val levelSeen = progressByLevel[activeLevelId]?.seenIds?.size ?: 0
            val levelRemaining = max(0, levelTotal - levelSeen)
            val rankTitle = when {
                accuracy >= 90 -> "أسطورة الحدث الرئيسي"
                accuracy >= 70 -> "بطل العرض"
                accuracy >= 50 -> "نجم الحلبة الصاعد"
                else -> "متحدي جديد"
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 92.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(appearance.cardRadiusDp.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            Image(
                                painter = painterResource(id = levelInfo.heroImageKey.drawableRes),
                                contentDescription = levelInfo.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(16.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = ChampionshipGold,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "المستوى ${levelInfo.id} · ${levelInfo.title}",
                                        color = ChampionshipGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = rankTitle,
                                        color = Color.White,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SummaryStatBox(
                                    label = "النقاط",
                                    value = "$roundScore",
                                    valueColor = accent.bright,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryStatBox(
                                    label = "الصحيحة",
                                    value = "$roundCorrect / $totalInRound",
                                    valueColor = EmeraldAction,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryStatBox(
                                    label = "أطول سلسلة",
                                    value = "${maxRoundStreak}x",
                                    valueColor = ChampionshipGold,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "الأسئلة المتبقية بدون تكرار",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$levelRemaining / $levelTotal",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Button(
                                onClick = { startRound(activeLevelId, levelRemaining == 0) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.primary,
                                    contentColor = accent.onPrimary
                                ),
                                border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                                shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (levelRemaining > 0) Icons.Filled.PlayArrow else Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (levelRemaining > 0) "جولة جديدة بدون تكرار" else "أكملت المستوى! أعد الأسئلة",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            OutlinedButton(
                                onClick = { screen = QuizScreenState.TITLE_MENU },
                                shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Text("العودة للمستويات", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizLevelCard(
    levelInfo: QuizLevelInfo,
    totalInLevel: Int,
    progress: QuizLevelProgress,
    onStart: () -> Unit,
    onResetAndStart: () -> Unit,
    onResetOnly: () -> Unit
) {
    val accent = MaterialTheme.appAccent
    val appearance = MaterialTheme.appAppearance
    val seenCount = progress.seenIds.size
    val remaining = max(0, totalInLevel - seenCount)
    val frac = if (totalInLevel > 0) (seenCount.toFloat() / totalInLevel.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (frac * 100f).roundToInt()

    Surface(
        shape = RoundedCornerShape(appearance.cardRadiusDp.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                Image(
                    painter = painterResource(id = levelInfo.heroImageKey.drawableRes),
                    contentDescription = levelInfo.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.3f),
                                    Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = "المستوى ${levelInfo.id} · ${levelInfo.subtitle}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ChampionshipGold
                        )
                        Text(
                            text = levelInfo.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "$totalInLevel سؤال",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Text(
                    text = levelInfo.description,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "متبقي $remaining سؤال جديد",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$seenCount / $totalInLevel ($pct%)",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { frac },
                        color = accent.primary,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "أعلى نقاط: ${progress.bestScore}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "أطول سلسلة: ${progress.bestStreak}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = if (remaining > 0) onStart else onResetAndStart,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.primary,
                            contentColor = accent.onPrimary
                        ),
                        border = if (accent.isUltraDark) BorderStroke(1.dp, accent.border) else null,
                        shape = RoundedCornerShape(appearance.buttonRadiusDp.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(
                            imageVector = if (remaining > 0) Icons.Filled.PlayArrow else Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                remaining >= ROUND_SIZE -> "ابدأ جولة ($ROUND_SIZE أسئلة)"
                                remaining > 0 -> "أكمل آخر $remaining أسئلة"
                                else -> "أعد الأسئلة وابدأ من جديد"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (seenCount > 0 && remaining > 0) {
                        OutlinedButton(
                            onClick = onResetOnly,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تصفير سجل المستوى",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
        }
    }
}
