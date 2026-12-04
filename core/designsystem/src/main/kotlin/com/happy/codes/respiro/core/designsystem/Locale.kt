package com.happy.codes.respiro.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/** The locale the UI is shown in (follows the in-app language choice). */
@Composable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]
