package de.yanneckreiss.mlkittutorial.ui.no_permission

import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import androidx.compose.material.icons.filled.Keyboard
import android.os.Build.VERSION.SDK_INT
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import de.yanneckreiss.cameraxtutorial.R

@Composable
fun NoPermissionScreen(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    onTypeInstead: (() -> Unit)? = null,
) {
    NoPermissionContent(
        onRequestPermission = onRequestPermission,
        modifier = modifier,
        onTypeInstead = onTypeInstead,
    )
}

@Composable
fun NoPermissionContent(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    onTypeInstead: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Text(
                textAlign = TextAlign.Center,
                text = "Grant this permission to scan your meter."
            )
//            AsyncImage(
//                model = R.drawable.,
//                contentDescription = "Scan GIF",
//                imageLoader = imageLoader,
//                modifier = Modifier.size(200.dp)
//            )
            HkButton(
                text = "Grant camera permission",
                onClick = onRequestPermission,
                leadingIcon = Icons.Default.Camera
            )
            // Without the camera you can still log by typing (progress 2.7).
            if (onTypeInstead != null) {
                HkButton(
                    text = "Type the reading instead",
                    onClick = onTypeInstead,
                    variant = HkButtonVariant.Secondary,
                    leadingIcon = Icons.Default.Keyboard
                )
            }
        }
    }
}

@Preview
@Composable
private fun Preview_NoPermissionContent() {
    NoPermissionContent(
        onRequestPermission = {}
    )
}

