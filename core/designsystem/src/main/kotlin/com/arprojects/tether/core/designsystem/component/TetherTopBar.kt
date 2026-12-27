package com.arprojects.tether.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.arprojects.tether.core.designsystem.R
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

// Ikon 20dp berada di tengah target sentuh 48dp; tanpa koreksi ini ikon tampak menjorok dari margin layar.
private val IconInset = (TetherDimens.touchTarget - TetherDimens.icon) / 2

@Composable
fun TetherTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = TetherDimens.control)
            .padding(
                start = if (onBack == null) TetherSpacing.screen else TetherSpacing.screen - IconInset,
                end = TetherSpacing.screen - IconInset,
            ),
    ) {
        if (onBack != null) {
            TetherIconButton(
                icon = R.drawable.ic_arrow_left,
                contentDescription = stringResource(R.string.designsystem_back),
                onClick = onBack,
            )
        }
        Text(
            text = title,
            style = TetherTheme.typography.title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        actions()
    }
}

@ThemePreviews
@Composable
private fun TetherTopBarPreview() {
    PreviewSurface {
        TetherTopBar(title = "Pengaturan", onBack = {})
    }
}
