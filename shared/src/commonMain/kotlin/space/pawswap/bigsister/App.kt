package space.pawswap.bigsister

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
    MaterialTheme {
        BottomSheetScaffold(
            sheetSwipeEnabled = true,
            sheetContent = {
                Box(Modifier
                    .heightIn(max = 600.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        repeat(10) {
                            UserListElement()
                            HorizontalDivider(Modifier.fillMaxWidth(0.6f))
                        }
                    }
                }
            }
        ) {
           mapElement()
        }
    }
}