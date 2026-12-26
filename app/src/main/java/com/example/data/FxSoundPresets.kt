package com.example.data

import com.example.domain.EqBand
import com.example.domain.FxMacroEnabled
import com.example.domain.FxMacroSet
import com.example.domain.FxPreset
import com.example.domain.PresetSource
import kotlin.math.roundToInt

/**
 * Verbatim presets extracted from FxSound 1.2.16.0:
 * - 13 Unique Factory Presets (General default through Transcription)
 * - 12 User Pack Presets (4 distinct macro curves documented in duplicateGroup)
 *
 * Raw .fac Main[0..5] (0–127) normalized to 0.0–10.0 via raw / 12.7.
 */
object FxSoundPresets {
    val ALL: List<FxPreset> = listOf(
        FxPreset(
            id = "factory-general",
            name = "General",
            source = PresetSource.FACTORY,
            sourceFile = "1.fac",
            description = "Balanced everyday profile tuned for mixed podcasts, video, and music.",
            macros = FxMacroSet(4.0f, 0.0f, 2.0f, 5.0f, 5.0f, FxMacroEnabled(true, true, true, true, true), listOf(51, 0, 0, 25, 64, 64)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(115.0f, 0.0f), EqBand(250.0f, 1.0f), EqBand(450.0f, 2.0f), EqBand(630.0f, 0.0f),
                EqBand(1250.0f, -1.0f), EqBand(2700.0f, 0.0f), EqBand(5300.0f, -1.0f), EqBand(7500.0f, -2.0f), EqBand(13000.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "factory-movies",
            name = "Movies",
            source = PresetSource.FACTORY,
            sourceFile = "10.fac",
            description = "Cinema midrange warmth with wide dynamic headroom and crisp air.",
            macros = FxMacroSet(4.7f, 3.9f, 0.0f, 6.7f, 2.8f, FxMacroEnabled(true, true, true, true, true), listOf(60, 50, 0, 0, 85, 35)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(115.734f, 0.0f), EqBand(250.0f, 2.0f), EqBand(396.85f, 0.0f), EqBand(734.867f, 2.0f),
                EqBand(1360.79f, 2.0f), EqBand(2519.84f, 1.0f), EqBand(5350.0f, -1.0f), EqBand(8640.48f, 0.0f), EqBand(13800.0f, 2.0f),
            ),
        ),
        FxPreset(
            id = "factory-music",
            name = "Music",
            source = PresetSource.FACTORY,
            sourceFile = "2.fac",
            description = "Warm low-mid body paired with gentle treble sparkle and subtle width.",
            macros = FxMacroSet(3.9f, 2.8f, 2.8f, 1.6f, 4.7f, FxMacroEnabled(true, true, true, true, true), listOf(50, 35, 0, 35, 20, 60)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(110.0f, 2.0f), EqBand(250.0f, 2.0f), EqBand(370.0f, 1.0f), EqBand(650.0f, 0.0f),
                EqBand(1200.0f, 0.0f), EqBand(2130.0f, 0.0f), EqBand(4550.0f, -1.0f), EqBand(6850.0f, 0.0f), EqBand(16000.0f, 2.0f),
            ),
        ),
        FxPreset(
            id = "factory-bass-boost",
            name = "Bass Boost",
            source = PresetSource.FACTORY,
            sourceFile = "8.fac",
            description = "Sub-bass and mid-bass elevation with tamed upper-mid glare.",
            macros = FxMacroSet(2.4f, 2.8f, 2.8f, 1.6f, 5.9f, FxMacroEnabled(true, true, true, true, true), listOf(30, 35, 0, 35, 20, 75)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(98.0f, 3.0f), EqBand(158.3f, 3.0f), EqBand(345.0f, 2.0f), EqBand(541.867f, 1.0f),
                EqBand(1170.0f, -1.0f), EqBand(2519.84f, -1.0f), EqBand(4666.12f, -1.0f), EqBand(8640.48f, -1.0f), EqBand(14650.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "factory-voice",
            name = "Voice",
            source = PresetSource.FACTORY,
            sourceFile = "3.fac",
            description = "Focused vocal intelligibility with bass boost disabled.",
            macros = FxMacroSet(5.7f, 0.0f, 0.0f, 7.5f, 0.0f, FxMacroEnabled(true, false, false, true, false), listOf(72, 0, 0, 0, 95, 0)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(115.734f, -4.0f), EqBand(214.311f, -2.0f), EqBand(396.85f, 2.0f), EqBand(734.867f, 4.0f),
                EqBand(1360.79f, 5.0f), EqBand(3430.8f, 3.0f), EqBand(5250.0f, 3.0f), EqBand(6300.0f, 5.0f), EqBand(11770.0f, -11.0f),
            ),
        ),
        FxPreset(
            id = "factory-gaming",
            name = "Gaming",
            source = PresetSource.FACTORY,
            sourceFile = "5.fac",
            description = "Mid-bass punch and upper-treble edge for spatial cues.",
            macros = FxMacroSet(2.8f, 0.0f, 0.0f, 6.7f, 2.8f, FxMacroEnabled(true, false, false, true, true), listOf(35, 0, 0, 0, 85, 35)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(128.75f, 0.0f), EqBand(238.311f, 2.0f), EqBand(444.0f, 2.0f), EqBand(805.0f, 2.0f),
                EqBand(1360.79f, 0.0f), EqBand(2519.84f, -1.0f), EqBand(4400.12f, -1.0f), EqBand(7930.48f, 2.0f), EqBand(12570.0f, 2.0f),
            ),
        ),
        FxPreset(
            id = "factory-volume-boost",
            name = "Volume Boost",
            source = PresetSource.FACTORY,
            sourceFile = "4.fac",
            description = "Maximum dynamic loudness elevation for low-output headphones.",
            macros = FxMacroSet(2.5f, 1.6f, 0.0f, 8.1f, 2.8f, FxMacroEnabled(true, true, true, true, true), listOf(32, 20, 0, 0, 103, 35)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(101.0f, 3.0f), EqBand(240.0f, 2.0f), EqBand(396.85f, 2.0f), EqBand(734.867f, 0.0f),
                EqBand(1360.79f, 0.0f), EqBand(2519.84f, 1.0f), EqBand(4670.0f, 1.0f), EqBand(11760.0f, 2.0f), EqBand(16000.0f, 2.0f),
            ),
        ),
        FxPreset(
            id = "factory-streaming-video",
            name = "Streaming Video",
            source = PresetSource.FACTORY,
            sourceFile = "9.fac",
            description = "Lightly lifted vocal band tuned for compressed web streams.",
            macros = FxMacroSet(2.8f, 2.8f, 0.0f, 4.3f, 2.8f, FxMacroEnabled(true, true, false, true, true), listOf(35, 35, 0, 0, 54, 35)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(115.734f, 0.0f), EqBand(214.311f, 0.0f), EqBand(396.85f, 0.0f), EqBand(734.867f, 1.0f),
                EqBand(1360.79f, 1.0f), EqBand(2519.84f, 1.0f), EqBand(5350.0f, -1.0f), EqBand(8640.48f, 0.0f), EqBand(13800.0f, 2.0f),
            ),
        ),
        FxPreset(
            id = "factory-tv",
            name = "TV",
            source = PresetSource.FACTORY,
            sourceFile = "11.fac",
            description = "Broadcast clarity with light surround space for spoken shows.",
            macros = FxMacroSet(3.9f, 3.9f, 1.6f, 4.7f, 3.5f, FxMacroEnabled(true, true, true, true, true), listOf(50, 50, 0, 20, 60, 45)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(115.734f, 0.0f), EqBand(250.0f, 1.0f), EqBand(396.85f, 0.0f), EqBand(734.867f, 1.0f),
                EqBand(1360.79f, 0.0f), EqBand(2519.84f, 1.0f), EqBand(5350.0f, -1.0f), EqBand(8640.48f, -1.0f), EqBand(13800.0f, 2.0f),
            ),
        ),
        FxPreset(
            id = "factory-transcription",
            name = "Transcription",
            source = PresetSource.FACTORY,
            sourceFile = "12.fac",
            description = "Extreme low/high cut isolating human speech consonants for note-taking.",
            macros = FxMacroSet(7.9f, 0.0f, 0.0f, 9.1f, 5.9f, FxMacroEnabled(true, false, false, true, true), listOf(100, 0, 0, 0, 115, 75)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(86.0f, -12.0f), EqBand(250.0f, 7.0f), EqBand(293.0f, 2.0f), EqBand(615.0f, -1.0f),
                EqBand(1320.0f, 7.0f), EqBand(3430.0f, 0.0f), EqBand(4630.0f, 10.0f), EqBand(6360.0f, 3.0f), EqBand(11770.0f, -12.0f),
            ),
        ),
        FxPreset(
            id = "factory-classic-processing",
            name = "Classic Processing",
            source = PresetSource.FACTORY,
            sourceFile = "6.fac",
            description = "Flat EQ relying purely on classic FxSound harmonic macros.",
            macros = FxMacroSet(4.7f, 2.8f, 4.7f, 4.7f, 5.5f, FxMacroEnabled(true, true, true, true, true), listOf(60, 35, 0, 60, 60, 70)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(115.734f, 0.0f), EqBand(214.311f, 0.0f), EqBand(396.85f, 0.0f), EqBand(734.867f, 0.0f),
                EqBand(1360.79f, 0.0f), EqBand(2519.84f, 0.0f), EqBand(4666.12f, 0.0f), EqBand(8640.48f, 0.0f), EqBand(13500.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "factory-light-processing",
            name = "Light Processing",
            source = PresetSource.FACTORY,
            sourceFile = "7.fac",
            description = "Minimal harmonic touch that preserves studio mix balance.",
            macros = FxMacroSet(2.0f, 0.0f, 2.8f, 0.4f, 1.6f, FxMacroEnabled(true, false, true, true, true), listOf(25, 0, 0, 35, 5, 20)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(115.734f, -1.0f), EqBand(214.311f, 1.0f), EqBand(396.85f, 1.0f), EqBand(734.867f, -1.0f),
                EqBand(1360.79f, -1.0f), EqBand(2519.84f, -2.0f), EqBand(4666.12f, -1.0f), EqBand(8640.48f, -1.0f), EqBand(13600.0f, 1.0f),
            ),
        ),
        FxPreset(
            id = "factory-default",
            name = "Default",
            source = PresetSource.FACTORY,
            sourceFile = "Default.fac",
            description = "Neutral flat bypass curve copied verbatim from Factsoft/Default.fac.",
            macros = FxMacroSet(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, FxMacroEnabled(true, true, true, true, true), listOf(0, 0, 0, 0, 0, 0)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(121.5f, 0.0f), EqBand(225.0f, 0.0f), EqBand(416.5f, 0.0f), EqBand(770.5f, 0.0f),
                EqBand(1425.0f, 0.0f), EqBand(2645.0f, 0.0f), EqBand(4895.0f, 0.0f), EqBand(9060.0f, 0.0f), EqBand(13885.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-70-s",
            name = "70's",
            source = PresetSource.USER_PACK,
            sourceFile = "70's.fac",
            description = "User pack preset. Shares macro curve 'vintage-rock-curve'.",
            duplicateGroup = "vintage-rock-curve",
            macros = FxMacroSet(6.0f, 0.0f, 7.0f, 3.0f, 6.0f, FxMacroEnabled(true, true, true, true, true), listOf(76, 0, 0, 89, 38, 76)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(110.0f, 2.0f), EqBand(200.0f, 1.0f), EqBand(295.0f, 3.0f), EqBand(650.0f, 1.0f),
                EqBand(1200.0f, 1.0f), EqBand(2150.0f, 0.0f), EqBand(4550.0f, 2.0f), EqBand(6300.0f, -1.0f), EqBand(16000.0f, -1.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-80-s",
            name = "80's",
            source = PresetSource.USER_PACK,
            sourceFile = "80's.fac",
            description = "User pack preset. Shares macro curve 'vintage-rock-curve'.",
            duplicateGroup = "vintage-rock-curve",
            macros = FxMacroSet(6.0f, 0.0f, 7.0f, 3.0f, 6.0f, FxMacroEnabled(true, true, true, true, true), listOf(76, 0, 0, 89, 38, 76)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(110.0f, 2.0f), EqBand(200.0f, 1.0f), EqBand(295.0f, 3.0f), EqBand(650.0f, 1.0f),
                EqBand(1200.0f, 1.0f), EqBand(2120.0f, 0.0f), EqBand(4550.0f, 2.0f), EqBand(6300.0f, -1.0f), EqBand(16000.0f, -1.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-alternative-rock",
            name = "Alternative Rock",
            source = PresetSource.USER_PACK,
            sourceFile = "Alternative Rock.fac",
            description = "User pack preset. Shares macro curve 'alt-jazz-curve'.",
            duplicateGroup = "alt-jazz-curve",
            macros = FxMacroSet(3.9f, 1.6f, 0.0f, 4.7f, 4.7f, FxMacroEnabled(true, true, false, true, true), listOf(50, 20, 0, 0, 60, 60)),
            bands = listOf(
                EqBand(62.5f, 4.72f), EqBand(115.0f, 0.0f), EqBand(250.0f, 1.0f), EqBand(450.0f, 2.0f), EqBand(630.0f, 0.0f),
                EqBand(1250.0f, -1.0f), EqBand(2700.0f, 0.0f), EqBand(5300.0f, -1.0f), EqBand(7500.0f, -2.0f), EqBand(13000.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-classic-rock",
            name = "Classic Rock",
            source = PresetSource.USER_PACK,
            sourceFile = "Classic Rock.fac",
            description = "User pack preset. Shares macro curve 'vintage-rock-curve'.",
            duplicateGroup = "vintage-rock-curve",
            macros = FxMacroSet(6.0f, 0.0f, 7.0f, 3.0f, 6.0f, FxMacroEnabled(true, true, true, true, true), listOf(76, 0, 0, 89, 38, 76)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(110.0f, 2.0f), EqBand(200.0f, 1.0f), EqBand(295.0f, 3.0f), EqBand(650.0f, 1.0f),
                EqBand(1200.0f, 1.0f), EqBand(2130.0f, 0.0f), EqBand(4550.0f, 2.0f), EqBand(6360.0f, -1.0f), EqBand(16000.0f, -1.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-classical",
            name = "Classical",
            source = PresetSource.USER_PACK,
            sourceFile = "Classical.fac",
            description = "User pack preset. Shares macro curve 'alt-jazz-curve'.",
            duplicateGroup = "alt-jazz-curve",
            macros = FxMacroSet(3.9f, 1.6f, 0.0f, 4.7f, 4.7f, FxMacroEnabled(true, true, false, true, true), listOf(50, 20, 0, 0, 60, 60)),
            bands = listOf(
                EqBand(62.5f, 4.72f), EqBand(115.0f, 0.0f), EqBand(250.0f, 1.0f), EqBand(450.0f, 2.0f), EqBand(630.0f, 0.0f),
                EqBand(1250.0f, -1.0f), EqBand(2700.0f, 0.0f), EqBand(5300.0f, -1.0f), EqBand(7500.0f, -2.0f), EqBand(13000.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-jazz",
            name = "Jazz",
            source = PresetSource.USER_PACK,
            sourceFile = "Jazz.fac",
            description = "User pack preset. Shares macro curve 'alt-jazz-curve'.",
            duplicateGroup = "alt-jazz-curve",
            macros = FxMacroSet(3.9f, 1.6f, 0.0f, 4.7f, 4.7f, FxMacroEnabled(true, true, false, true, true), listOf(50, 20, 0, 0, 60, 60)),
            bands = listOf(
                EqBand(62.5f, 4.72f), EqBand(115.0f, 0.0f), EqBand(250.0f, 1.0f), EqBand(450.0f, 2.0f), EqBand(630.0f, 0.0f),
                EqBand(1250.0f, -1.0f), EqBand(2700.0f, 0.0f), EqBand(5300.0f, -1.0f), EqBand(7500.0f, -2.0f), EqBand(13000.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-metal",
            name = "Metal",
            source = PresetSource.USER_PACK,
            sourceFile = "Metal.fac",
            description = "User pack preset. Shares macro curve 'metal-rb-curve'.",
            duplicateGroup = "metal-rb-curve",
            macros = FxMacroSet(2.0f, 1.6f, 3.0f, 3.0f, 2.0f, FxMacroEnabled(true, true, false, true, true), listOf(25, 20, 0, 38, 38, 25)),
            bands = listOf(
                EqBand(62.5f, 1.97f), EqBand(109.43f, 1.0f), EqBand(266.54f, 1.0f), EqBand(293.0f, 0.0f), EqBand(738.37f, 0.0f),
                EqBand(1355.22f, 0.0f), EqBand(2567.15f, 0.0f), EqBand(4719.84f, 0.0f), EqBand(8573.18f, 0.0f), EqBand(16000.0f, 1.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-modern-country",
            name = "Modern Country",
            source = PresetSource.USER_PACK,
            sourceFile = "Modern Country.fac",
            description = "User pack preset. Shares macro curve 'vintage-rock-curve'.",
            duplicateGroup = "vintage-rock-curve",
            macros = FxMacroSet(6.0f, 0.0f, 7.0f, 3.0f, 6.0f, FxMacroEnabled(true, true, true, true, true), listOf(76, 0, 0, 89, 38, 76)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(110.0f, 2.0f), EqBand(185.0f, 1.0f), EqBand(285.0f, 3.0f), EqBand(625.0f, 1.0f),
                EqBand(1200.0f, 1.0f), EqBand(2130.0f, 0.0f), EqBand(4550.0f, 2.0f), EqBand(6360.0f, -1.0f), EqBand(16000.0f, -1.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-modern-rock",
            name = "Modern Rock",
            source = PresetSource.USER_PACK,
            sourceFile = "Modern Rock.fac",
            description = "User pack preset. Shares macro curve 'modern-pop-curve'.",
            duplicateGroup = "modern-pop-curve",
            macros = FxMacroSet(3.0f, 0.0f, 1.0f, 7.0f, 2.0f, FxMacroEnabled(true, true, true, true, true), listOf(38, 0, 0, 13, 89, 25)),
            bands = listOf(
                EqBand(62.5f, 1.97f), EqBand(90.0f, 0.0f), EqBand(230.0f, 0.0f), EqBand(370.0f, -1.0f), EqBand(650.0f, -2.0f),
                EqBand(1200.0f, -3.0f), EqBand(2125.0f, -3.0f), EqBand(5300.0f, -2.0f), EqBand(10000.0f, -1.0f), EqBand(12000.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-pop",
            name = "Pop",
            source = PresetSource.USER_PACK,
            sourceFile = "Pop.fac",
            description = "User pack preset. Shares macro curve 'modern-pop-curve'.",
            duplicateGroup = "modern-pop-curve",
            macros = FxMacroSet(3.0f, 0.0f, 1.0f, 7.0f, 2.0f, FxMacroEnabled(true, true, true, true, true), listOf(38, 0, 0, 13, 89, 25)),
            bands = listOf(
                EqBand(62.5f, 1.97f), EqBand(110.0f, 0.0f), EqBand(230.0f, 0.0f), EqBand(370.0f, -1.0f), EqBand(650.0f, -2.0f),
                EqBand(1200.0f, -3.0f), EqBand(2150.0f, -3.0f), EqBand(5300.0f, -2.0f), EqBand(10000.0f, -1.0f), EqBand(12000.0f, 0.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-r-b",
            name = "R&B",
            source = PresetSource.USER_PACK,
            sourceFile = "R&B.fac",
            description = "User pack preset. Shares macro curve 'metal-rb-curve'.",
            duplicateGroup = "metal-rb-curve",
            macros = FxMacroSet(2.0f, 1.6f, 3.0f, 3.0f, 2.0f, FxMacroEnabled(true, true, false, true, true), listOf(25, 20, 0, 38, 38, 25)),
            bands = listOf(
                EqBand(62.5f, 1.97f), EqBand(109.43f, 1.0f), EqBand(266.54f, 1.0f), EqBand(293.0f, 0.0f), EqBand(738.37f, 0.0f),
                EqBand(1355.22f, 0.0f), EqBand(2567.15f, 0.0f), EqBand(4719.84f, 0.0f), EqBand(8573.18f, 0.0f), EqBand(16000.0f, 1.0f),
            ),
        ),
        FxPreset(
            id = "user_pack-trap",
            name = "Trap",
            source = PresetSource.USER_PACK,
            sourceFile = "Trap.fac",
            description = "User pack preset. Shares macro curve 'vintage-rock-curve'.",
            duplicateGroup = "vintage-rock-curve",
            macros = FxMacroSet(6.0f, 0.0f, 7.0f, 3.0f, 6.0f, FxMacroEnabled(true, true, true, true, true), listOf(76, 0, 0, 89, 38, 76)),
            bands = listOf(
                EqBand(62.5f, 0.0f), EqBand(100.0f, 2.0f), EqBand(180.0f, 1.0f), EqBand(290.0f, 3.0f), EqBand(650.0f, 1.0f),
                EqBand(1200.0f, 1.0f), EqBand(2200.0f, 0.0f), EqBand(4550.0f, 2.0f), EqBand(6363.0f, -1.0f), EqBand(16000.0f, -1.0f),
            ),
        ),
    )

    fun byId(id: String): FxPreset = ALL.firstOrNull { it.id == id } ?: ALL.first()

    val flatDefault: FxPreset get() = byId("factory-default")

    fun formatFrequency(hz: Float): String {
        return if (hz >= 1000f) {
            val k = hz / 1000f
            if (k >= 10f || k % 1f != 0f) {
                String.format("%.1fk", k)
            } else {
                "${k.roundToInt()}k"
            }
        } else {
            hz.roundToInt().toString()
        }
    }
}
