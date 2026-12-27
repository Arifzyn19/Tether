package com.arprojects.tether.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherMotion
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

private val TrackWidth = 44.dp
private val TrackHeight = 24.dp
private val ThumbSize = 16.dp
private val ThumbInset = (TrackHeight - ThumbSize) / 2

/** Seluruh baris bisa diketuk, jadi sakelarnya sendiri hanya gambar. */
@Composable
fun TetherSwitchRow(
    title: String,
    supportingText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TetherSpacing.lg),
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .heightIn(min = TetherDimens.control)
                .padding(horizontal = TetherSpacing.screen, vertical = TetherSpacing.lg),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(TetherSpacing.xs),
                modifier = Modifier.weight(1f),
            ) {
                Text(text = title, style = TetherTheme.typography.body)
                Text(
                    text = supportingText,
                    style = TetherTheme.typography.caption,
                    color = TetherTheme.colors.textSecondary,
                )
            }
            Switch(checked)
        }
        HorizontalDivider(thickness = TetherDimens.border, color = TetherTheme.colors.border)
    }
}

@Composable
private fun Switch(checked: Boolean) {
    val colors = TetherTheme.colors
    val track by animateColorAsState(
        targetValue = if (checked) colors.action else colors.surface,
        animationSpec = TetherMotion.fast(),
        label = "track",
    )
    val thumb by animateColorAsState(
        targetValue = if (checked) colors.onAction else colors.textSecondary,
        animationSpec = TetherMotion.fast(),
        label = "thumb",
    )
    val position by animateDpAsState(
        targetValue = if (checked) TrackWidth - ThumbSize - ThumbInset else ThumbInset,
        animationSpec = TetherMotion.fast(),
        label = "position",
    )
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .size(TrackWidth, TrackHeight)
            .background(track, CircleShape)
            .border(TetherDimens.border, if (checked) colors.action else colors.textSecondary, CircleShape),
    ) {
        Box(
            Modifier
                .offset { IntOffset(position.roundToPx(), 0) }
                .size(ThumbSize)
                .background(thumb, CircleShape),
        )
    }
}

@ThemePreviews
@Composable
private fun TetherSwitchRowPreview() {
    PreviewSurface {
        Column {
            TetherSwitchRow(
                title = "Mulai otomatis",
                supportingText = "Sambungkan sendiri setelah HP menyala",
                checked = true,
                onCheckedChange = {},
            )
            TetherSwitchRow(
                title = "Mulai otomatis",
                supportingText = "Sambungkan sendiri setelah HP menyala",
                checked = false,
                onCheckedChange = {},
            )
        }
    }
}
