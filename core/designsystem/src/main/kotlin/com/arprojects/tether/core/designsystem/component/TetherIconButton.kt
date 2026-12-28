package com.arprojects.tether.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.arprojects.tether.core.designsystem.R
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherMotion
import com.arprojects.tether.core.designsystem.theme.TetherShape
import com.arprojects.tether.core.designsystem.theme.TetherTheme

@Composable
fun TetherIconButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val color = TetherTheme.colors.textPrimary
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(TetherDimens.touchTarget)
            .pressScale(interactionSource, pressedScale = 0.94f)
            .clip(TetherShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = color),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
    ) {
        // Hanya gambarnya yang berganti. Jika tombolnya ikut diganti, fokus TalkBack hilang.
        Crossfade(targetState = icon, animationSpec = TetherMotion.fast(), label = "icon") { currentIcon ->
            Icon(
                painter = painterResource(currentIcon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(TetherDimens.icon),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun TetherIconButtonPreview() {
    PreviewSurface {
        TetherIconButton(icon = R.drawable.ic_settings, contentDescription = "Pengaturan", onClick = {})
    }
}
