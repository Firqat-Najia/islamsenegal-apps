package com.islamsenegal.fatawa

/**
 * The icon a fatwa theme gets when the editors uploaded none, picked from
 * keywords in its name as the website does (fatwa-theme-icon.tsx).
 */
enum class ThemeIconKind {
    Prayer,
    Fasting,
    Marriage,
    Zakat,
    Creed,
    Family,
    Commerce,
    Purification,
    Work,
    Book,
    ;

    companion object {
        private val keywords =
            listOf(
                "priere" to Prayer,
                "jeune" to Fasting,
                "mariage" to Marriage,
                "zakat" to Zakat,
                "croyance" to Creed,
                "famille" to Family,
                "commerce" to Commerce,
                "transaction" to Commerce,
                "purification" to Purification,
                "travail" to Work,
            )

        fun forThemeName(name: String): ThemeIconKind {
            val normalized = normalize(name)
            return keywords.firstOrNull { (keyword, _) -> keyword in normalized }?.second ?: Book
        }

        // Theme names are French: folding its accented letters is enough, with no Unicode normaliser in common code.
        private fun normalize(name: String): String =
            name
                .lowercase()
                .map { char ->
                    when (char) {
                        'à', 'â', 'ä' -> 'a'
                        'é', 'è', 'ê', 'ë' -> 'e'
                        'î', 'ï' -> 'i'
                        'ô', 'ö' -> 'o'
                        'ù', 'û', 'ü' -> 'u'
                        'ç' -> 'c'
                        else -> char
                    }
                }.joinToString("")
    }
}
