package space.pawswap.bigsister

import android.Manifest
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import bigsister.shared.generated.resources.Res
import bigsister.shared.generated.resources.onboarding_permission_location
import bigsister.shared.generated.resources.onboarding_permission_location_background
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalPermissionsApi::class)
@Composable
actual fun PlatformPermissionScreen(canContinue: (Boolean) -> Unit) {

    var locationPermissionState: PermissionState? = null
    var backgroundLocationPermissionState: PermissionState? = null

    val updateCanContinue = {
        canContinue(
            locationPermissionState!!.status.isGranted &&
                backgroundLocationPermissionState!!.status.isGranted,
        )
    }

    locationPermissionState =
        rememberPermissionState(
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) {
            updateCanContinue()
        }
    backgroundLocationPermissionState =
        rememberPermissionState(Manifest.permission.ACCESS_BACKGROUND_LOCATION) {
            updateCanContinue()
        }

    updateCanContinue()

    Column(
        modifier = Modifier.padding(25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            onClick = { locationPermissionState.launchPermissionRequest() },
            enabled = !locationPermissionState.status.isGranted,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(Res.string.onboarding_permission_location))
        }

        Button(
            onClick = { backgroundLocationPermissionState.launchPermissionRequest() },
            enabled = !backgroundLocationPermissionState.status.isGranted,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(Res.string.onboarding_permission_location_background))
        }
    }
}
