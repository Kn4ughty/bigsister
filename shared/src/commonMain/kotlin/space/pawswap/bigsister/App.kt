package space.pawswap.bigsister

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(mapElement: @Composable () -> Unit) {
    MaterialTheme {
        BottomSheetScaffold(
            sheetContent = {
                Column {
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                    Text("Hi")
                }
            }
        ) {
           mapElement()
        }
    }
}