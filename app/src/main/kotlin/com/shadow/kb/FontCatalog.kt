package com.shadow.kb

object FontCatalog {
    val categories: Map<String, List<String>> = linkedMapOf(
        "Fancy" to listOf(
            "Cartoon", "Comic", "Groovy", "Old School", "Curly", "Western",
            "Eroded", "Distorted", "Destroy", "Horror", "Fire", "Ice",
            "Decorative", "Typewriter", "Stencil", "Army", "Retro",
            "Initials", "Grid", "Various"
        ),
        "Foreign look" to listOf(
            "Chinese, Jpn", "Arabic", "Mexican", "Roman, Greek", "Russian", "Various"
        ),
        "Techno" to listOf(
            "Square", "LCD", "Sci-fi", "Various"
        ),
        "Bitmap" to listOf(
            "Pixel, Bitmap"
        ),
        "Gothic" to listOf(
            "Medieval", "Modern", "Celtic", "Initials", "Various"
        ),
        "Basic" to listOf(
            "Sans serif", "Serif", "Fixed width", "Various"
        ),
        "Script" to listOf(
            "Calligraphy", "School", "Handwritten", "Brush", "Trash",
            "Graffiti", "Old School", "Various"
        ),
        "Dingbats" to listOf(
            "Alien", "Animals", "Asian", "Ancient", "Runes, Elvish",
            "Esoteric", "Fantastic", "Horror", "Games", "Shapes",
            "Bar Code", "Nature", "Sport", "Heads", "Kids",
            "TV, Movie", "Logos", "Army", "Music", "Various"
        ),
        "Holiday" to listOf(
            "Valentine", "Easter", "Halloween", "Christmas", "Various"
        )
    )

    val allFonts: List<String> = categories.flatMap { (cat, styles) ->
        styles.map { style -> "$cat - $style" }
    }
}
