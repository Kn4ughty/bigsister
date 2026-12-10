package space.pawswap.bigsister

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun UserListElement(user: User, onClick: () -> Unit) {
    var clicked by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .padding(horizontal =  40.dp)
            .clickable(null, null, onClick = {
                clicked = !clicked
                onClick()
            }),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Card(shape = CircleShape) { Text("PFP\n") }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(user.usr)
            Text(user.uuid,
                style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.weight(1f))
        Text(if (clicked) {"T"} else {"F"})
        Spacer(Modifier.width(10.dp))
        Text("B")

    }
}

@Preview(showBackground = true)
@Composable
fun PreviewUserListElement() {
        UserListElement(getTestUser(), {})
}