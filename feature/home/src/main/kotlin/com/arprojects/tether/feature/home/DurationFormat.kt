package com.arprojects.tether.feature.home

import java.util.Locale
import kotlin.time.Duration

internal fun Duration.toClockText(): String = toComponents { hours, minutes, seconds, _ ->
    String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds)
}
