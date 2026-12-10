package space.pawswap.bigsister

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import bigsister.shared.generated.resources.Res
import bigsister.shared.generated.resources.plus
import bigsister.shared.generated.resources.settings
import bigsister.shared.generated.resources.share
import bigsister.shared.generated.resources.camera
import bigsister.shared.generated.resources.text_field
import bigsister.shared.generated.resources.back_arrow
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher
import com.preat.peekaboo.image.picker.toImageBitmap
import org.jetbrains.compose.resources.painterResource
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(mapElement: @Composable () -> Unit) {
    val uiState by remember { mutableStateOf(UiState(null)) }
    val configState by remember { mutableStateOf(ConfigState()) }
    var users = remember {
        mutableStateListOf(
            User(
                "Dummy User",
                "13254thgbfewty55644t4r3efgthy45",
                true,
                true,
                true,
            )
        )
    }
    MaterialTheme {
        BottomSheetScaffold(
            sheetSwipeEnabled = true,
            sheetContent = {
                Box(
                    Modifier
                        .animateContentSize()
                ) {
                    if (uiState.selectedUser == null) {
                        UserList(
                            users = users,
                            selectUser = { userIndex -> uiState.selectedUser = users.elementAt(userIndex)}
                        )
                    } else {
                        UserProfile(uiState.selectedUser!!, { uiState.selectedUser = null })
                    }
                }
            }
        ) {
            Box {
                mapElement()
                FilledIconButton(
                    { uiState.isInSettings = !uiState.isInSettings },
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 50.dp, end = 15.dp)
                ) {
                    Icon(
                        painterResource(Res.drawable.settings),
                        contentDescription = "A Settings Cog Wheel Icon"
                    )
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
        AnimatedVisibility(
            visible = uiState.isInSettings,
            enter = slideInHorizontally { a -> a },
            exit = slideOutHorizontally { a -> a }
        ) {
            Card(
                modifier = Modifier.fillMaxSize(),

                ) {
                Box {
                    FilledIconButton(
                        onClick = { uiState.isInSettings = false },
                        modifier = Modifier.padding(start = 15.dp, top = 50.dp)
                    ) {
                        Icon(
                            painterResource(Res.drawable.back_arrow),
                            contentDescription = "A Back Arrow Icon"
                        )
                    }
                    Column(
                        modifier = Modifier.padding(vertical = 80.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val singleImagePicker = rememberImagePickerLauncher(
                                selectionMode = SelectionMode.Single,
                                scope = rememberCoroutineScope(),
                                onResult = { pfpBytes ->
                                    configState.pfp = pfpBytes[0]
                                }
                            )
                            OutlinedCard(
                                onClick = {
                                singleImagePicker.launch()
                                },
                                shape = CircleShape,
                                modifier = Modifier.size(150.dp)
                            ) {
                                if (configState.pfp != null) {
                                    val img = configState.pfp!!.toImageBitmap()
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Image(
                                            img,
                                            contentDescription = "Your Profile Picture!",
                                            contentScale = if (img.width > img.height) {ContentScale.FillHeight} else {ContentScale.FillWidth}
                                        )
                                    }
                                }
                            }
                            Text(
                                "Username",
                                style = MaterialTheme.typography.labelSmall
                            )
                            OutlinedTextField(configState.textFieldState)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 15.dp)
                        ) {
                            Text("Transmission Period", modifier = Modifier.weight(10f))
                            ExposedDropdownMenuBox(
                                expanded = configState.transmissionPeriodBoxExpanded,
                                onExpandedChange = { configState.transmissionPeriodBoxExpanded = !configState.transmissionPeriodBoxExpanded },
                                modifier = Modifier.width(90.dp)
                            ) {
                                OutlinedTextField(
                                    TextFieldState(configState.transmissionPeriodString),
                                    readOnly = true,
                                    label = { Text("Seconds") },
                                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).width(
                                        IntrinsicSize.Min)
                                )

                                DropdownMenu(
                                    expanded = configState.transmissionPeriodBoxExpanded,
                                    onDismissRequest = { configState.transmissionPeriodBoxExpanded = false }) {
                                    for (period in arrayOf(15, 30, 60, 120, 240, 480)) {
                                        DropdownMenuItem(
                                            text = { Text(period.toString()) },
                                            onClick = {
                                                configState.transmissionPeriodBoxExpanded =
                                                    false; configState.transmissionPeriod = period
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 15.dp)
                        ) {

                            Text("Visible in introductions", modifier = Modifier.weight(10f))
                            Switch(configState.visibleInIntroductions, {configState.visibleInIntroductions = !configState.visibleInIntroductions})
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserList(users: SnapshotStateList<User>, selectUser: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .heightIn(max = 600.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        repeat(10) {
            UserListElement(
                users.elementAt(0),
                { selectUser(0) })
            HorizontalDivider(Modifier.fillMaxWidth(0.6f))
        }
    }

}