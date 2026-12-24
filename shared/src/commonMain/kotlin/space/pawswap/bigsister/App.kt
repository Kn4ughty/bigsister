package space.pawswap.bigsister

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bigsister.shared.generated.resources.Res
import bigsister.shared.generated.resources.add_friend_by_id
import bigsister.shared.generated.resources.camera
import bigsister.shared.generated.resources.icon_button_add_user_by_scan
import bigsister.shared.generated.resources.icon_button_add_user_by_uri
import bigsister.shared.generated.resources.icon_button_expand_add_user_menu
import bigsister.shared.generated.resources.icon_button_settings
import bigsister.shared.generated.resources.icon_button_share_yourself
import bigsister.shared.generated.resources.plus
import bigsister.shared.generated.resources.settings
import bigsister.shared.generated.resources.share
import bigsister.shared.generated.resources.start_sharing_rapidly
import bigsister.shared.generated.resources.stop_sharing_rapidly
import bigsister.shared.generated.resources.text_field
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import bigsister.shared.generated.resources.this_should_be_sent_over_an_existing_secure_communication_channel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import space.pawswap.bigsister.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(mapElement: @Composable () -> Unit, backHandler: @Composable (() -> Unit) -> Unit) {
    val uiState by remember { mutableStateOf(UiState(null)) }
    val configState by remember { mutableStateOf(ConfigState()) }
    val onboardingState by remember { mutableStateOf(OnboardingState()) }
    val bottomSheetScaffoldState = rememberBottomSheetScaffoldState()
    var users = remember {
        mutableStateListOf(
            User(
                "Dummy User",
                "13254thgbfewty55644t4r3efgthy45",
                true,
                true,
                true,
            ),
        )
    }
    
    val coroutineScope = rememberCoroutineScope()
    backHandler(
        {
            if (uiState.isInSettings) {
                uiState.isInSettings = false
            }
            else if (uiState.userAddType != UserAddType.Choosing && uiState.userAddType != null) {
                uiState.userAddType = null
            }
            else if (uiState.selectedUser != null) {
                uiState.selectedUser = null
            }

        }
    )

    AppTheme {
        if (!onboardingState.completed) {
            OnboardingScreen(onboardingState)
        } else {
            BottomSheetScaffold(
                sheetSwipeEnabled = true,
                sheetContent = {
                    Box(
                        Modifier.animateContentSize(),
                    ) {
                        if (uiState.selectedUser == null) {
                            UserList(
                                users = users,
                                selectUser = { userIndex ->
                                    uiState.selectedUser = users.elementAt(userIndex)
                                },
                            )
                        } else {
                            UserProfile(uiState.selectedUser!!, { uiState.selectedUser = null })
                        }
                    }
                },
            ) {
                Box {
                    mapElement()
                    FilledIconButton(
                        { uiState.isInSettings = !uiState.isInSettings },
                        modifier =
                            Modifier.align(Alignment.TopEnd).padding(top = 50.dp, end = 15.dp),
                    ) {
                        Icon(
                            painterResource(Res.drawable.settings),
                            contentDescription = stringResource(Res.string.icon_button_settings),
                        )
                    }

                    HomeRow(Modifier.align(Alignment.BottomCenter), uiState)

                    AnimatedVisibility(
                        visible = uiState.userAddType == UserAddType.URI,
                        modifier = Modifier.align(Alignment.Center),
                        enter = slideInVertically(),
                        exit = slideOutVertically(),
                    ) {
                        Card(
                            Modifier.fillMaxWidth(0.8f).align(Alignment.Center),
                            shape = MaterialTheme.shapes.extraExtraLarge,
                        ) {
                            Column(
                                modifier = Modifier.padding(15.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    stringResource(Res.string.add_friend_by_id),
                                    style = MaterialTheme.typography.displaySmall,
                                    modifier = Modifier.padding(vertical = 15.dp),
                                )
                                Text(
                                    stringResource(Res.string.this_should_be_sent_over_an_existing_secure_communication_channel),
                                    modifier = Modifier.padding(start = 17.dp),
                                )
                                Spacer(Modifier.height(60.dp))
                                OutlinedTextField(
                                    uiState.uriTextFieldState,
                                    modifier = Modifier.padding(vertical = 30.dp),
                                    placeholder = { Text("Bigsister://[...]") },
                                )

                                Button({}) {
                                    Text("Submit")
                                }
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = uiState.isInSettings,
                enter = slideInHorizontally { a -> a },
                exit = slideOutHorizontally { a -> a },
            ) {
                SettingsPage(configState, { uiState.isInSettings = false })
            }
        }
    }
}

@Composable
fun UserList(users: SnapshotStateList<User>, selectUser: (Int) -> Unit) {
    Column(
        modifier = Modifier.heightIn(max = 600.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        repeat(10) {
            UserListElement(
                users.elementAt(0),
                { selectUser(0) },
            )
            HorizontalDivider(Modifier.fillMaxWidth(0.6f))
        }
    }
}

@Composable
fun HomeRow(modifier: Modifier, uiState: UiState) {
    Row(
        modifier = modifier.padding(bottom = 75.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column {
            AnimatedVisibility(
                visible = (uiState.userAddType == UserAddType.Choosing),
            ) {
                Column {
                    FilledIconButton({ uiState.userAddType = UserAddType.URI }) {
                        Icon(
                            painterResource(Res.drawable.text_field),
                            contentDescription = stringResource(Res.string.icon_button_add_user_by_uri),
                        )
                    }
                    FilledIconButton({ uiState.userAddType = UserAddType.QR }) {
                        Icon(
                            painterResource(Res.drawable.camera),
                            contentDescription = stringResource(Res.string.icon_button_add_user_by_scan),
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
                colors = IconButtonDefaults.filledIconButtonColors(),
            ) {
                Icon(
                    painterResource(Res.drawable.plus),
                    contentDescription = stringResource(Res.string.icon_button_expand_add_user_menu),
                )
            }
        }
        FilledTonalButton(
            onClick = { uiState.isSharingRapidly = !uiState.isSharingRapidly },
            modifier = Modifier.size(120.dp),
            shape = CircleShape,
            colors =
                if (uiState.isSharingRapidly) {
                    ButtonDefaults.buttonColors()
                } else {
                    ButtonDefaults.filledTonalButtonColors()
                },
        ) {
            Text(
                if (uiState.isSharingRapidly) {
                    stringResource(Res.string.stop_sharing_rapidly)
                } else {
                    stringResource(Res.string.start_sharing_rapidly)
                },
                textAlign = TextAlign.Center,
            )
        }
        FilledIconButton({}) {
            Icon(
                painterResource(Res.drawable.share),
                contentDescription = stringResource(Res.string.icon_button_share_yourself),
            )
        }
    }
}
