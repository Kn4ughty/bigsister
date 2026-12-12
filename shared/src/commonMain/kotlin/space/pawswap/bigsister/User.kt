package space.pawswap.bigsister

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

data class User(
    val usr: String,
    val uuid: String,
    var mutableCanViewLocation: MutableState<Boolean>,
    var mutableCanViewBattery: MutableState<Boolean>,
    var mutableCanViewConnection: MutableState<Boolean>
) {
    constructor(
        usr: String,
        uuid: String,
        canViewLocation: Boolean,
        canViewBattery: Boolean,
        canViewConnection: Boolean
    ) : this(
        usr,
        uuid,
        mutableStateOf(canViewLocation),
        mutableStateOf(canViewBattery),
        mutableStateOf(canViewConnection)
    )
    var canViewLocation get() = mutableCanViewLocation.value
        set(value) {mutableCanViewLocation.value = value}

    var canViewBattery get() = mutableCanViewBattery.value
        set(value) {mutableCanViewBattery.value = value}

    var canViewConnection get() = mutableCanViewConnection.value
        set(value) {mutableCanViewConnection.value = value}

}

fun getTestUser(): User {
    return User("Dummy User", "13254thgbfewty55644t4r3efgthy45", true, true, true,)
}

