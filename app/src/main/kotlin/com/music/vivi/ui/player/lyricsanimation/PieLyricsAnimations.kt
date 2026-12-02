package com.music.vivi.ui.player.lyricsanimation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.vivi.constants.LyricsAnimationStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

enum class PieMotionMode {
    VIVI_FLUID,
    SWIPE,
    SIGNATURE,
    BOUNCY,
    EXPRESSIVE,
}

data class PieStyleSpec(
    val style: LyricsAnimationStyle,
    val motionMode: PieMotionMode,
    val wipeFeatherDp: Dp,
    val sweepExponent: Float,
    val unsungAlpha: Float,
    val activeLineScale: Float,
    val inactiveLineScale: Float,
    val pressedScale: Float,
    val settleMs: Int,
    val staggerSteps: Int,
    val lineFalloffAlphas: List<Float>,
    val lineFalloffBlurs: List<Dp>,
    val glowRoomDp: Dp,
    val primaryGlowAlpha: Float,
    val primaryGlowRadiusDp: Dp,
    val secondaryGlowAlpha: Float,
    val secondaryGlowRadiusDp: Dp,
    val frontierGlintAlpha: Float,
    val frontierGlintWidthDp: Dp,
    val wordMaxScale: Float,
    val wordHorizontalGlideDp: Float,
    val maxOverhangPadDp: Dp,
    val settleTailMs: Long,
) {
    val isPie: Boolean get() = motionMode != PieMotionMode.VIVI_FLUID
}

fun pieStyleSpecFor(style: LyricsAnimationStyle): PieStyleSpec = when (style) {
    LyricsAnimationStyle.PIE_SWIPE -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.SWIPE,
        wipeFeatherDp = 14.dp,
        sweepExponent = 1.0f,
        unsungAlpha = 0.48f,
        activeLineScale = 1.0f,
        inactiveLineScale = 0.985f,
        pressedScale = 0.965f,
        settleMs = 320,
        staggerSteps = 2,
        lineFalloffAlphas = listOf(1f, 0.78f, 0.64f, 0.52f, 0.44f, 0.38f),
        lineFalloffBlurs = listOf(0.dp, 0.8.dp, 1.2.dp, 1.8.dp, 1.8.dp),
        glowRoomDp = 10.dp,
        primaryGlowAlpha = 0.26f,
        primaryGlowRadiusDp = 3.dp,
        secondaryGlowAlpha = 0f,
        secondaryGlowRadiusDp = 0.dp,
        frontierGlintAlpha = 0.24f,
        frontierGlintWidthDp = 16.dp,
        wordMaxScale = 1.012f,
        wordHorizontalGlideDp = 1.5f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 320L,
    )

    LyricsAnimationStyle.PIE_SIGNATURE -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.SIGNATURE,
        wipeFeatherDp = 34.dp,
        sweepExponent = 1.0f,
        unsungAlpha = 0.42f,
        activeLineScale = 1.0f,
        inactiveLineScale = 0.98f,
        pressedScale = 0.96f,
        settleMs = 400,
        staggerSteps = 3,
        lineFalloffAlphas = listOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f),
        lineFalloffBlurs = listOf(0.dp, 1.dp, 1.3.dp, 2.0.dp, 2.6.dp),
        glowRoomDp = 10.dp,
        primaryGlowAlpha = 0.60f,
        primaryGlowRadiusDp = 7.dp,
        secondaryGlowAlpha = 0f,
        secondaryGlowRadiusDp = 0.dp,
        frontierGlintAlpha = 0f,
        frontierGlintWidthDp = 0.dp,
        wordMaxScale = 1.045f,
        wordHorizontalGlideDp = 0f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 450L,
    )

    LyricsAnimationStyle.PIE_BOUNCY -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.BOUNCY,
        wipeFeatherDp = 20.dp,
        sweepExponent = 0.62f,
        unsungAlpha = 0.42f,
        activeLineScale = 1.0f,
        inactiveLineScale = 0.955f,
        pressedScale = 0.94f,
        settleMs = 340,
        staggerSteps = 3,
        lineFalloffAlphas = listOf(1f, 0.72f, 0.56f, 0.44f, 0.36f, 0.30f),
        lineFalloffBlurs = listOf(0.dp, 1.dp, 1.2.dp, 1.9.dp, 2.5.dp),
        glowRoomDp = 12.dp,
        primaryGlowAlpha = 0.72f,
        primaryGlowRadiusDp = 5.dp,
        secondaryGlowAlpha = 0f,
        secondaryGlowRadiusDp = 0.dp,
        frontierGlintAlpha = 0.16f,
        frontierGlintWidthDp = 14.dp,
        wordMaxScale = 1.095f,
        wordHorizontalGlideDp = 0f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 600L,
    )

    LyricsAnimationStyle.PIEXPRESSIVE -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.EXPRESSIVE,
        wipeFeatherDp = 40.dp,
        sweepExponent = 0.88f,
        unsungAlpha = 0.34f,
        activeLineScale = 1.02f,
        inactiveLineScale = 0.93f,
        pressedScale = 0.92f,
        settleMs = 460,
        staggerSteps = 4,
        lineFalloffAlphas = listOf(1f, 0.68f, 0.50f, 0.36f, 0.28f, 0.22f),
        lineFalloffBlurs = listOf(0.dp, 1.5.dp, 2.4.dp, 3.4.dp, 4.2.dp),
        glowRoomDp = 14.dp,
        primaryGlowAlpha = 0.84f,
        primaryGlowRadiusDp = 5.dp,
        secondaryGlowAlpha = 0.44f,
        secondaryGlowRadiusDp = 14.dp,
        frontierGlintAlpha = 0.32f,
        frontierGlintWidthDp = 24.dp,
        wordMaxScale = 1.13f,
        wordHorizontalGlideDp = 0f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 520L,
    )

    else -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.VIVI_FLUID,
        wipeFeatherDp = WIPE_FEATHER,
        sweepExponent = 1.0f,
        unsungAlpha = UNSUNG_ALPHA,
        activeLineScale = 1.0f,
        inactiveLineScale = 0.98f,
        pressedScale = 0.96f,
        settleMs = 400,
        staggerSteps = 3,
        lineFalloffAlphas = listOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f),
        lineFalloffBlurs = listOf(0.dp, 1.dp, 1.dp, 1.7.dp, 2.4.dp),
        glowRoomDp = 10.dp,
        primaryGlowAlpha = 0.62f,
        primaryGlowRadiusDp = GLOW_RADIUS,
        secondaryGlowAlpha = 0f,
        secondaryGlowRadiusDp = 0.dp,
        frontierGlintAlpha = 0f,
        frontierGlintWidthDp = 0.dp,
        wordMaxScale = 1.08f,
        wordHorizontalGlideDp = 0f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 700L,
    )
}

