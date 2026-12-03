@file:OptIn(ExperimentalPermissionsApi::class)

package de.yanneckreiss.mlkittutorial.ui

import android.Manifest
import androidx.compose.runtime.Composable
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.ui.camera.CameraScreen
import de.yanneckreiss.mlkittutorial.ui.no_permission.NoPermissionScreen

/** Scanner entry: the camera once permission is granted, otherwise the ask-for-camera screen. */
@Composable
fun MainScreen(
    utilityType: UtilityType = UtilityType.ELECTRICITY,
    onNavigateBack: () -> Unit,
    onTypeReading: (utility: UtilityType, prefill: String) -> Unit,
    onSaved: (id: Int, utility: UtilityType, value: Double) -> Unit,
) {
    val cameraPermissionState: PermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    if (cameraPermissionState.status.isGranted) {
        CameraScreen(
            utilityType = utilityType,
            onNavigateBack = onNavigateBack,
            onTypeReading = onTypeReading,
            onSaved = onSaved,
        )
    } else {
        NoPermissionScreen(cameraPermissionState::launchPermissionRequest, onTypeInstead = { onTypeReading(utilityType, "") })
    }
}
