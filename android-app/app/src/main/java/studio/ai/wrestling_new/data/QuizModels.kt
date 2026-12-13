package studio.ai.wrestling_new.data

import androidx.annotation.DrawableRes
import studio.ai.wrestling_new.R
import kotlin.math.abs

enum class QuizImageKey(val wireValue: String, @DrawableRes val drawableRes: Int) {
    RING("ring", R.drawable.quiz_ring_spotlight),
    CHAMP("champ", R.drawable.quiz_championship_gold),
    SAUDI("saudi", R.drawable.quiz_saudi_stadium),
    CAGE("cage", R.drawable.quiz_steel_cage),
    NEWS("news", R.drawable.quiz_news_desk),
    HOF("hof", R.drawable.quiz_hall_of_fame),
    ARENA("arena", R.drawable.arena_hero_banner),
    BELT("belt", R.drawable.clip_thumb_championship),
    SLAM("slam", R.drawable.clip_thumb_slam);

    companion object {
        fun fromWire(value: String): QuizImageKey =
            entries.firstOrNull { it.wireValue == value } ?: RING
    }
}

data class QuizLevelInfo(
    val id: Int,
    val title: String,
    val subtitle: String,
    val description: String,
    val heroImageKey: QuizImageKey
)

val QUIZ_LEVELS: List<QuizLevelInfo> = listOf(
    QuizLevelInfo(
        id = 1,
        title = "صاعد الحلبة",
        subtitle = "أساسيات الأخبار والنجوم",
        description = "نجوم WWE الأساسيون، الضربات القاضية، رويال رامبل وراسلمينيا والألقاب الرئيسية.",
        heroImageKey = QuizImageKey.RING
    ),
    QuizLevelInfo(
        id = 2,
        title = "بطل العرض",
        subtitle = "القصص والعروض الشهرية",
        description = "حقائب موني إن ذا بانك، سمر سلام، انتقالات الدرافت، العصابات والأحداث الأسبوعية.",
        heroImageKey = QuizImageKey.CHAMP
    ),
    QuizLevelInfo(
        id = 3,
        title = "الحدث الرئيسي",
        subtitle = "موسم الرياض والاتحادات العالمية",
        description = "عروض السعودية الكبرى، أخبار AEW وNXT وNJPW وTNA وصفقات المصارعة العالمية.",
        heroImageKey = QuizImageKey.SAUDI
    ),
    QuizLevelInfo(
        id = 4,
        title = "أسطورة الأخبار",
        subtitle = "الأرقام القياسية والكواليس",
        description = "الأرقام التاريخية، قاعة المشاهير، أنواع النزالات الخاصة، ومصطلحات وكواليس المصارعة.",
        heroImageKey = QuizImageKey.HOF
    )
)

data class QuizQuestion(
    val id: String,
    val level: Int,
    val topic: String,
    val promotion: String,
    val imageKey: QuizImageKey,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val fact: String
)

data class RawQuizRow(
    val topic: String,
    val promotion: String,
    val imageKey: String,
    val question: String,
    val correct: String,
    val wrong1: String,
    val wrong2: String,
    val wrong3: String,
    val fact: String
)

data class QuizLevelProgress(
    val seenIds: Set<String> = emptySet(),
    val bestScore: Int = 0,
    val bestStreak: Int = 0,
    val totalAnswered: Int = 0,
    val totalCorrect: Int = 0
)

private fun hashText(input: String): Int {
    var h = 2166136261u
    for (ch in input) {
        h = h xor ch.code.toUInt()
        h = (h * 16777619u)
    }
    return abs(h.toInt())
}

fun compileQuizRows(level: Int, rows: List<RawQuizRow>): List<QuizQuestion> {
    return rows.mapIndexed { idx, row ->
        val rawOptions = listOf(row.correct, row.wrong1, row.wrong2, row.wrong3)
        val indexed = rawOptions.mapIndexed { optIdx, text -> optIdx to text }
        val sorted = indexed.sortedWith { a, b ->
            val ha = hashText("${row.question}|${a.second}|$idx|$level")
            val hb = hashText("${row.question}|${b.second}|$idx|$level")
            if (ha != hb) ha.compareTo(hb) else a.first.compareTo(b.first)
        }
        val correctIndex = sorted.indexOfFirst { it.first == 0 }.coerceAtLeast(0)
        QuizQuestion(
            id = "L${level}_Q${idx + 1}",
            level = level,
            topic = row.topic,
            promotion = row.promotion,
            imageKey = QuizImageKey.fromWire(row.imageKey),
            question = row.question,
            options = sorted.map { it.second },
            correctIndex = correctIndex,
            fact = row.fact
        )
    }
}

object WrestlingQuizBank {
    val level1: List<QuizQuestion> by lazy { compileQuizRows(1, buildQuizLevel1Rows()) }
    val level2: List<QuizQuestion> by lazy { compileQuizRows(2, buildQuizLevel2Rows()) }
    val level3: List<QuizQuestion> by lazy { compileQuizRows(3, buildQuizLevel3Rows()) }
    val level4: List<QuizQuestion> by lazy { compileQuizRows(4, buildQuizLevel4Rows()) }

    fun getQuestionsForLevel(level: Int): List<QuizQuestion> = when (level) {
        1 -> level1
        2 -> level2
        3 -> level3
        4 -> level4
        else -> level1
    }

    fun totalQuestionCount(): Int =
        level1.size + level2.size + level3.size + level4.size

    fun drawUnseenRoundQuestions(
        level: Int,
        seenIds: Set<String>,
        count: Int = 10
    ): List<QuizQuestion> {
        val unseen = getQuestionsForLevel(level).filter { !seenIds.contains(it.id) }
        return unseen.shuffled().take(count.coerceAtMost(unseen.size))
    }
}