class PieWordKinematics {
    var scaleX: Float = 1f
    var scaleY: Float = 1f
    var shiftX: Float = 0f
    var glowWeight: Float = 0f
    var isActive: Boolean = false
}

data class VisualWordSlice(
    val wordIndex: Int,
    val start: Int,
    val end: Int,
    val left: Float,
    val right: Float,
    val sliceLeft: Float,
    val sliceRight: Float,
    val isRtl: Boolean,
)

fun pieAnimatesUntilMs(line: ViviLyricLine, spec: PieStyleSpec): Long {
    val lastWord = line.words.lastOrNull() ?: return line.endMs
    val tailEnd = maxOf(
        lastWord.endMs + spec.settleTailMs,
        if (spec.motionMode == PieMotionMode.BOUNCY) lastWord.startMs + 600L else Long.MIN_VALUE,
    )
    return maxOf(line.animatesUntilMs, tailEnd)
}

fun ViviLyricLine.pieRevealedChars(positionMs: Long, sweepExponent: Float): Float {
    if (sweepExponent == 1.0f || words.isEmpty()) return revealedChars(positionMs)
    words.forEachIndexed { index, word ->
        val span = wordSpans.getOrNull(index) ?: (0 until 0)
        val start = span.first
        val end = (span.last + 1).coerceIn(start, text.length)
        if (positionMs < word.startMs) return start.toFloat()
        if (positionMs < word.endMs) {
            val spanLen = (end - start).coerceAtLeast(0)
            val wordLen = word.text.length.coerceAtLeast(1)
            val rawSung = if (word.syllables.isEmpty()) {
                val spanMs = (word.endMs - word.startMs).coerceAtLeast(1L).toFloat()
                val frac = ((positionMs - word.startMs) / spanMs).coerceIn(0f, 1f)
                frac.pow(sweepExponent) * word.text.length
            } else {
                var chars = word.text.length.toFloat()
                for (syllable in word.syllables) {
                    if (positionMs < syllable.startMs) {
                        chars = syllable.startChar.toFloat()
                        break
                    }
                    if (positionMs < syllable.endMs) {
                        val sSpan = (syllable.endMs - syllable.startMs).coerceAtLeast(1L).toFloat()
                        val through = ((positionMs - syllable.startMs) / sSpan).coerceIn(0f, 1f).pow(sweepExponent)
                        chars = syllable.startChar + through * (syllable.endChar - syllable.startChar)
                        break
                    }
                }
                chars
            }
            return start + rawSung * spanLen / wordLen
        }
        val next = words.getOrNull(index + 1)
        if (next != null && positionMs < next.startMs) {
            val nextSpan = wordSpans.getOrNull(index + 1)
            val gapStart = nextSpan?.first?.coerceAtLeast(end) ?: end
            val pause = (next.startMs - word.endMs).coerceAtLeast(1L)
            val through = ((positionMs - word.endMs).toFloat() / pause).coerceIn(0f, 1f)
            return end + through * (gapStart - end)
        }
    }
    return text.length.toFloat()
}

