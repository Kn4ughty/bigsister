package space.pawswap.bigsister

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

data class UiState(
    var mutableSelectedUser: MutableState<User?>,
    var mutableIsSharingRapidly: MutableState<Boolean>,
    var mutableUserAddType: MutableState<UserAddType?>
) {
    constructor(selectedUser: User?) : this(
        mutableStateOf(selectedUser),
        mutableStateOf(false),
        mutableStateOf(null)
    )

    var selectedUser get() = mutableSelectedUser.value
        set(value) {mutableSelectedUser.value = value}

    var isSharingRapidly get() = mutableIsSharingRapidly.value
        set(value) {mutableIsSharingRapidly.value = value}

    var userAddType get() = mutableUserAddType.value
        set(value) {mutableUserAddType.value = value}
}

enum class UserAddType {
    Choosing,
    QR,
    URI
}