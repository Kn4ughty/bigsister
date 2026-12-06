package space.pawswap.bigsister

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bigsister.shared.generated.resources.Res
import bigsister.shared.generated.resources.plus
import bigsister.shared.generated.resources.settings
import bigsister.shared.generated.resources.share
import bigsister.shared.generated.resources.camera
import bigsister.shared.generated.resources.text_field
import org.jetbrains.compose.resources.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(mapElement: @Composable () -> Unit) {
    val uiState by remember { mutableStateOf(UiState(null)) }
    var users = remember { mutableStateListOf(User("Dummy User", "13254thgbfewty55644t4r3efgthy45", true, true, true,))}
    MaterialTheme {
        BottomSheetScaffold(
            sheetSwipeEnabled = true,
            sheetContent = {
                Box(
                    Modifier
                        .animateContentSize()
                ) {
                    if (uiState.selectedUser == null) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 600.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            repeat(10) {
                                UserListElement(
                                    users.elementAt(0),
                                    { uiState.selectedUser = users.elementAt(0) })
                                HorizontalDivider(Modifier.fillMaxWidth(0.6f))
                            }
                        }
                    } else {
                        UserProfile(uiState.selectedUser!!, { uiState.selectedUser = null })
                    }
                }
            }
        ) {
            Box {
                mapElement()
                FilledIconButton(
                    {},
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 50.dp, end = 15.dp)
                ) {
                    Icon(
                        painterResource(Res.drawable.settings),
                        contentDescription = "A Settings Cog Wheel Icon")
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 75.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        AnimatedVisibility(
                            visible = (uiState.userAddType == UserAddType.Choosing)

                        ) {
                            Column {
                                FilledIconButton({}) {
                                    Icon(
                                        painterResource(Res.drawable.text_field),
                                        contentDescription = "A Text Field Icon"
                                    )
                                }
                                FilledIconButton({}) {
                                    Icon(
                                        painterResource(Res.drawable.camera),
                                        contentDescription = "A Camera Icon"
                                    )
                                }
                            }
                        }
                        FilledIconButton(
                            onClick = {
                                when (uiState.userAddType) {
                                    null -> {
                                        uiState.userAddType = UserAddType.Choosing
                                    }
                                    UserAddType.Choosing -> {
                                        uiState.userAddType = null
                                    }
                                    else -> {}
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors()
                        ) {
                            Icon(
                                painterResource(Res.drawable.plus),
                                contentDescription = "A Plus Icon"
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { uiState.isSharingRapidly = !uiState.isSharingRapidly },
                        modifier = Modifier
                            .size(120.dp),
                        shape = CircleShape,
                        colors = if (uiState.isSharingRapidly) {
                            ButtonDefaults.buttonColors()
                        } else {
                            ButtonDefaults.filledTonalButtonColors()
                        }
                    ) {
                        Text(
                            if (uiState.isSharingRapidly) {
                                "Stop\nSharing\nRapidly"
                            } else {
                                "Share\nRapidly"
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                    FilledIconButton({}) {
                        Icon(
                            painterResource(Res.drawable.share),
                            contentDescription = "A Share Icon"
                        )
                    }
                }
            }
        }
    }
}