private fun samplePieWordKinematics(
    word: LyricWord,
    positionMs: Long,
    isRtl: Boolean,
    spec: PieStyleSpec,
    glidePx: Float,
    out: PieWordKinematics,
) {
    if (positionMs < word.startMs) {
        out.scaleX = 1f
        out.scaleY = 1f
        out.shiftX = 0f
        out.glowWeight = 0f
        out.isActive = false
        return
    }

    val durationMs = (word.endMs - word.startMs).coerceAtLeast(120L).toFloat()
    when (spec.motionMode) {
        PieMotionMode.SWIPE -> {
            val fadeOutMs = 240f
            if (positionMs > word.endMs + fadeOutMs.toLong()) {
                out.scaleX = 1f
                out.scaleY = 1f
                out.shiftX = 0f
                out.glowWeight = 0f
                out.isActive = false
                return
            }
            val progress = ((positionMs - word.startMs) / durationMs).coerceIn(0f, 1f)
            val attack = smooth((progress / 0.42f).coerceIn(0f, 1f))
            val release = if (positionMs <= word.endMs) {
                1f
            } else {
                1f - smooth(((positionMs - word.endMs) / fadeOutMs).coerceIn(0f, 1f))
            }
            val env = attack * release
            val dirSign = if (isRtl) -1f else 1f
            val sustained = ((durationMs - 360f) / 700f).coerceIn(0f, 1f)
            val scale = 1f + (spec.wordMaxScale - 1f) * sustained * env
            out.scaleX = scale
            out.scaleY = scale
            out.shiftX = dirSign * glidePx * env
            out.glowWeight = 0.25f * env
            out.isActive = env > 0.005f
        }

        PieMotionMode.SIGNATURE -> {
            val releaseMs = 360f
            if (positionMs > word.endMs + releaseMs.toLong()) {
                out.scaleX = 1f
                out.scaleY = 1f
                out.shiftX = 0f
                out.glowWeight = 0f
                out.isActive = false
                return
            }
            val attackMs = minOf(durationMs * 0.45f, 250f).coerceAtLeast(80f)
            val rise = ((positionMs - word.startMs) / attackMs).coerceIn(0f, 1f)
            val fall = if (positionMs <= word.endMs) {
                1f
            } else {
                (1f - (positionMs - word.endMs) / releaseMs).coerceIn(0f, 1f)
            }
            val env = smooth(minOf(rise, fall))
            val heldBoost = ((durationMs - 260f) / 850f).coerceIn(0f, 1f)
            val scale = 1f + (0.028f + (spec.wordMaxScale - 1.028f) * heldBoost) * env
            out.scaleX = scale
            out.scaleY = scale
            out.shiftX = 0f
            out.glowWeight = env * (0.55f + 0.45f * heldBoost)
            out.isActive = env > 0.005f
        }

        PieMotionMode.BOUNCY -> {
            val elapsedMs = (positionMs - word.startMs).toFloat()
            val springTotalMs = 580f
            val tailWindowEnd = maxOf(word.startMs + springTotalMs.toLong(), word.endMs + 180L)
            if (positionMs > tailWindowEnd) {
                out.scaleX = 1f
                out.scaleY = 1f
                out.shiftX = 0f
                out.glowWeight = 0f
                out.isActive = false
                return
            }
            val attackMs = 55f
            val attack = smooth((elapsedMs / attackMs).coerceIn(0f, 1f))
            val u = ((elapsedMs - attackMs) / (springTotalMs - attackMs)).coerceIn(0f, 1f)
            val decay = exp(-4.6f * u)
            val osc = cos(2.6f * PI.toFloat() * u)
            val fadeTail = 1f - smooth(((elapsedMs - 450f) / 130f).coerceIn(0f, 1f))
            val springVal = attack * decay * osc * fadeTail

            val peakDeltaY = spec.wordMaxScale - 1f
            val peakDeltaX = peakDeltaY * 0.82f
            out.scaleY = 1f + peakDeltaY * springVal
            out.scaleX = 1f + peakDeltaX * springVal
            out.shiftX = 0f

            // Lively onset flash that peaks sharply at beat hit and tapers cleanly
            val glowDecay = attack * exp(-3.6f * u) * fadeTail
            val holdGlow = if (positionMs <= word.endMs && durationMs > 400f) {
                val sustain = smooth(((positionMs - word.startMs) / 180f).coerceIn(0f, 1f))
                val endFade = if (positionMs <= word.endMs) 1f else (1f - (positionMs - word.endMs) / 180f).coerceIn(0f, 1f)
                0.30f * sustain * endFade
            } else {
                0f
            }
            out.glowWeight = maxOf(glowDecay, holdGlow).coerceIn(0f, 1f)
            out.isActive = abs(springVal) > 0.004f || out.glowWeight > 0.005f
        }

        PieMotionMode.EXPRESSIVE -> {
            val releaseMs = 460f
            if (positionMs > word.endMs + releaseMs.toLong()) {
                out.scaleX = 1f
                out.scaleY = 1f
                out.shiftX = 0f
                out.glowWeight = 0f
                out.isActive = false
                return
            }
            val attackMs = minOf(durationMs * 0.48f, 280f).coerceAtLeast(90f)
            val rise = ((positionMs - word.startMs) / attackMs).coerceIn(0f, 1f)
            val fall = if (positionMs <= word.endMs) {
                1f
            } else {
                (1f - (positionMs - word.endMs) / releaseMs).coerceIn(0f, 1f)
            }
            val env = smooth(minOf(rise, fall))
            val heldBoost = ((durationMs - 220f) / 900f).coerceIn(0f, 1f)
            val scale = 1f + (0.075f + (spec.wordMaxScale - 1.075f) * heldBoost) * env
            out.scaleX = scale
            out.scaleY = scale
            out.shiftX = 0f
            out.glowWeight = env * (0.65f + 0.35f * heldBoost)
            out.isActive = env > 0.005f
        }

        PieMotionMode.VIVI_FLUID -> {
            out.scaleX = 1f
            out.scaleY = 1f
            out.shiftX = 0f
            out.glowWeight = 0f
            out.isActive = false
        }
    }
}

private fun ViviLyricLine.isPieAnimating(positionMs: Long, spec: PieStyleSpec): Boolean {
    val first = words.firstOrNull() ?: return false
    if (positionMs < first.startMs) return false
    return positionMs <= pieAnimatesUntilMs(this, spec)
}

/**
 * Baseline-locked word transform pass for Pie styles (PieSwipe, PieSignature, PieBouncy, Piexpressive).
 * Zero vertical rise (`dy = 0`): all words stay cleanly level on their horizontal baseline.
 */
