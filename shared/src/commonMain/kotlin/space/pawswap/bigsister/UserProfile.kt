package space.pawswap.bigsister

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bigsister.shared.generated.resources.Res
import bigsister.shared.generated.resources.back_arrow
import bigsister.shared.generated.resources.user_profile_block_user
import bigsister.shared.generated.resources.user_profile_close
import bigsister.shared.generated.resources.user_profile_falsify_location
import bigsister.shared.generated.resources.user_profile_request_introductions
import bigsister.shared.generated.resources.user_profile_share_battery_checkbox_label
import bigsister.shared.generated.resources.user_profile_share_connection_checkbox_label
import bigsister.shared.generated.resources.user_profile_share_location_checkbox_label
import bigsister.shared.generated.resources.user_profile_share_permission_heading
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import space.pawswap.bigsister.ui.theme.AppTheme

@Composable
fun UserProfile(user: User, onBackButtonClicked: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        FilledTonalIconButton(
            onBackButtonClicked,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 30.dp)
        ) {
            Icon(
                painterResource(Res.drawable.back_arrow),
                contentDescription = stringResource(Res.string.user_profile_close)
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(0.8f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(shape = CircleShape) {
                Text("\n\n\n               PFP               \n\n\n")
            }
            Text(
                user.usr,
                style = MaterialTheme.typography.displaySmall
            )
            Text(
                user.uuid,
                style = MaterialTheme.typography.labelSmall,
            )
            Spacer(Modifier.height(10.dp))
            Row {
                // these are placeholders
                Text("BATTERY")
                Spacer(Modifier.width(20.dp))
                Text("WIRELESS")
            }
            HorizontalDivider(Modifier.fillMaxWidth(0.7f).padding(vertical = 15.dp))
            Text(
                stringResource(Res.string.user_profile_share_permission_heading),
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                Modifier.clickable(
                    onClick = {user.canViewLocation = !user.canViewLocation}
                )
            ) {
                Text(
                    stringResource(Res.string.user_profile_share_location_checkbox_label),
                    modifier = Modifier.weight(1f)
                )
                Checkbox(user.canViewLocation, {user.canViewLocation = !user.canViewLocation})
            }
            Row(
                Modifier.clickable(
                    onClick = {user.canViewBattery = !user.canViewBattery}
                )
            ) {
                Text(
                    stringResource(Res.string.user_profile_share_battery_checkbox_label),
                    modifier = Modifier.weight(1f)
                )
                Checkbox(user.canViewBattery, {user.canViewBattery = !user.canViewBattery})
            }
            Row(
                Modifier.clickable(
                    onClick = {user.canViewConnection = !user.canViewConnection}
                )
            ) {
                Text(
                    stringResource(Res.string.user_profile_share_connection_checkbox_label),
                    modifier = Modifier.weight(1f)
                )
                Checkbox(user.canViewConnection, {user.canViewConnection = !user.canViewConnection})
            }
            HorizontalDivider(Modifier.fillMaxWidth(0.7f).padding(vertical = 15.dp))
            Row {
                FilledTonalButton({}) {
                    Text(
                        stringResource(Res.string.user_profile_falsify_location),
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.width(30.dp))

                FilledTonalButton({}) {
                    Text(
                        stringResource(Res.string.user_profile_block_user, user.usr),
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(15.dp))
            FilledTonalButton({}) {
                Text(
                    stringResource(Res.string.user_profile_request_introductions),
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewUserProfile() {
    AppTheme {
        UserProfile(getTestUser(), onBackButtonClicked = {})
    }
}