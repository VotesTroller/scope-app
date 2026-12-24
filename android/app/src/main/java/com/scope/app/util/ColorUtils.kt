package com.scope.app.util

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object ColorUtils {
    val PRESETS = listOf(
        "#ef4444", // Red
        "#ea580c", // Orange
        "#d97706", // Amber
        "#16a34a", // Green
        "#0d9488", // Teal
        "#3b82f6", // Blue
        "#6366f1", // Indigo
        "#9333ea", // Purple
        "#db2777", // Pink
        "#475569", // Slate
    )

    private val KEYWORD_COLORS = mapOf(
        "math" to "#3b82f6",
        "calc" to "#3b82f6",
        "alg" to "#3b82f6",
        "phys" to "#8b5cf6",
        "chem" to "#10b981",
        "bio" to "#22c55e",
        "sci" to "#22c55e",
        "eng" to "#f59e0b",
        "lit" to "#f59e0b",
        "hist" to "#d97706",
        "geo" to "#059669",
        "art" to "#ec4899",
        "des" to "#ec4899",
        "mus" to "#db2777",
        "comp" to "#64748b",
        "code" to "#64748b",
        "dev" to "#64748b",
        "tech" to "#64748b",
        "bus" to "#0ea5e9",
        "econ" to "#0ea5e9",
    )

    private const val DASHBOARD_BG_HEX = "#0f172a"

    fun parseHexColor(hex: String?, fallback: Color = Color(0xFF3B82F6)): Color {
        if (hex.isNullOrBlank()) return fallback
        return try {
            val clean = hex.trim().removePrefix("#")
            val full = when (clean.length) {
                3 -> "${clean[0]}${clean[0]}${clean[1]}${clean[1]}${clean[2]}${clean[2]}"
                6 -> clean
                else -> return fallback
            }
            Color(android.graphics.Color.parseColor("#$full"))
        } catch (_: Exception) {
            fallback
        }
    }

    private fun hexToRgb(hex: String): Triple<Int, Int, Int>? {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6) return null
        return try {
            val r = clean.substring(0, 2).toInt(16)
            val g = clean.substring(2, 4).toInt(16)
            val b = clean.substring(4, 6).toInt(16)
            Triple(r, g, b)
        } catch (_: Exception) {
            null
        }
    }

    private fun rgbToHex(r: Int, g: Int, b: Int): String {
        return String.format("#%02x%02x%02x", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    }

    private fun relativeLuminance(r: Int, g: Int, b: Int): Double {
        val vals = listOf(r, g, b).map {
            val v = it / 255.0
            if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return vals[0] * 0.2126 + vals[1] * 0.7152 + vals[2] * 0.0722
    }

    fun contrastRatio(hex1: String, hex2: String = DASHBOARD_BG_HEX): Double {
        val c1 = hexToRgb(hex1) ?: return 1.0
        val c2 = hexToRgb(hex2) ?: return 1.0
        val l1 = relativeLuminance(c1.first, c1.second, c1.third)
        val l2 = relativeLuminance(c2.first, c2.second, c2.third)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun findReadableColor(hex: String): String {
        var current = hex
        var attempts = 0
        while (contrastRatio(current) < 4.5 && attempts < 20) {
            val rgb = hexToRgb(current) ?: break
            val r = (rgb.first + (255 - rgb.first) * 0.15).roundToInt()
            val g = (rgb.second + (255 - rgb.second) * 0.15).roundToInt()
            val b = (rgb.third + (255 - rgb.third) * 0.15).roundToInt()
            current = rgbToHex(r, g, b)
            attempts++
        }
        return current
    }

    fun suggestColor(subjectName: String): String {
        if (subjectName.isBlank()) return PRESETS.random()
        val lower = subjectName.lowercase()
        for ((key, color) in KEYWORD_COLORS) {
            if (lower.contains(key)) return color
        }
        var hash = 0
        for (ch in lower) {
            hash = ch.code + ((hash shl 5) - hash)
        }
        return PRESETS[abs(hash) % PRESETS.size]
    }

    /** Matches TaskItem.tsx red -> yellow -> green gradient interpolation */
    fun progressColor(percentage: Float): Color {
        val p = percentage.coerceIn(0f, 100f)
        val (r, g, b) = if (p <= 50f) {
            val ratio = p / 50f
            Triple(
                239f + (234f - 239f) * ratio,
                68f + (179f - 68f) * ratio,
                68f + (8f - 68f) * ratio
            )
        } else {
            val ratio = (p - 50f) / 50f
            Triple(
                234f + (34f - 234f) * ratio,
                179f + (197f - 179f) * ratio,
                8f + (94f - 8f) * ratio
            )
        }
        return Color(r.roundToInt(), g.roundToInt(), b.roundToInt())
    }
}
