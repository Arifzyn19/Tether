package com.arprojects.tether.core.designsystem.component

import android.content.ClipData
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import com.arprojects.tether.core.designsystem.R
import com.arprojects.tether.core.designsystem.theme.TetherMotion
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val CopiedFeedbackDuration = 2.seconds

@Composable
fun CopyButton(text: String, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val currentText by rememberUpdatedState(text)
    var copyRequests by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copyRequests) {
        if (copyRequests == 0) return@LaunchedEffect
        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(null, currentText)))
        copied = true
        delay(CopiedFeedbackDuration)
        copied = false
    }

    Crossfade(
        targetState = copied,
        animationSpec = TetherMotion.fast(),
        label = "copied",
        modifier = modifier,
    ) { isCopied ->
        TetherIconButton(
            icon = if (isCopied) R.drawable.ic_check else R.drawable.ic_copy,
            contentDescription = stringResource(
                if (isCopied) R.string.designsystem_copied else R.string.designsystem_copy,
            ),
            onClick = { copyRequests++ },
        )
    }
}

@ThemePreviews
@Composable
private fun CopyButtonPreview() {
    PreviewSurface {
        CopyButton(text = "adb connect 127.0.0.1:15555")
    }
}
