package space.pawswap.bigsister

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf

data class ConfigState(
    val textFieldState: TextFieldState,
    val mutablePfp: MutableState<ByteArray?>,
    val mutableTransmissionPeriodBoxExpanded: MutableState<Boolean>,
    val mutableTransmissionPeriod: MutableState<Int>,
    val mutableVisibleInIntroductions: MutableState<Boolean>
) {
    constructor() : this(
        TextFieldState(""),
        mutableStateOf(null),
        mutableStateOf(false),
        mutableIntStateOf(30),
        mutableStateOf(true)
    )

    var pfp get() = mutablePfp.value
        set(value) {mutablePfp.value = value}

    var transmissionPeriodBoxExpanded get() = mutableTransmissionPeriodBoxExpanded.value
        set(value) {mutableTransmissionPeriodBoxExpanded.value = value}

    var transmissionPeriod get() = mutableTransmissionPeriod.value
        set(value) {mutableTransmissionPeriod.value = value}
    val transmissionPeriodString get() = transmissionPeriod.toString()

    var visibleInIntroductions get() = mutableVisibleInIntroductions.value
        set(value) {mutableVisibleInIntroductions.value = value}

}
