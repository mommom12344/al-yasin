package com.example.utils

data class LevelInfo(
    val level: Int,
    val title: String,
    val minXp: Int,
    val maxXp: Int,
    val progress: Float
)

object GamificationEngine {
    private val LEVEL_TITLES = listOf(
        "سالك مبتدئ" to 0,
        "محب آل ياسين" to 200,
        "طالب الهدى" to 500,
        "المجتهد الصالح" to 1000,
        "عارف بالحق" to 2000,
        "المؤمن القانت" to 3500,
        "حافظ العهد" to 5500,
        "صفوة الأحباب" to 8000,
        "خادم العترة الطاهرة" to 12000,
        "نور اليقين" to 20000
    )

    fun calculateLevelInfo(totalXp: Int): LevelInfo {
        var currentLevel = 1
        var currentTitle = LEVEL_TITLES[0].first
        var minXp = 0
        var maxXp = LEVEL_TITLES[1].second

        for (i in LEVEL_TITLES.indices) {
            val (title, reqXp) = LEVEL_TITLES[i]
            if (totalXp >= reqXp) {
                currentLevel = i + 1
                currentTitle = title
                minXp = reqXp
                maxXp = if (i + 1 < LEVEL_TITLES.size) LEVEL_TITLES[i + 1].second else reqXp + 10000
            } else {
                break
            }
        }

        val range = (maxXp - minXp).coerceAtLeast(1)
        val progress = ((totalXp - minXp).toFloat() / range).coerceIn(0f, 1f)

        return LevelInfo(
            level = currentLevel,
            title = currentTitle,
            minXp = minXp,
            maxXp = maxXp,
            progress = progress
        )
    }
}
