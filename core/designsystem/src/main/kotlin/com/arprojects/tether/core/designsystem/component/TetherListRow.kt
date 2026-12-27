package com.arprojects.tether.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

@Composable
fun TetherListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    supportingStyle: TextStyle = TetherTheme.typography.caption,
) {
    Column(modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(TetherSpacing.xs, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = TetherDimens.control)
                .padding(horizontal = TetherSpacing.screen, vertical = TetherSpacing.lg),
        ) {
            Text(text = title, style = TetherTheme.typography.body)
            if (supportingText != null) {
                Text(text = supportingText, style = supportingStyle, color = TetherTheme.colors.textSecondary)
            }
        }
        HorizontalDivider(thickness = TetherDimens.border, color = TetherTheme.colors.border)
    }
}

@ThemePreviews
@Composable
private fun TetherListRowPreview() {
    PreviewSurface {
        Column {
            TetherListRow(
                title = "VPS",
                supportingText = "root@203.0.113.7:22",
                supportingStyle = TetherTheme.typography.monoCaption,
                onClick = {},
            )
            TetherListRow(title = "Log", onClick = {})
        }
    }
}
