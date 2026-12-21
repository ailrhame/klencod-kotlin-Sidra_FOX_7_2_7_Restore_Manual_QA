package com.sidra.fox.character

/** Interaction state shared by the chat UI and the 3D companion. */
enum class SidraCharacterMood {
    IDLE, THINKING, LISTENING, TALKING, HAPPY, SAD, ANGRY, SURPRISED, TOUCHED
}

enum class SidraCharacterTouch { HEAD, LEFT_EAR, RIGHT_EAR, LEFT_HAND, RIGHT_HAND, TAIL }

enum class SidraCharacterOutfit(val id: String, val label: String) {
    BASE("outfit_base", "الأساسي"),
    SCHOOL("outfit_school", "المدرسي"),
    WINTER("outfit_winter", "الشتوي"),
    KIMONO("outfit_kimono", "الكيمونو")
}

data class SidraCharacterUiState(
    val mood: SidraCharacterMood = SidraCharacterMood.IDLE,
    val outfit: SidraCharacterOutfit = SidraCharacterOutfit.BASE,
    val visible: Boolean = true,
    val compact: Boolean = false,
    val reducedMotion: Boolean = false,
    val lastTouch: SidraCharacterTouch? = null,
    val automaticOutfit: Boolean = true
)
