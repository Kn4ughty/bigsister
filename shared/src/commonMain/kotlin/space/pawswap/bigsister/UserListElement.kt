package space.pawswap.bigsister

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Preview
@Composable
fun UserListElement() {
    Row(
        modifier = Modifier.fillMaxWidth().height(100.dp).padding(horizontal =  40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(shape = CircleShape) { Text("PFP\n") }
        Spacer(Modifier.width(10.dp))
        Column {
            Text("Username")
            Text("uuiduuiduuiduuid",
                style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.weight(1f))
        Text("W")
        Spacer(Modifier.width(10.dp))
        Text("B")

    }
}