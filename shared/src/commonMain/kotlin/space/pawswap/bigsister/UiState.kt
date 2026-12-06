package space.pawswap.bigsister

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

data class UiState(var mutableSelectedUser: MutableState<User?>, var mutableIsSharingRapidly: MutableState<Boolean>) {
    constructor(selectedUser: User?) : this(mutableStateOf(selectedUser), mutableStateOf(false))

    var selectedUser get() = mutableSelectedUser.value
        set(value) {mutableSelectedUser.value = value}

    var isSharingRapidly get() = mutableIsSharingRapidly.value
        set(value) {mutableIsSharingRapidly.value = value}
}