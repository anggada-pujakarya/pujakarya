package com.pujakarya.tracker.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Palette sampled from the PUJAKARYA hero logo:
// light sky blue at the top of the letters fading into a slate blue-grey, on warm off-white paper.
val Sky = Color(0xFF7FB8DA)
val SkySoft = Color(0xFFBCD9EB)
val SkyPale = Color(0xFFE2EDF4)
val Steel = Color(0xFF6390AE)
val Slate = Color(0xFF4A6274)
val SlateDeep = Color(0xFF34495A)
val Ink = Color(0xFF25323C)
val Paper = Color(0xFFF0EFEB)
val PaperDeep = Color(0xFFE5E3DD)
val PaperLight = Color(0xFFF8F7F4)
val Stone = Color(0xFF8C8479)
val Mist = Color(0xFF66737D)
val Rose = Color(0xFFB4574E)

val NightBg = Color(0xFF1B232A)
val NightSurface = Color(0xFF232D35)
val NightHigh = Color(0xFF2D3943)

/** The logo's signature fade: sky on top, slate at the bottom. */
val BrandGradient: Brush = Brush.verticalGradient(listOf(Sky, Slate))
val BrandGradientHorizontal: Brush = Brush.horizontalGradient(listOf(Sky, Slate))
