package space.pawswap.bigsister

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import bigsister.shared.generated.resources.Res
import bigsister.shared.generated.resources.back_arrow
import bigsister.shared.generated.resources.settings_back_button
import bigsister.shared.generated.resources.settings_display_name_edit_label
import bigsister.shared.generated.resources.settings_transmission_period
import bigsister.shared.generated.resources.settings_transmission_period_units
import bigsister.shared.generated.resources.settings_visible_in_introductions
import bigsister.shared.generated.resources.settings_your_pfp
import com.preat.peekaboo.image.picker.SelectionMode
import com.preat.peekaboo.image.picker.rememberImagePickerLauncher
import com.preat.peekaboo.image.picker.toImageBitmap
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(configState: ConfigState, closeSettings: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxSize(),

        ) {
        Box {
            FilledIconButton(
                onClick = closeSettings,
                modifier = Modifier.padding(start = 15.dp, top = 50.dp)
            ) {
                Icon(
                    painterResource(Res.drawable.back_arrow),
                    contentDescription = stringResource(Res.string.settings_back_button)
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
                                    contentDescription = stringResource(Res.string.settings_your_pfp),
                                    contentScale = if (img.width > img.height) {ContentScale.FillHeight} else {ContentScale.FillWidth}
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(Res.string.settings_display_name_edit_label),
                        style = MaterialTheme.typography.labelSmall
                    )
                    OutlinedTextField(configState.textFieldState)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 15.dp)
                ) {
                    Text(
                        stringResource(Res.string.settings_transmission_period),
                        modifier = Modifier.weight(10f)
                    )
                    ExposedDropdownMenuBox(
                        expanded = configState.transmissionPeriodBoxExpanded,
                        onExpandedChange = { configState.transmissionPeriodBoxExpanded = !configState.transmissionPeriodBoxExpanded },
                        modifier = Modifier.width(90.dp)
                    ) {
                        OutlinedTextField(
                            TextFieldState(configState.transmissionPeriodString),
                            readOnly = true,
                            label = { Text(stringResource(Res.string.settings_transmission_period_units)) },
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
                        .clickable(onClick = {configState.visibleInIntroductions = !configState.visibleInIntroductions})
                ) {

                    // This will definitely need some explanation for what an introduction is added
                    Text(stringResource(Res.string.settings_visible_in_introductions), modifier = Modifier.weight(10f))
                    Switch(configState.visibleInIntroductions, {configState.visibleInIntroductions = !configState.visibleInIntroductions})
                }
            }
        }
    }
}