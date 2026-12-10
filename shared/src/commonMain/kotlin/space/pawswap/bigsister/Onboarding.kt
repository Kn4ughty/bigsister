package space.pawswap.bigsister

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import space.pawswap.bigsister.ui.theme.AppTheme

@Composable
fun OnboardingScreen(onboardingState: OnboardingState) {
    val gotoNext = {
        onboardingState.screenNumber += 1
        onboardingState.canContinue = false
    }

    Column(
        modifier =
            Modifier.background(MaterialTheme.colorScheme.surface)
                .fillMaxSize()
                .safeContentPadding(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProgressionDots(
            5,
            onboardingState.screenNumber,
            modifier = Modifier.fillMaxWidth().padding(10.dp),
        )

        when (onboardingState.screenNumber) {
            0 -> WelcomeScreen(onboardingState)
            1 -> PermissionsScreen(onboardingState)
        }

        ContinueButton(gotoNext, onboardingState.canContinue)
    }
}

@Preview(device = "id:pixel_9", showBackground = true)
@Composable
fun PreviewOnboardingScreen() {
    AppTheme {
        OnboardingScreen(OnboardingState())
    }
}

@Preview(device = "id:pixel_9", showBackground = true)
@Composable
fun DarkPreviewOnboardingScreen() {
    AppTheme(darkTheme = true) {
        OnboardingScreen(OnboardingState())
    }
}

@Composable
fun ContinueButton(onClick: () -> Unit, enabled: Boolean) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.padding(20.dp).fillMaxWidth(),
    ) {
        Text(
            "Continue",
            style = MaterialTheme.typography.headlineMedium,
            color =
                if (enabled) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.outline,
        )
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
                val col =
                    if (n == completed) MaterialTheme.colorScheme.primary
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
fun WelcomeScreen(onboardingState: OnboardingState, modifier: Modifier = Modifier) {
    onboardingState.canContinue = true

    Column(
        modifier = modifier.background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "Welcome to BigSister!",
            style = MaterialTheme.typography.displayLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            "You're in safe paws",
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview(
    showBackground = true,
    device = "id:pixel_9",
)
@Composable
fun PreviewWelcomeScreen() {
    AppTheme(darkTheme = true) {
        WelcomeScreen(OnboardingState())
    }
}

@Composable
fun PermissionsScreen(
    onboardingState: OnboardingState,
    modifier: Modifier = Modifier,
) {

    Column(
        modifier = modifier.background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PlatformPermissionScreen({ bool -> onboardingState.canContinue = bool })
    }
}

@Preview(showBackground = true, device = "id:pixel_9")
@Composable
fun PreviewPermissionsScreen() {
    AppTheme(darkTheme = true) {
        OnboardingScreen(
            onboardingState = OnboardingState().copy(mutableScreenNumber = mutableIntStateOf(1)),
        )
    }
}

@Composable expect fun PlatformPermissionScreen(canContinue: (Boolean) -> Unit)
