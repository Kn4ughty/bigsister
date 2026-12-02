package space.pawswap.bigsister

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

data class UiState(var mutableSelectedUser: MutableState<User?>) {
    constructor(selectedUser: User?) : this(mutableStateOf(selectedUser))

    var selectedUser get() = mutableSelectedUser.value
        set(value) {mutableSelectedUser.value = value}
}