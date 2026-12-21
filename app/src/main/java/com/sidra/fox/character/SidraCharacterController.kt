package com.sidra.fox.character

/** Pure state reducer. The UI observes this state; it does not own conversation logic. */
object SidraCharacterController {
    fun onThinking(state: SidraCharacterUiState): SidraCharacterUiState =
        state.copy(mood = SidraCharacterMood.THINKING, lastTouch = null,
            outfit = if (state.automaticOutfit) SidraCharacterOutfit.SCHOOL else state.outfit)

    fun onListening(state: SidraCharacterUiState): SidraCharacterUiState =
        state.copy(mood = SidraCharacterMood.LISTENING, lastTouch = null)

    fun onTalking(state: SidraCharacterUiState): SidraCharacterUiState =
        state.copy(mood = SidraCharacterMood.TALKING, lastTouch = null,
            outfit = if (state.automaticOutfit) SidraCharacterOutfit.BASE else state.outfit)

    fun onReplyFinished(state: SidraCharacterUiState): SidraCharacterUiState =
        state.copy(mood = SidraCharacterMood.HAPPY, lastTouch = null,
            outfit = if (state.automaticOutfit) SidraCharacterOutfit.KIMONO else state.outfit)

    fun onIdle(state: SidraCharacterUiState): SidraCharacterUiState =
        state.copy(mood = SidraCharacterMood.IDLE, lastTouch = null)

    fun onTouch(state: SidraCharacterUiState, touch: SidraCharacterTouch): SidraCharacterUiState =
        state.copy(mood = SidraCharacterMood.TOUCHED, lastTouch = touch)

    fun onOutfit(state: SidraCharacterUiState, outfit: SidraCharacterOutfit): SidraCharacterUiState =
        state.copy(outfit = outfit)
}
