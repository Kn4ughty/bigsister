package space.pawswap.bigsister

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import space.pawswap.bigsister.ui.theme.AppTheme


@Composable
fun OnboardingScreen() {
    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
        ProgressionDots(5, 0, modifier = Modifier.fillMaxWidth().padding(10.dp))
        WelcomeScreen(onClick = {})
    }

}

@Preview(device = "id:pixel_9", showBackground = true)
@Composable
fun PreviewOnboardingScreen() {
    AppTheme {
        OnboardingScreen()
    }
}

@Preview(device = "id:pixel_9", showBackground = true)
@Composable
fun DarkPreviewOnboardingScreen() {
    AppTheme(darkTheme = true) {
        OnboardingScreen()
    }
}

@Composable
fun ProgressionDots(count: Int, completed: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(
            count,
            { n ->
                val col = if (n == completed) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
                Box(
                    modifier =
                        Modifier.clip(MaterialTheme.shapes.small)
                            .background(col)
                            .width(10.dp)
                            .height(10.dp),
                )
            },
        )
    }
}

@Preview(
    widthDp = 200,
    heightDp = 20,
    showBackground = true,
)
@Composable
fun PreviewProgressionDots() {
    AppTheme {
        ProgressionDots(
            10,
            5,
        )
    }
}

@Composable
fun WelcomeScreen(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {

        Spacer(modifier = Modifier.weight(1f))

        Text(
            "Welcome to BigSister!",
            style = MaterialTheme.typography.displayLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            "You're in safe hands",
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        ) {
            Text(
                "Continue",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }

}

@Preview(
    showBackground = true,
    device = "id:pixel_9",
)
@Composable
fun PreviewWelcomeScreen() {
    AppTheme(darkTheme = true) {
        WelcomeScreen({})
    }
}