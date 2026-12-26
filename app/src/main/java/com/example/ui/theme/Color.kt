package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Exact Wavers design tokens for Warm Paper (default), Obsidian Dark,
 * and always-Obsidian Dark Glassmorphism floating overlays.
 */
@Immutable
data class WaversColorTokens(
    val paper: Color,
    val paperSoft: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSunken: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val inkInverse: Color,
    val gilt: Color,
    val giltSoft: Color,
    val giltGlow: Color,
    val accent: Color,
    val accentSoft: Color,
    val sage: Color,
    val sageSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val ring: Color,
    val ringStrong: Color,
    val gridLine: Color,
    val backdrop: Color,
    val stage: Color,
    // Always Obsidian Dark Glassmorphism (floating nav capsule & pairing popup)
    val glassBg: Color,
    val glassBgDeep: Color,
    val glassBorder: Color,
    val glassBorderStrong: Color,
    val glassInk: Color,
    val glassMuted: Color,
    val glassSubtle: Color,
    val glassSurface: Color,
    val glassSurfaceHover: Color,
    val glassGilt: Color,
    val glassAccent: Color,
    val glassSage: Color,
    val glassCtaBg: Color,
    val glassCtaInk: Color,
)

private val SharedGlassBg = Color(0xD10F0E0D) // rgba(15,14,13,0.82)
private val SharedGlassBgDeep = Color(0xEB0C0B0A) // rgba(12,11,10,0.92)
private val SharedGlassBorder = Color(0x2EFFFFFF) // rgba(255,255,255,0.18)
private val SharedGlassBorderStrong = Color(0x47FFFFFF) // rgba(255,255,255,0.28)
private val SharedGlassInk = Color(0xFFF7F3EC)
private val SharedGlassMuted = Color(0xADF7F3EC) // 68%
private val SharedGlassSubtle = Color(0x7AF7F3EC) // 48%
private val SharedGlassSurface = Color(0x14FFFFFF) // 8%
private val SharedGlassSurfaceHover = Color(0x24FFFFFF) // 14%
private val SharedGlassGilt = Color(0xFFDFB86C)
private val SharedGlassAccent = Color(0xFFE58365)
private val SharedGlassSage = Color(0xFF86BA9C)
private val SharedGlassCtaBg = Color(0xFFF7F3EC)
private val SharedGlassCtaInk = Color(0xFF181512)

val PaperColorTokens = WaversColorTokens(
    paper = Color(0xFFF9F6F0),
    paperSoft = Color(0xFFF5F0E6),
    surface = Color(0xFFF1EBE0),
    surfaceElevated = Color(0xFFFFFDF9),
    surfaceSunken = Color(0xFFECE5D8),
    ink = Color(0xFF3C322C),
    inkMuted = Color(0xFF65574D),
    inkSubtle = Color(0xFF827368),
    inkInverse = Color(0xFFF9F6F0),
    gilt = Color(0xFFA97F36),
    giltSoft = Color(0x24A97F36),
    giltGlow = Color(0x47B0873E),
    accent = Color(0xFFB3563C),
    accentSoft = Color(0x21B3563C),
    sage = Color(0xFF3F634F),
    sageSoft = Color(0x1F3F634F),
    amber = Color(0xFF8F631B),
    amberSoft = Color(0x1F8F631B),
    ring = Color(0x173C322C),
    ringStrong = Color(0x293C322C),
    gridLine = Color(0x1F3C322C),
    backdrop = Color(0x700F0E0D),
    stage = Color(0xFFEFEAE0),
    glassBg = SharedGlassBg,
    glassBgDeep = SharedGlassBgDeep,
    glassBorder = SharedGlassBorder,
    glassBorderStrong = SharedGlassBorderStrong,
    glassInk = SharedGlassInk,
    glassMuted = SharedGlassMuted,
    glassSubtle = SharedGlassSubtle,
    glassSurface = SharedGlassSurface,
    glassSurfaceHover = SharedGlassSurfaceHover,
    glassGilt = SharedGlassGilt,
    glassAccent = SharedGlassAccent,
    glassSage = SharedGlassSage,
    glassCtaBg = SharedGlassCtaBg,
    glassCtaInk = SharedGlassCtaInk,
)

val ObsidianColorTokens = WaversColorTokens(
    paper = Color(0xFF0F0E0D),
    paperSoft = Color(0xFF141311),
    surface = Color(0xFF1B1916),
    surfaceElevated = Color(0xFF211E1B),
    surfaceSunken = Color(0xFF13110F),
    ink = Color(0xFFF2ECE2),
    inkMuted = Color(0xFFB8AD9F),
    inkSubtle = Color(0xFF8B8075),
    inkInverse = Color(0xFF171411),
    gilt = Color(0xFFDFB86C),
    giltSoft = Color(0x24DFB86C),
    giltGlow = Color(0x47DFB86C),
    accent = Color(0xFFE58365),
    accentSoft = Color(0x29E58365),
    sage = Color(0xFF86BA9C),
    sageSoft = Color(0x2486BA9C),
    amber = Color(0xFFE2B462),
    amberSoft = Color(0x24E2B462),
    ring = Color(0x1CFFF8EC),
    ringStrong = Color(0x38FFF8EC),
    gridLine = Color(0x1FFFF8EC),
    backdrop = Color(0x9E000000),
    stage = Color(0xFF090807),
    glassBg = SharedGlassBg,
    glassBgDeep = SharedGlassBgDeep,
    glassBorder = SharedGlassBorder,
    glassBorderStrong = SharedGlassBorderStrong,
    glassInk = SharedGlassInk,
    glassMuted = SharedGlassMuted,
    glassSubtle = SharedGlassSubtle,
    glassSurface = SharedGlassSurface,
    glassSurfaceHover = SharedGlassSurfaceHover,
    glassGilt = SharedGlassGilt,
    glassAccent = SharedGlassAccent,
    glassSage = SharedGlassSage,
    glassCtaBg = SharedGlassCtaBg,
    glassCtaInk = SharedGlassCtaInk,
)
