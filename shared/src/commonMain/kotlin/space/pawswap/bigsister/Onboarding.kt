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
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bigsister.shared.generated.resources.Res
import bigsister.shared.generated.resources.onboarding_continue_button
import bigsister.shared.generated.resources.onboarding_delivery_server_instruction
import bigsister.shared.generated.resources.onboarding_finished
import bigsister.shared.generated.resources.onboarding_welcome_subtext
import bigsister.shared.generated.resources.onboarding_welcome_text
import org.jetbrains.compose.resources.stringResource
import space.pawswap.bigsister.ui.theme.AppTheme


// https://uxcam.com/blog/10-apps-with-great-user-onboarding/

@Composable
fun OnboardingScreen(onboardingState: OnboardingState) {
    val gotoNext = {
        onboardingState.screenNumber += 1
        onboardingState.canContinue = false
        if (onboardingState.screenNumber == 5) {
            onboardingState.completed = true;
        }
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
            2 -> ProfileSetup(onboardingState)
            3 -> ServerSetup(onboardingState)
            4 -> FinishedSetup(onboardingState)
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
            stringResource(Res.string.onboarding_continue_button),
            style = MaterialTheme.typography.headlineMedium,
            color =
                if (enabled) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.outline,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProgressionDots(count: Int, completed: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(
            count,
        ) { n ->
            val col =
                if (n == completed) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
            Box(
                modifier =
                    Modifier.clip(shape = MaterialShapes.Pentagon.toShape())
                        .background(col)
                        .width(10.dp)
                        .height(10.dp),
            )
        }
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
            stringResource(Res.string.onboarding_welcome_text),
            style = MaterialTheme.typography.displayLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(50.dp))
        Text(
            stringResource(Res.string.onboarding_welcome_subtext),
            style = MaterialTheme.typography.titleLargeEmphasized,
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

@Composable
fun ProfileSetup(onboardingState: OnboardingState) {
    onboardingState.canContinue = true
    Text("Profile setup page (todo)", color = MaterialTheme.colorScheme.onSurface)
}

@Preview(showBackground = true, device = "id:pixel_9")
@Composable
fun PreviewProfileScreen() {
    AppTheme {
        OnboardingScreen(
            onboardingState = OnboardingState().copy(mutableScreenNumber = mutableIntStateOf(2)),
        )
    }
}

@Composable
fun ServerSetup(onboardingState: OnboardingState) {
    onboardingState.canContinue = true
    Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(Res.string.onboarding_delivery_server_instruction),
            textAlign = TextAlign.Left,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(30.dp))
        TextField(
            state = rememberTextFieldState(initialText = "https://bigsister.pawswap.space"),
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(showBackground = true, device = "id:pixel_9")
@Composable
fun PreviewServerSetup() {
    AppTheme(darkTheme = true) {
        OnboardingScreen(
            onboardingState = OnboardingState().copy(mutableScreenNumber = mutableIntStateOf(3)),
        )
    }
}

@Composable
fun FinishedSetup(onboardingState: OnboardingState) {
    onboardingState.canContinue = true
    Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(Res.string.onboarding_finished),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true, device = "id:pixel_9")
@Composable
fun PreviewFinishedSetup() {
    AppTheme(darkTheme = true) {
        OnboardingScreen(
            onboardingState = OnboardingState().copy(mutableScreenNumber = mutableIntStateOf(4)),
        )
    }
}
