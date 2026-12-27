package com.arprojects.tether.core.designsystem.component

import android.content.res.Configuration.UI_MODE_NIGHT_NO
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arprojects.tether.core.designsystem.theme.TetherTheme

@Preview(name = "Gelap", uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Terang", uiMode = UI_MODE_NIGHT_NO)
annotation class ThemePreviews

@Composable
fun PreviewSurface(content: @Composable () -> Unit) {
    TetherTheme {
        Box(Modifier.background(TetherTheme.colors.background)) {
            content()
        }
    }
}
