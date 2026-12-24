package com.shadow.kb

object SinglishConverter {
    private val dictionary = mapOf(
        "kohomada" to "කොහොමද",
        "ayubowan" to "ආයුබෝවන්",
        "sthuthi" to "ස්තූතියි",
        "sthuuthi" to "ස්තූතියි",
        "mama" to "මම",
        "oya" to "ඔයා",
        "api" to "අපි",
        "ow" to "ඔව්",
        "na" to "නෑ",
        "nahe" to "නැහැ",
        "subha" to "සුබ",
        "udasanak" to "උදෑසනක්",
        "rathriyak" to "රාත්‍රියක්",
        "mokada" to "මොකද",
        "enna" to "එන්න",
        "yanna" to "යන්න",
        "karanna" to "කරන්න",
        "wada" to "වැඩ",
        "gedara" to "ගෙදර",
        "kanna" to "කන්න",
        "bonna" to "බොන්න",
        "hari" to "හරි",
        "hodai" to "හොඳයි",
        "patta" to "පට්ට",
        "supiri" to "සුපිරි"
    )

    private val tokenMap = listOf(
        "ch" to "ච්", "sh" to "ශ්", "th" to "ත්", "dh" to "ද්",
        "ng" to "ඟ", "nd" to "ඳ", "mb" to "ඹ", "kh" to "ඛ්",
        "gh" to "ඝ්", "ph" to "ෆ්", "aa" to "ආ", "ae" to "ඈ",
        "ii" to "ඊ", "uu" to "ඌ", "ee" to "ඒ", "oo" to "ඕ",
        "a" to "අ", "e" to "එ", "i" to "ඉ", "o" to "ඔ", "u" to "උ",
        "k" to "ක්", "g" to "ග්", "c" to "ච්", "j" to "ජ්",
        "t" to "ට්", "d" to "ඩ්", "n" to "න්", "p" to "ප්",
        "b" to "බ්", "m" to "ම්", "y" to "ය්", "r" to "ර්",
        "l" to "ල්", "v" to "ව්", "w" to "ව්", "s" to "ස්", "h" to "හ්"
    )

    fun convertWord(input: String): String {
        val lower = input.lowercase().trim()
        if (lower.isEmpty()) return ""
        dictionary[lower]?.let { return it }

        val sb = StringBuilder()
        var i = 0
        while (i < lower.length) {
            var matched = false
            for ((key, value) in tokenMap) {
                if (lower.startsWith(key, i)) {
                    sb.append(value)
                    i += key.length
                    matched = true
                    break
                }
            }
            if (!matched) {
                sb.append(lower[i])
                i++
            }
        }
        return sb.toString()
    }
}
