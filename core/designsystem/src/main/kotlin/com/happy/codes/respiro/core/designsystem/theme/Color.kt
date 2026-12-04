package com.happy.codes.respiro.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/** Respiro design tokens: dark-first, fixed palette. Names match the "Design tokens" board. */
object RespiroColors {
    // Surface
    val Ground = Color(0xFF0F1112)
    val Nav = Color(0xFF15181A)
    val Card = Color(0xFF181B1C)
    val Chip = Color(0xFF1D2123)
    val Raised = Color(0xFF23282A)
    val Line = Color(0xFF262B2D)
    val Inset = Color(0xFF212526) // fields and segmented tracks inside cards
    val Divider = Color(0xFF2E3335)
    val Dashed = Color(0xFF394043)

    // Text
    val Chalk = Color(0xFFF2F1ED)
    val Muted = Color(0xFFA5ABAD)
    val Dim = Color(0xFF8F979A)

    // Accent
    val Accent = Color(0xFFC6F135)
    val AccentDim = Color(0xFFB1D82B)
    val AccentTrack = Color(0xFFA8CF22)
    val AccentBorder = Color(0xFF3A4710) // outline of Pro-locked cards
    val OnAccentMuted = Color(0xFF2E3A05)

    // State
    val Error = Color(0xFFFF8A7A)
    val ErrorTrack = Color(0xFF3A2220) // behind "remove" plate chips
    val Disabled = Color(0xFF5B6366)
    val DisabledOnAccent = Color(0xFF6B8210)

    // Plates, competition colours
    val PlateRed = Color(0xFFE5484D)
    val PlateBlue = Color(0xFF3E7BFA)
    val PlateYellow = Color(0xFFF5C518)
    val PlateGreen = Color(0xFF2EB872)
    val PlateWhite = Chalk
    val PlateOther = Muted
    val PlateBlack = Color(0xFF111314) // 2.5 kg competition plate, always drawn with [PlateBlackEdge]
    val PlateBlackEdge = Color(0xFF8F979A)
    val PlateChrome = Color(0xFFC9CED1) // 1.25 kg and smaller competition plates
    val Scrim = Color(0x9E050606) // 62% over the ground, under sheets

    // Barbell drawing
    val Sleeve = Color(0xFFA9B0B2)
    val Shaft = Color(0xFF6E777A)
    val Collar = Color(0xFF2A3033)
    val CollarEdge = Color(0xFF8A9396)
}
