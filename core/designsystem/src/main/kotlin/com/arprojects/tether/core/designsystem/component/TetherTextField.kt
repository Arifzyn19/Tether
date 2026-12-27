package com.arprojects.tether.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherShape
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

// SingleLine hanya menyamarkan baris baru dari teks tempelan; tanpa ini "\n" ikut tersimpan di host atau username.
private val StripLineBreaks = InputTransformation {
    for (index in length - 1 downTo 0) {
        if (charAt(index) == '\n' || charAt(index) == '\r') replace(index, index + 1, "")
    }
}

/** Isian teknis (host, port, username), karena itu nilainya memakai mono. */
@Composable
fun TetherTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val colors = TetherTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val borderColor = when {
        errorText != null -> colors.error
        focused -> colors.textPrimary
        else -> colors.border
    }

    BasicTextField(
        state = state,
        inputTransformation = StripLineBreaks,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = TetherTheme.typography.mono.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.textPrimary),
        keyboardOptions = keyboardOptions,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (errorText != null) error(errorText) },
        decorator = { innerTextField ->
            Column(verticalArrangement = Arrangement.spacedBy(TetherSpacing.sm)) {
                Text(text = label, style = TetherTheme.typography.caption, color = colors.textSecondary)
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = TetherDimens.control)
                        .background(colors.surface, TetherShape)
                        .border(TetherDimens.border, borderColor, TetherShape)
                        .padding(horizontal = TetherSpacing.lg, vertical = TetherSpacing.md),
                ) {
                    if (state.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = TetherTheme.typography.mono,
                            color = colors.textSecondary,
                        )
                    }
                    innerTextField()
                }
                if (errorText != null) {
                    Text(text = errorText, style = TetherTheme.typography.caption, color = colors.error)
                }
            }
        },
    )
}

@ThemePreviews
@Composable
private fun TetherTextFieldPreview() {
    PreviewSurface {
        Column(
            verticalArrangement = Arrangement.spacedBy(TetherSpacing.xl),
            modifier = Modifier.padding(TetherSpacing.screen),
        ) {
            TetherTextField(state = rememberTextFieldState(), label = "Host", placeholder = "203.0.113.7")
            TetherTextField(
                state = rememberTextFieldState("99999"),
                label = "Port SSH",
                errorText = "Port harus antara 1 dan 65535",
            )
        }
    }
}
