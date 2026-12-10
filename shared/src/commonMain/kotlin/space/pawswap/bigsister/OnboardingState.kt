package space.pawswap.bigsister

import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf

data class OnboardingState(
    val mutableCompleted: MutableState<Boolean>,
    val mutableScreenNumber: MutableIntState,
    val mutableCanContinue: MutableState<Boolean>,
    val mutablePermissionsMap: MutableState<HashMap<String, MutableState<Boolean>>>,
) {
    constructor() :
        this(
            mutableCompleted = mutableStateOf(false),
            mutableScreenNumber = mutableIntStateOf(0),
            mutableCanContinue = mutableStateOf(false),
            mutablePermissionsMap = mutableStateOf(HashMap()),
        )

    var completed
        get() = mutableCompleted.value
        set(value) {
            mutableCompleted.value = value
        }

    var screenNumber
        get() = mutableScreenNumber.value
        set(value) {
            mutableScreenNumber.value = value
        }

    var canContinue
        get() = mutableCanContinue.value
        set(value) {
            mutableCanContinue.value = value
        }

    var permissionsMap
        get()  = mutablePermissionsMap.value
        set(value) { mutablePermissionsMap.value = value }
}
