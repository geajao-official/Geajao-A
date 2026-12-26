package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// User-Requested Forest Green → Meadow Lime → Botanical Cream Palette
val TealAbyss = Color(0xFF1B3B1A)     // Deep forest anchor / rich dark header
val TealOcean = Color(0xFF2E5D2C)     // Mid-dark pine green primary
val TealLagoon = Color(0xFF5B8F43)    // Vibrant leaf moss accent
val AquaMint = Color(0xFF8FCF6A)      // Bright meadow lime highlight
val SeafoamSoft = Color(0xFFC7E9A5)   // Soft sage containers & glow borders
val IceMintBg = Color(0xFFF3FBE6)     // Crisp luminous botanical cream background
val BurgundyDepth = Color(0xFF2B010B) // Deep wine/oxblood heritage accent
val CrimsonRegal = Color(0xFF8F001A)  // Rich cadet crimson crest accent

// Clean Core Palette mapped directly to the Forest / Moss / Lime family
val GeajaoBluePrimary = TealOcean
val GeajaoBlueDeep = TealAbyss
val GeajaoSkyAccent = TealLagoon
val GeajaoBlueSoft = IceMintBg
val GeajaoBlueContainer = SeafoamSoft
val GeajaoBlueBorder = Color(0xFFB4DF8F)

val GeajaoWhite = Color(0xFFFFFFFF)
val GeajaoIceBg = IceMintBg
val GeajaoGreySurface = Color(0xFFE6F4D3)
val GeajaoGreyBorder = Color(0xFFB7D996)
val GeajaoInkPrimary = Color(0xFF10240F)
val GeajaoInkSecondary = Color(0xFF355633)

// Semantic Accent Colors (deep-forest dark mode & crisp light-mode harmony)
val CadetNavyDeep = Color(0xFF0E1F0D)
val CadetNavySurface = Color(0xFF152D14)
val CadetNavyCard = Color(0xFF1D3A1B)
val CadetNavyElevated = Color(0xFF264B24)

val BrassGold = TealLagoon
val BrassGoldBright = AquaMint
val BrassGoldContainer = SeafoamSoft

val AmberHonor = Color(0xFFD97706)
val AmberContainer = Color(0xFFFEF3C7)

val EmeraldVerified = TealOcean
val EmeraldContainer = SeafoamSoft

val CrimsonHonor = CrimsonRegal
val CrimsonContainer = Color(0xFFFBE4E8)

val CyanTactical = AquaMint
val CyanContainer = Color(0xFFDCF2C2)

val VioletModerator = TealAbyss
val VioletContainer = Color(0xFFD4EEB6)

val AlabasterText = IceMintBg
val SlateTextSecondary = Color(0xFF8BBF7E)
val SlateBorder = Color(0xFF346232)

// Light mode explicit references
val LightParchmentBg = IceMintBg
val LightSurface = Color(0xFFF8FDEF)
val LightNavyPrimary = TealAbyss
val LightBrassSecondary = TealLagoon

// Reusable Forest → Moss → Lime Gradients
fun geajaoPrimaryBlueGradient(): Brush = Brush.linearGradient(
    colors = listOf(TealAbyss, TealOcean, TealLagoon, AquaMint)
)

fun geajaoSoftHeaderGradient(): Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFBFEF5), IceMintBg, Color(0xFFE4F4CF))
)

fun geajaoCardTintGradient(): Brush = Brush.linearGradient(
    colors = listOf(Color(0xFFF9FDF2), IceMintBg, Color(0xFFE2F3CC))
)

fun geajaoDeepTealGradient(): Brush = Brush.linearGradient(
    colors = listOf(TealAbyss, TealOcean, TealLagoon)
)

fun geajaoWaveformGradient(): Brush = Brush.horizontalGradient(
    colors = listOf(TealAbyss, TealOcean, TealLagoon, AquaMint, SeafoamSoft)
)

fun geajaoCrestAccentGradient(): Brush = Brush.linearGradient(
    colors = listOf(BurgundyDepth, CrimsonRegal, TealAbyss)
)
