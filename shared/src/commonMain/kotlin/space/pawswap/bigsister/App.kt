package space.pawswap.bigsister

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(mapElement: @Composable () -> Unit) {
    val uiState by remember { mutableStateOf(UiState(null)) }
    var users = remember { mutableStateListOf(User("Dummy User", "13254thgbfewty55644t4r3efgthy45", true, true, true,))}
    MaterialTheme {
        BottomSheetScaffold(
            sheetSwipeEnabled = true,
            sheetContent = {
                Box(Modifier
                    .heightIn(max = 600.dp)
                    .animateContentSize()
                ) {
                    if (uiState.selectedUser == null) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val dummyUser =

                            repeat(10) {
                                UserListElement(users.elementAt(0), {uiState.selectedUser = users.elementAt(0)})
                                HorizontalDivider(Modifier.fillMaxWidth(0.6f))
                            }
                        }
                    } else {
                        UserProfile(uiState.selectedUser!!, {uiState.selectedUser = null})
                    }
                }
            }
        ) {
           mapElement()
        }
    }
}