fun ContentDrawScope.pieTransformWords(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    inset: Float,
    spec: PieStyleSpec,
    growth: CharGrowth,
    kinematics: PieWordKinematics,
) {
    if (!line.isPieAnimating(positionMs, spec)) {
        drawContent()
        return
    }
    val em = layout.layoutInput.style.fontSize.toPx()
    val glidePx = spec.wordHorizontalGlideDp.dp.toPx()
    val outerLeft = 0f
    val outerRight = size.width
    val maxOverhangPad = spec.maxOverhangPadDp.toPx()
    val allowCharGrow = spec.motionMode == PieMotionMode.SIGNATURE || spec.motionMode == PieMotionMode.EXPRESSIVE
    val growBoost = if (spec.motionMode == PieMotionMode.EXPRESSIVE) 1.28f else 0.72f

    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEnd = layout.getLineEnd(visualLine, visibleEnd = true)
        if (lineStart >= lineEnd) continue
        val top = layout.getLineTop(visualLine) + inset
        val bottom = layout.getLineBottom(visualLine) + inset
        val baseClipTop = if (visualLine == 0) 0f else top
        val baseClipBottom = if (visualLine == layout.lineCount - 1) size.height else bottom
        val midY = (top + bottom) / 2f

        val visualWords = layout.collectVisualLineWords(
            line = line,
            visualLine = visualLine,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            maxOverhangPad = maxOverhangPad,
        )

        var xCursor = outerLeft
        for (vw in visualWords) {
            val word = line.words.getOrNull(vw.wordIndex) ?: continue
            val held = if (allowCharGrow) {
                line.growingAt(vw.wordIndex)?.takeIf { positionMs in it.startMs..it.restsAtMs }
            } else {
                null
            }
            samplePieWordKinematics(
                word = word,
                positionMs = positionMs,
                isRtl = vw.isRtl,
                spec = spec,
                glidePx = glidePx,
                out = kinematics,
            )
            if (held == null && !kinematics.isActive) continue

            val sliceLeft = maxOf(xCursor, vw.sliceLeft)
            val sliceRight = vw.sliceRight
            if (sliceRight <= sliceLeft) continue

            if (sliceLeft > xCursor) {
                clipRect(left = xCursor, top = baseClipTop, right = sliceLeft, bottom = baseClipBottom) {
                    this@pieTransformWords.drawContent()
                }
            }

            if (held != null) {
                pieGrowEachBaselineLocked(
                    layout = layout,
                    word = held,
                    line = line,
                    positionMs = positionMs,
                    visualLine = visualLine,
                    start = vw.start,
                    end = vw.end,
                    top = top,
                    bottom = bottom,
                    inset = inset,
                    em = em,
                    scaleBoost = growBoost,
                    growth = growth,
                )
            } else {
                val dx = kinematics.shiftX
                val sx = kinematics.scaleX
                val sy = kinematics.scaleY
                val wordW = (vw.right - vw.left).coerceAtLeast(1f)
                val overhangX = (wordW * (sx - 1f) / 2f).coerceAtLeast(0f)
                val overhangY = ((bottom - top) * (sy - 1f) / 2f).coerceAtLeast(0f)
                val cLeft = minOf(sliceLeft, vw.left - overhangX + dx).coerceAtLeast(outerLeft)
                val cRight = maxOf(sliceRight, vw.right + overhangX + dx).coerceAtMost(outerRight)
                val cTop = if (visualLine == 0) 0f else (top - overhangY)
                val cBottom = if (visualLine == layout.lineCount - 1) size.height else (bottom + overhangY)

                if (cRight > cLeft && cBottom > cTop) {
                    clipRect(left = cLeft, top = cTop, right = cRight, bottom = cBottom) {
                        translate(left = dx, top = 0f) {
                            scale(
                                scaleX = sx,
                                scaleY = sy,
                                pivot = Offset((vw.left + vw.right) / 2f, midY),
                            ) {
                                this@pieTransformWords.drawContent()
                            }
                        }
                    }
                }
            }
            xCursor = sliceRight
        }

        if (xCursor < outerRight) {
            clipRect(left = xCursor, top = baseClipTop, right = outerRight, bottom = baseClipBottom) {
                this@pieTransformWords.drawContent()
            }
        }
    }
}

private fun ContentDrawScope.pieGrowEachBaselineLocked(
    layout: TextLayoutResult,
    word: GrowingWord,
    line: ViviLyricLine,
    positionMs: Long,
    visualLine: Int,
    start: Int,
    end: Int,
    top: Float,
    bottom: Float,
    inset: Float,
    em: Float,
    scaleBoost: Float,
    growth: CharGrowth,
) {
    val first = line.wordSpans.getOrNull(word.index)?.first ?: 0
    val middle = (top + bottom) / 2f
    for (char in start until end) {
        word.sampleInto(char - first, positionMs, growth)
        val (from, to) = layout.charHorizontalBounds(char, visualLine, inset) ?: continue
        val effectiveScale = 1f + (growth.scale - 1f) * scaleBoost
        val dx = growth.shift * em * scaleBoost
        val overhang = ((to - from) * (effectiveScale - 1f) / 2f).coerceAtLeast(0f)
        val halfVerticalExtra = ((bottom - top) * (effectiveScale - 1f) / 2f).coerceAtLeast(0f)
        val clipTop = if (visualLine == 0) 0f else (top - halfVerticalExtra)
        val clipBottom = if (visualLine == layout.lineCount - 1) size.height else (bottom + halfVerticalExtra)
        clipRect(
            left = from - overhang + dx,
            top = clipTop,
            right = to + overhang + dx,
            bottom = clipBottom,
        ) {
            translate(left = dx, top = 0f) {
                scale(effectiveScale, effectiveScale, Offset((from + to) / 2f, middle)) {
                    this@pieGrowEachBaselineLocked.drawContent()
                }
            }
        }
    }
}

/**
 * Style-specific glow, onset-pop, frontier-glint, and atmospheric-aura pass for Pie styles.
 * Never splits Indic/Hindi/joined words into per-character slices; baseline stays strictly level.
 */
