package space.pawswap.bigsister

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun UserProfile(user: User, onBackButtonClicked: () -> Unit) {
    Box {
        FilledTonalIconButton(
            onBackButtonClicked,
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Text("<")
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(shape = CircleShape) {
                Text("\n\n\n               PFP               \n\n\n")
            }
            Text(user.usr)
            Text(user.uuid, style = MaterialTheme.typography.labelSmall)

            Spacer(Modifier.height(100.dp))
        }
    }
}