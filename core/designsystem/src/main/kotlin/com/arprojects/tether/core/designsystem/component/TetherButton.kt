package com.arprojects.tether.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherShape
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

enum class TetherButtonStyle { Primary, Secondary }

@Composable
fun TetherButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TetherButtonStyle = TetherButtonStyle.Primary,
    enabled: Boolean = true,
) {
    val colors = TetherTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isFilled = enabled && style == TetherButtonStyle.Primary
    val containerColor = when {
        isFilled -> colors.action
        enabled -> Color.Transparent
        else -> colors.surface
    }
    val contentColor = when {
        isFilled -> colors.onAction
        enabled -> colors.textPrimary
        else -> colors.textSecondary
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.98f)
            .clip(TetherShape)
            .background(containerColor)
            .then(
                if (isFilled) {
                    Modifier
                } else {
                    Modifier.border(BorderStroke(TetherDimens.border, colors.border), TetherShape)
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = TetherDimens.control)
            .padding(horizontal = TetherSpacing.xl, vertical = TetherSpacing.lg),
    ) {
        Text(
            text = text,
            style = TetherTheme.typography.label,
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

@ThemePreviews
@Composable
private fun TetherButtonPreview() {
    PreviewSurface {
        Column(
            verticalArrangement = Arrangement.spacedBy(TetherSpacing.md),
            modifier = Modifier.padding(TetherSpacing.screen),
        ) {
            TetherButton(text = "Sambungkan", onClick = {})
            TetherButton(text = "Putuskan", onClick = {}, style = TetherButtonStyle.Secondary)
            TetherButton(text = "Lanjut", onClick = {}, enabled = false)
        }
    }
}