fun ContentDrawScope.pieGlowWords(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    inset: Float,
    spec: PieStyleSpec,
    revealedChars: Float,
    isSecondaryAura: Boolean,
    growth: CharGrowth,
    kinematics: PieWordKinematics,
    layerPaint: Paint,
) {
    if (!line.isPieAnimating(positionMs, spec)) return
    val outerLeft = 0f
    val outerRight = size.width
    val glidePx = spec.wordHorizontalGlideDp.dp.toPx()
    val maxOverhangPad = spec.maxOverhangPadDp.toPx()
    val em = layout.layoutInput.style.fontSize.toPx()
    val allowCharGrow = !isSecondaryAura &&
        (spec.motionMode == PieMotionMode.SIGNATURE || spec.motionMode == PieMotionMode.EXPRESSIVE)
    val growBoost = if (spec.motionMode == PieMotionMode.EXPRESSIVE) 1.28f else 0.72f

    // 1. Word-driven bloom / onset-pop / atmospheric aura
    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEnd = layout.getLineEnd(visualLine, visibleEnd = true)
        if (lineStart >= lineEnd) continue
        val top = layout.getLineTop(visualLine) + inset
        val bottom = layout.getLineBottom(visualLine) + inset

        val visualWords = layout.collectVisualLineWords(
            line = line,
            visualLine = visualLine,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            maxOverhangPad = maxOverhangPad,
        )

        for (vw in visualWords) {
            val word = line.words.getOrNull(vw.wordIndex) ?: continue
            val held = if (allowCharGrow) {
                line.growingAt(vw.wordIndex)?.takeIf { positionMs in it.startMs..it.restsAtMs }
            } else {
                null
            }
            if (held != null) {
                val first = line.wordSpans.getOrNull(held.index)?.first ?: 0
                val midY = (top + bottom) / 2f
                for (char in vw.start until vw.end) {
                    held.sampleInto(char - first, positionMs, growth)
                    if (growth.bloom <= 0.01f) continue
                    val (from, to) = layout.charHorizontalBounds(char, visualLine, inset) ?: continue
                    val effectiveScale = 1f + (growth.scale - 1f) * growBoost
                    val dx = growth.shift * em * growBoost
                    val overhang = ((to - from) * (effectiveScale - 1f) / 2f).coerceAtLeast(0f)
                    val halfVerticalExtra = ((bottom - top) * (effectiveScale - 1f) / 2f).coerceAtLeast(0f)
                    val clipTop = if (visualLine == 0) 0f else (top - halfVerticalExtra)
                    val clipBottom = if (visualLine == layout.lineCount - 1) size.height else (bottom + halfVerticalExtra)
                    clipRect(
                        left = from - overhang + dx,
                        top = clipTop,
                        right = to + overhang + dx,
                        bottom = clipBottom,
                    ) {
                        translate(left = dx, top = 0f) {
                            scale(effectiveScale, effectiveScale, Offset((from + to) / 2f, midY)) {
                                this@pieGlowWords.drawContent()
                            }
                        }
                        drawRect(
                            color = Color.White.copy(alpha = growth.bloom.coerceIn(0f, 1f)),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                }
                continue
            }

            samplePieWordKinematics(
                word = word,
                positionMs = positionMs,
                isRtl = vw.isRtl,
                spec = spec,
                glidePx = glidePx,
                out = kinematics,
            )
            val bloomAlpha = if (isSecondaryAura) {
                (kinematics.glowWeight * 0.95f).coerceIn(0f, 1f)
            } else {
                kinematics.glowWeight.coerceIn(0f, 1f)
            }
            if (bloomAlpha <= 0.01f) continue

            val dx = kinematics.shiftX
            val sx = kinematics.scaleX
            val sy = kinematics.scaleY
            val wordW = (vw.right - vw.left).coerceAtLeast(1f)
            val overhangX = (wordW * (sx - 1f) / 2f).coerceAtLeast(0f)
            val overhangY = ((bottom - top) * (sy - 1f) / 2f).coerceAtLeast(0f)
            val cLeft = minOf(vw.sliceLeft, vw.left - overhangX + dx).coerceAtLeast(outerLeft)
            val cRight = maxOf(vw.sliceRight, vw.right + overhangX + dx).coerceAtMost(outerRight)
            val cTop = if (visualLine == 0) 0f else (top - overhangY)
            val cBottom = if (visualLine == layout.lineCount - 1) size.height else (bottom + overhangY)
            val midY = (top + bottom) / 2f

            if (cRight > cLeft && cBottom > cTop) {
                clipRect(left = cLeft, top = cTop, right = cRight, bottom = cBottom) {
                    translate(left = dx, top = 0f) {
                        scale(sx, sy, Offset((vw.left + vw.right) / 2f, midY)) {
                            this@pieGlowWords.drawContent()
                        }
                    }
                    drawRect(
                        color = Color.White.copy(alpha = bloomAlpha),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
        }
    }

    // 2. Leading-edge frontier glint (PieSwipe surgical glint & Piexpressive luminous crest)
    val glintAlpha = spec.frontierGlintAlpha
    val textLen = layout.layoutInput.text.length
    if (!isSecondaryAura && glintAlpha > 0.01f && revealedChars > 0f && revealedChars < textLen) {
        val glintWidthPx = spec.frontierGlintWidthDp.toPx()
        val halfGlint = glintWidthPx * 0.5f
        for (visualLine in 0 until layout.lineCount) {
            val lineStart = layout.getLineStart(visualLine)
            val lineEndVisible = layout.getLineEnd(visualLine, visibleEnd = true)
            if (lineStart >= lineEndVisible) continue
            if (revealedChars < lineStart || revealedChars >= lineEndVisible) continue
            if (layout.isLineMixedBidi(visualLine)) continue

            val lineLeft = layout.getLineLeft(visualLine) + inset
            val lineRight = layout.getLineRight(visualLine) + inset
            val charPos = (horizontalAt(layout, revealedChars, visualLine, line.sweepSpans) + inset)
                .coerceIn(lineLeft, lineRight)
            val clipTop = if (visualLine == 0) 0f else (layout.getLineTop(visualLine) + inset)
            val clipBottom = if (visualLine == layout.lineCount - 1) size.height else (layout.getLineBottom(visualLine) + inset)
            val gLeft = (charPos - halfGlint).coerceAtLeast(outerLeft)
            val gRight = (charPos + halfGlint).coerceAtMost(outerRight)
            if (gRight <= gLeft + 1f) continue

            val bounds = Rect(gLeft, clipTop, gRight, clipBottom)
            val canvas = drawContext.canvas
            canvas.saveLayer(bounds, layerPaint)
            try {
                clipRect(left = gLeft, top = clipTop, right = gRight, bottom = clipBottom) {
                    this@pieGlowWords.drawContent()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            0.5f to Color.White.copy(
                                alpha = (glintAlpha / spec.primaryGlowAlpha.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                            ),
                            1f to Color.Transparent,
                            startX = gLeft,
                            endX = gRight,
                        ),
                        topLeft = Offset(gLeft, clipTop),
                        size = Size(gRight - gLeft, clipBottom - clipTop),
                        blendMode = BlendMode.DstIn,
                    )
                }
            } finally {
                canvas.restore()
            }
        }
    }
}

/**
 * Progressive feathered word sweep shared across ViviMusic and all Pie styles.
 * Supports style-specific feather widths, generous Devanagari matra overhang padding,
 * and cluster-aware interpolation so Hindi shirorekhas sweep smoothly without dot seams.
 */
fun ContentDrawScope.pieSweepTo(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    revealedChars: Float,
    spans: List<IntRange>,
    feather: Boolean,
    wipeFeatherPx: Float = WIPE_FEATHER.toPx(),
    maxOverhangPadPx: Float = 8.dp.toPx(),
) {
    if (revealedChars <= 0f) return
    val textLen = layout.layoutInput.text.length
    if (revealedChars >= textLen) {
        drawContent()
        return
    }
    val overhangPad = 14.dp.toPx()
    val outerLeft = -overhangPad
    val outerRight = size.width + overhangPad
    val entryRampPx = 6.dp.toPx()

    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEndVisible = layout.getLineEnd(visualLine, visibleEnd = true)
        if (lineStart >= lineEndVisible) continue

        val clipTop = if (visualLine == 0) -overhangPad else layout.getLineTop(visualLine)
        val clipBottom = if (visualLine == layout.lineCount - 1) size.height + overhangPad else layout.getLineBottom(visualLine)

        if (layout.isLineMixedBidi(visualLine)) {
            if (revealedChars <= lineStart) return
            if (revealedChars >= lineEndVisible) {
                clipRect(left = outerLeft, top = clipTop, right = outerRight, bottom = clipBottom) {
                    this@pieSweepTo.drawContent()
                }
                continue
            }
            pieSweepMixedBidiLine(
                layout = layout,
                line = line,
                positionMs = positionMs,
                visualLine = visualLine,
                clipTop = clipTop,
                clipBottom = clipBottom,
                outerLeft = outerLeft,
                outerRight = outerRight,
                maxOverhangPad = maxOverhangPadPx,
                wipeFeatherPx = wipeFeatherPx,
                feather = feather,
            )
            continue
        }

        if (revealedChars <= lineStart) return

        val rtl = layout.isLineRtl(visualLine)
        val lineLeft = layout.getLineLeft(visualLine)
        val lineRight = layout.getLineRight(visualLine)

        val cut = revealedChars < lineEndVisible
        if (!cut) {
            clipRect(left = outerLeft, top = clipTop, right = outerRight, bottom = clipBottom) {
                this@pieSweepTo.drawContent()
            }
            continue
        }

        val charPos = horizontalAt(layout, revealedChars, visualLine, spans)
        val safeCharPos = charPos.coerceIn(lineLeft, lineRight)
        val distFromStart = if (rtl) lineRight - safeCharPos else safeCharPos - lineLeft

        val featherPx = if (feather) {
            minOf(wipeFeatherPx, distFromStart)
        } else {
            0f
        }
        val lead = if (rtl) {
            (safeCharPos - featherPx).coerceAtLeast(lineLeft)
        } else {
            (safeCharPos + featherPx).coerceAtMost(lineRight)
        }

        val (clipLeft, clipRight) = if (rtl) {
            val leftEdge = if (lead <= lineLeft + 0.5f) outerLeft else lead
            leftEdge to outerRight
        } else {
            val rightEdge = if (lead >= lineRight - 0.5f) outerRight else lead
            outerLeft to rightEdge
        }

        if (clipLeft >= clipRight) continue

        clipRect(
            left = clipLeft,
            top = clipTop,
            right = clipRight,
            bottom = clipBottom,
        ) {
            this@pieSweepTo.drawContent()
        }

        if (!feather) continue

        val entryAlpha = (distFromStart / entryRampPx).coerceIn(0f, 1f)
        clipRect(
            left = outerLeft,
            top = clipTop,
            right = outerRight,
            bottom = clipBottom,
        ) {
            if (featherPx >= 0.5f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.White.copy(alpha = entryAlpha),
                        1f to Color.Transparent,
                        startX = safeCharPos,
                        endX = if (rtl) safeCharPos - featherPx else safeCharPos + featherPx,
                    ),
                    topLeft = Offset(outerLeft, clipTop),
                    size = Size(outerRight - outerLeft, clipBottom - clipTop),
                    blendMode = BlendMode.DstIn,
                )
            } else {
                drawRect(
                    color = Color.White.copy(alpha = entryAlpha),
                    topLeft = Offset(outerLeft, clipTop),
                    size = Size(outerRight - outerLeft, clipBottom - clipTop),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }
}

private fun ContentDrawScope.pieSweepMixedBidiLine(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    visualLine: Int,
    clipTop: Float,
    clipBottom: Float,
    outerLeft: Float,
    outerRight: Float,
    maxOverhangPad: Float,
    wipeFeatherPx: Float,
    feather: Boolean,
) {
    val visualWords = layout.collectVisualLineWords(
        line = line,
        visualLine = visualLine,
        inset = 0f,
        outerLeft = outerLeft,
        outerRight = outerRight,
        maxOverhangPad = maxOverhangPad,
    )
    if (visualWords.isEmpty()) return

    val entryRampPx = 6.dp.toPx()

    for (vw in visualWords) {
        val word = line.words.getOrNull(vw.wordIndex) ?: continue
        val span = line.wordSpans.getOrNull(vw.wordIndex) ?: continue
        if (positionMs <= word.startMs) continue

        if (positionMs >= word.endMs) {
            clipRect(left = vw.sliceLeft, top = clipTop, right = vw.sliceRight, bottom = clipBottom) {
                this@pieSweepMixedBidiLine.drawContent()
            }
            continue
        }

        val totalChars = (span.last + 1 - span.first).coerceAtLeast(1).toFloat()
        val sungChars = (word.charsSungAt(positionMs) * totalChars / word.text.length.coerceAtLeast(1))
            .coerceIn(0f, totalChars)
        val segStartFrac = (vw.start - span.first) / totalChars
        val segEndFrac = (vw.end - span.first) / totalChars
        val localProgress = ((sungChars / totalChars - segStartFrac) / (segEndFrac - segStartFrac).coerceAtLeast(0.001f))
            .coerceIn(0f, 1f)
        if (localProgress <= 0f) continue

        if (localProgress >= 1f) {
            clipRect(left = vw.sliceLeft, top = clipTop, right = vw.sliceRight, bottom = clipBottom) {
                this@pieSweepMixedBidiLine.drawContent()
            }
            continue
        }

        val wordWidth = (vw.right - vw.left).coerceAtLeast(1f)
        val sweepPos = if (vw.isRtl) {
            vw.right - wordWidth * localProgress
        } else {
            vw.left + wordWidth * localProgress
        }
        val distFromStart = if (vw.isRtl) vw.right - sweepPos else sweepPos - vw.left
        val featherPx = if (feather) minOf(wipeFeatherPx, wordWidth * 0.35f, distFromStart) else 0f
        val lead = if (vw.isRtl) {
            (sweepPos - featherPx).coerceAtLeast(vw.sliceLeft)
        } else {
            (sweepPos + featherPx).coerceAtMost(vw.sliceRight)
        }
        val drawLeft = if (vw.isRtl) lead else vw.sliceLeft
        val drawRight = if (vw.isRtl) vw.sliceRight else lead
        if (drawRight <= drawLeft) continue

        clipRect(left = drawLeft, top = clipTop, right = drawRight, bottom = clipBottom) {
            this@pieSweepMixedBidiLine.drawContent()
        }

        if (feather) {
            val entryAlpha = (distFromStart / entryRampPx).coerceIn(0f, 1f)
            clipRect(left = vw.sliceLeft, top = clipTop, right = vw.sliceRight, bottom = clipBottom) {
                if (featherPx >= 0.5f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to Color.White.copy(alpha = entryAlpha),
                            1f to Color.Transparent,
                            startX = sweepPos,
                            endX = if (vw.isRtl) sweepPos - featherPx else sweepPos + featherPx,
                        ),
                        topLeft = Offset(vw.sliceLeft, clipTop),
                        size = Size(vw.sliceRight - vw.sliceLeft, clipBottom - clipTop),
                        blendMode = BlendMode.DstIn,
                    )
                } else {
                    drawRect(
                        color = Color.White.copy(alpha = entryAlpha),
                        topLeft = Offset(vw.sliceLeft, clipTop),
                        size = Size(vw.sliceRight - vw.sliceLeft, clipBottom - clipTop),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
        }
    }
}

// ── Shared TextLayoutResult Geometry Helpers ────────────────────────────────────

internal fun TextLayoutResult.isLineRtl(visualLine: Int): Boolean {
    val textLen = layoutInput.text.length
    if (textLen == 0) return false
    val lineStart = getLineStart(visualLine).coerceIn(0, textLen - 1)
    return getParagraphDirection(lineStart) == ResolvedTextDirection.Rtl
}

internal fun TextLayoutResult.isLineMixedBidi(visualLine: Int): Boolean {
    val text = layoutInput.text
    if (text.isEmpty()) return false
    val lineStart = getLineStart(visualLine)
    val lineEnd = getLineEnd(visualLine, visibleEnd = true).coerceAtMost(text.length)
    if (lineStart >= lineEnd) return false
    val paragraphDir = getParagraphDirection(lineStart.coerceIn(0, text.length - 1))
    for (i in lineStart until lineEnd) {
        if (text[i].isWhitespace()) continue
        if (getBidiRunDirection(i) != paragraphDir) return true
    }
    return false
}

internal fun TextLayoutResult.charHorizontalBounds(
    charOffset: Int,
    visualLine: Int,
    inset: Float,
): Pair<Float, Float>? {
    val textLen = layoutInput.text.length
    if (charOffset !in 0 until textLen) return null
    val lineLeft = getLineLeft(visualLine)
    val lineRight = getLineRight(visualLine)
    val box = getBoundingBox(charOffset)
    val bLeft = minOf(box.left, box.right).coerceIn(lineLeft, lineRight)
    val bRight = maxOf(box.left, box.right).coerceIn(lineLeft, lineRight)
    if (bRight > bLeft + 0.25f) {
        return (bLeft + inset) to (bRight + inset)
    }
    val rawFrom = xOn(charOffset, visualLine, inset)
    val rawTo = xOn(charOffset + 1, visualLine, inset)
    val left = minOf(rawFrom, rawTo)
    val right = maxOf(rawFrom, rawTo)
    return if (right > left + 0.25f) left to right else null
}

internal fun TextLayoutResult.spanVisualBounds(
    segStart: Int,
    segEnd: Int,
    visualLine: Int,
    inset: Float,
): Triple<Float, Float, Boolean>? {
    val textLen = layoutInput.text.length
    if (textLen == 0 || segStart >= segEnd) return null
    val lineLeft = getLineLeft(visualLine)
    val lineRight = getLineRight(visualLine)
    val lineRtl = isLineRtl(visualLine)
    val clampedEnd = segEnd.coerceAtMost(textLen)

    var minLeft = Float.POSITIVE_INFINITY
    var maxRight = Float.NEGATIVE_INFINITY
    var rtlVotes = 0
    var ltrVotes = 0

    for (c in segStart until clampedEnd) {
        if (getLineForOffset(c) != visualLine) continue
        val ch = layoutInput.text[c]
        if (!ch.isWhitespace()) {
            if (getBidiRunDirection(c) == ResolvedTextDirection.Rtl) rtlVotes++ else ltrVotes++
        }
        val box = getBoundingBox(c)
        val bLeft = minOf(box.left, box.right).coerceIn(lineLeft, lineRight)
        val bRight = maxOf(box.left, box.right).coerceIn(lineLeft, lineRight)
        if (bRight > bLeft) {
            if (bLeft < minLeft) minLeft = bLeft
            if (bRight > maxRight) maxRight = bRight
        }
    }

    val runIsRtl = when {
        rtlVotes > ltrVotes -> true
        ltrVotes > rtlVotes -> false
        else -> lineRtl
    }

    if (minLeft < maxRight) {
        return Triple(minLeft + inset, maxRight + inset, runIsRtl)
    }

    val from = xOn(segStart, visualLine, inset)
    val to = xOn(segEnd, visualLine, inset)
    val fallbackLeft = minOf(from, to)
    val fallbackRight = maxOf(from, to)
    if (fallbackRight > fallbackLeft) {
        return Triple(fallbackLeft, fallbackRight, runIsRtl)
    }

    val clusterBox = getBoundingBox(segStart.coerceIn(0, textLen - 1))
    val cLeft = minOf(clusterBox.left, clusterBox.right).coerceIn(lineLeft, lineRight)
    val cRight = maxOf(clusterBox.left, clusterBox.right).coerceIn(lineLeft, lineRight)
    return if (cRight > cLeft) Triple(cLeft + inset, cRight + inset, runIsRtl) else null
}

internal fun TextLayoutResult.collectVisualLineWords(
    line: ViviLyricLine,
    visualLine: Int,
    inset: Float,
    outerLeft: Float,
    outerRight: Float,
    maxOverhangPad: Float,
): List<VisualWordSlice> {
    val lineStart = getLineStart(visualLine)
    val lineEnd = getLineEnd(visualLine, visibleEnd = true)
    if (lineStart >= lineEnd) return emptyList()
    val rtl = isLineRtl(visualLine)

    val raw = ArrayList<VisualWordSlice>(line.words.size)
    for (index in line.words.indices) {
        val span = line.wordSpans.getOrNull(index) ?: continue
        val start = maxOf(span.first, lineStart)
        val end = minOf(span.last + 1, lineEnd)
        if (start >= end) continue
        val bounds = spanVisualBounds(start, end, visualLine, inset) ?: continue
        raw.add(
            VisualWordSlice(
                wordIndex = index,
                start = start,
                end = end,
                left = bounds.first,
                right = bounds.second,
                sliceLeft = bounds.first,
                sliceRight = bounds.second,
                isRtl = bounds.third,
            )
        )
    }
    if (raw.isEmpty()) return emptyList()

    raw.sortBy { it.left }

    // Expand each word halfway into adjacent inter-word whitespace gaps (capped at maxOverhangPad)
    // so Devanagari matras and Arabic/Urdu cursive tails stay attached to their word during sweep/scale.
    val result = ArrayList<VisualWordSlice>(raw.size)
    for (i in raw.indices) {
        val cur = raw[i]
        val prev = raw.getOrNull(i - 1)
        val next = raw.getOrNull(i + 1)

        val atVisualLeftEdge = if (rtl) cur.end >= lineEnd else cur.start <= lineStart
        val atVisualRightEdge = if (rtl) cur.start <= lineStart else cur.end >= lineEnd

        val leftPad = if (prev != null) {
            val gap = (cur.left - prev.right).coerceAtLeast(0f)
            minOf(gap * 0.5f, maxOverhangPad)
        } else {
            0f
        }
        val rightPad = if (next != null) {
            val gap = (next.left - cur.right).coerceAtLeast(0f)
            minOf(gap * 0.5f, maxOverhangPad)
        } else {
            0f
        }

        val expandedLeft = if (prev == null && atVisualLeftEdge) outerLeft else (cur.left - leftPad).coerceAtLeast(outerLeft)
        val expandedRight = if (next == null && atVisualRightEdge) outerRight else (cur.right + rightPad).coerceAtMost(outerRight)
        result.add(
            cur.copy(
                sliceLeft = expandedLeft,
                sliceRight = expandedRight,
            )
        )
    }
    return result
}

internal fun TextLayoutResult.xOn(offset: Int, visualLine: Int, inset: Float): Float {
    val lineStart = getLineStart(visualLine)
    val lineEndVisible = getLineEnd(visualLine, visibleEnd = true)
    val lineLeft = getLineLeft(visualLine) + inset
    val lineRight = getLineRight(visualLine) + inset
    val rtl = isLineRtl(visualLine)

    return when {
        offset <= lineStart -> if (rtl) lineRight else lineLeft
        offset >= lineEndVisible -> if (rtl) lineLeft else lineRight
        else -> (getHorizontalPosition(offset, usePrimaryDirection = true) + inset)
            .coerceIn(lineLeft, lineRight)
    }
}

internal fun TextLayoutResult.clusterAwareX(offset: Int, visualLine: Int, inset: Float): Float {
    val lineStart = getLineStart(visualLine)
    val lineEndVisible = getLineEnd(visualLine, visibleEnd = true)
    if (offset <= lineStart || offset >= lineEndVisible) {
        return xOn(offset, visualLine, inset)
    }
    val xAt = xOn(offset, visualLine, inset)
    val xPrev = xOn(offset - 1, visualLine, inset)
    if (abs(xAt - xPrev) > 0.25f) {
        return xAt
    }

    var clusterStart = offset - 1
    while (clusterStart > lineStart && abs(xOn(clusterStart - 1, visualLine, inset) - xAt) <= 0.25f) {
        clusterStart--
    }
    var clusterEnd = offset + 1
    while (clusterEnd < lineEndVisible && abs(xOn(clusterEnd, visualLine, inset) - xAt) <= 0.25f) {
        clusterEnd++
    }
    val xEnd = xOn(clusterEnd, visualLine, inset)
    val frac = (offset - clusterStart).toFloat() / (clusterEnd - clusterStart).coerceAtLeast(1)
    return xAt + (xEnd - xAt) * frac
}

internal fun horizontalAt(
    layout: TextLayoutResult,
    chars: Float,
    visualLine: Int,
    spans: List<IntRange>,
): Float {
    val lineStart = layout.getLineStart(visualLine)
    val lineEndVisible = layout.getLineEnd(visualLine, visibleEnd = true)
    val lineEndAll = layout.getLineEnd(visualLine, visibleEnd = false)
    val word = spans.firstOrNull { chars >= it.first && chars < it.last + 1 }
    if (word != null) {
        val segStart = maxOf(word.first, lineStart)
        val segEnd = minOf(word.last + 1, lineEndVisible)
        if (segStart < segEnd) {
            val from = layout.clusterAwareX(segStart, visualLine, 0f)
            val to = layout.clusterAwareX(segEnd, visualLine, 0f)
            val spanWidth = (segEnd - segStart).coerceAtLeast(1)
            val clampedChars = chars.coerceIn(segStart.toFloat(), segEnd.toFloat())
            return from + (to - from) * (clampedChars - segStart) / spanWidth
        }
    }
    val index = chars.toInt().coerceIn(lineStart, lineEndAll)
    val here = layout.clusterAwareX(index, visualLine, 0f)
    val rawNext = index + 1
    val textLen = layout.layoutInput.text.length
    val spills: Boolean = layout.getLineForOffset(rawNext.coerceIn(0, textLen)) != visualLine
    val next: Float = if (spills) {
        if (rawNext > lineEndVisible) {
            val rtl = layout.isLineRtl(visualLine)
            val farLeft = layout.getLineLeft(visualLine)
            val farRight = layout.getLineRight(visualLine)
            if (rtl) farLeft else farRight
        } else {
            layout.clusterAwareX(rawNext.coerceAtMost(lineEndVisible), visualLine, 0f)
        }
    } else {
        layout.clusterAwareX(rawNext, visualLine, 0f)
    }
    return here + (next - here) * (chars - index)
}
