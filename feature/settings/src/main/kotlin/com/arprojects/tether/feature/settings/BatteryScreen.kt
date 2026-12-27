package com.arprojects.tether.feature.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.arprojects.tether.core.designsystem.component.TetherButton
import com.arprojects.tether.core.designsystem.component.TetherButtonStyle
import com.arprojects.tether.core.designsystem.component.TetherTopBar
import com.arprojects.tether.core.designsystem.component.ThemePreviews
import com.arprojects.tether.core.designsystem.theme.TetherDimens
import com.arprojects.tether.core.designsystem.theme.TetherSpacing
import com.arprojects.tether.core.designsystem.theme.TetherTheme

@Composable
fun BatteryRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    var isUnrestricted by remember { mutableStateOf(context.isBatteryUnrestricted()) }
    LifecycleResumeEffect(context) {
        isUnrestricted = context.isBatteryUnrestricted()
        onPauseOrDispose {}
    }
    BatteryScreen(
        isUnrestricted = isUnrestricted,
        ownBrand = remember { PhoneBrand.of(Build.MANUFACTURER) },
        onBack = onBack,
        onRequestUnrestricted = context::requestUnrestrictedBattery,
        onOpenAppInfo = context::openAppInfo,
    )
}

@Composable
internal fun BatteryScreen(
    isUnrestricted: Boolean,
    ownBrand: PhoneBrand?,
    onBack: () -> Unit,
    onRequestUnrestricted: () -> Unit,
    onOpenAppInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(TetherTheme.colors.background)
            .safeDrawingPadding(),
    ) {
        TetherTopBar(title = stringResource(R.string.settings_battery), onBack = onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(TetherSpacing.xl),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TetherSpacing.screen, vertical = TetherSpacing.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(TetherSpacing.sm)) {
                Text(
                    stringResource(
                        if (isUnrestricted) R.string.battery_status_unrestricted else R.string.battery_status_restricted,
                    ),
                )
                SecondaryText(stringResource(R.string.battery_brand_intro))
            }
            // Panduan merek HP ini paling atas, sisanya tetap ada jika mereknya salah dikenali.
            PhoneBrand.entries.sortedByDescending { it == ownBrand }.forEach { brand ->
                HorizontalDivider(thickness = TetherDimens.border, color = TetherTheme.colors.border)
                BrandGuide(brand, isOwn = brand == ownBrand)
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(TetherSpacing.sm),
            modifier = Modifier.padding(TetherSpacing.screen),
        ) {
            if (!isUnrestricted) {
                TetherButton(text = stringResource(R.string.battery_allow), onClick = onRequestUnrestricted)
            }
            TetherButton(
                text = stringResource(R.string.battery_open_app_info),
                onClick = onOpenAppInfo,
                style = TetherButtonStyle.Secondary,
            )
        }
    }
}

@Composable
private fun BrandGuide(brand: PhoneBrand, isOwn: Boolean) {
    val name = stringResource(brand.nameRes)
    Column(verticalArrangement = Arrangement.spacedBy(TetherSpacing.sm)) {
        Text(
            text = if (isOwn) stringResource(R.string.battery_own_brand, name) else name,
            style = TetherTheme.typography.title,
            modifier = Modifier.semantics { heading() },
        )
        brand.steps.forEachIndexed { index, step ->
            SecondaryText("${index + 1}. ${stringResource(step)}")
        }
    }
}

@Composable
private fun SecondaryText(text: String) {
    Text(text = text, style = TetherTheme.typography.caption, color = TetherTheme.colors.textSecondary)
}

@ThemePreviews
@Composable
private fun BatteryScreenPreview() {
    TetherTheme {
        BatteryScreen(
            isUnrestricted = false,
            ownBrand = PhoneBrand.Samsung,
            onBack = {},
            onRequestUnrestricted = {},
            onOpenAppInfo = {},
        )
    }
}
