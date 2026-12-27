package com.arprojects.tether.core.designsystem.component

import android.content.ClipData
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import com.arprojects.tether.core.designsystem.R
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherMotion
import com.arprojects.tether.core.designsystem.theme.TetherShape
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val CopiedFeedbackDuration = 2.seconds

@Composable
fun CommandField(command: String, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    var copyRequests by remember(command) { mutableIntStateOf(0) }
    var copied by remember(command) { mutableStateOf(false) }

    LaunchedEffect(command, copyRequests) {
        if (copyRequests == 0) return@LaunchedEffect
        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(command, command)))
        copied = true
        delay(CopiedFeedbackDuration)
        copied = false
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(TetherTheme.colors.surface, TetherShape)
            .border(TetherDimens.border, TetherTheme.colors.border, TetherShape)
            .padding(start = TetherSpacing.lg, end = TetherSpacing.xs)
            .padding(vertical = TetherSpacing.xs),
    ) {
        Text(
            text = command,
            style = TetherTheme.typography.monoCaption,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = TetherSpacing.sm),
        )
        Crossfade(
            targetState = copied,
            animationSpec = TetherMotion.fast(),
            label = "copied",
            // Di skrip panjang, tombol yang ikut ke tengah akan berada di luar layar.
            modifier = Modifier.align(Alignment.Top),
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
}

@ThemePreviews
@Composable
private fun CommandFieldPreview() {
    PreviewSurface {
        CommandField(
            command = "adb connect 127.0.0.1:15555",
            modifier = Modifier.padding(TetherSpacing.screen),
        )
    }
}
