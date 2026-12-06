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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.vivi.constants.LyricsAnimationStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow

enum class PieMotionMode {
    VIVI_FLUID,
    SWIPE,
    SIGNATURE,
    BOUNCY,
    EXPRESSIVE,
}

private enum class HorizontalAnchor {
    LEFT,
    CENTER,
    RIGHT,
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
    val frontierGlintBlurDp: Dp,
    val wordMaxScale: Float,
    val maxOverhangPadDp: Dp,
    val settleTailMs: Long,
) {
    val isPie: Boolean get() = motionMode != PieMotionMode.VIVI_FLUID
}

fun pieStyleSpecFor(style: LyricsAnimationStyle): PieStyleSpec = when (style) {
    LyricsAnimationStyle.PIE_SWIPE -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.SWIPE,
        wipeFeatherDp = 12.dp,
        sweepExponent = 1.0f,
        unsungAlpha = 0.46f,
        activeLineScale = 1.0f,
        inactiveLineScale = 0.985f,
        pressedScale = 0.965f,
        settleMs = 320,
        staggerSteps = 2,
        lineFalloffAlphas = listOf(1f, 0.78f, 0.64f, 0.52f, 0.44f, 0.38f),
        lineFalloffBlurs = listOf(0.dp, 0.8.dp, 1.2.dp, 1.8.dp, 1.8.dp),
        glowRoomDp = 10.dp,
        primaryGlowAlpha = 0.38f,
        primaryGlowRadiusDp = 3.5.dp,
        secondaryGlowAlpha = 0f,
        secondaryGlowRadiusDp = 0.dp,
        frontierGlintAlpha = 0.92f,
        frontierGlintWidthDp = 18.dp,
        frontierGlintBlurDp = 4.dp,
        wordMaxScale = 1.012f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 180L,
    )

    LyricsAnimationStyle.PIE_SIGNATURE -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.SIGNATURE,
        wipeFeatherDp = 32.dp,
        sweepExponent = 1.0f,
        unsungAlpha = 0.42f,
        activeLineScale = 1.0f,
        inactiveLineScale = 0.98f,
        pressedScale = 0.96f,
        settleMs = 400,
        staggerSteps = 3,
        lineFalloffAlphas = listOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f),
        lineFalloffBlurs = listOf(0.dp, 1.dp, 1.3.dp, 2.0.dp, 2.6.dp),
        glowRoomDp = 12.dp,
        primaryGlowAlpha = 0.58f,
        primaryGlowRadiusDp = 6.dp,
        secondaryGlowAlpha = 0f,
        secondaryGlowRadiusDp = 0.dp,
        frontierGlintAlpha = 0f,
        frontierGlintWidthDp = 0.dp,
        frontierGlintBlurDp = 0.dp,
        wordMaxScale = 1.036f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 260L,
    )

    LyricsAnimationStyle.PIE_BOUNCY -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.BOUNCY,
        wipeFeatherDp = 18.dp,
        sweepExponent = 0.68f,
        unsungAlpha = 0.42f,
        activeLineScale = 1.0f,
        inactiveLineScale = 0.96f,
        pressedScale = 0.945f,
        settleMs = 340,
        staggerSteps = 3,
        lineFalloffAlphas = listOf(1f, 0.72f, 0.56f, 0.44f, 0.36f, 0.30f),
        lineFalloffBlurs = listOf(0.dp, 1.dp, 1.2.dp, 1.9.dp, 2.5.dp),
        glowRoomDp = 12.dp,
        primaryGlowAlpha = 0.62f,
        primaryGlowRadiusDp = 5.dp,
        secondaryGlowAlpha = 0f,
        secondaryGlowRadiusDp = 0.dp,
        frontierGlintAlpha = 0f,
        frontierGlintWidthDp = 0.dp,
        frontierGlintBlurDp = 0.dp,
        wordMaxScale = 1.055f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 380L,
    )

    LyricsAnimationStyle.PIEXPRESSIVE -> PieStyleSpec(
        style = style,
        motionMode = PieMotionMode.EXPRESSIVE,
        wipeFeatherDp = 38.dp,
        sweepExponent = 0.90f,
        unsungAlpha = 0.36f,
        activeLineScale = 1.015f,
        inactiveLineScale = 0.94f,
        pressedScale = 0.925f,
        settleMs = 440,
        staggerSteps = 4,
        lineFalloffAlphas = listOf(1f, 0.68f, 0.50f, 0.36f, 0.28f, 0.22f),
        lineFalloffBlurs = listOf(0.dp, 1.5.dp, 2.4.dp, 3.4.dp, 4.2.dp),
        glowRoomDp = 14.dp,
        primaryGlowAlpha = 0.64f,
        primaryGlowRadiusDp = 5.dp,
        secondaryGlowAlpha = 0.34f,
        secondaryGlowRadiusDp = 11.dp,
        frontierGlintAlpha = 0f,
        frontierGlintWidthDp = 0.dp,
        frontierGlintBlurDp = 0.dp,
        wordMaxScale = 1.058f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 300L,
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
        frontierGlintBlurDp = 0.dp,
        wordMaxScale = 1.08f,
        maxOverhangPadDp = 8.dp,
        settleTailMs = 700L,
    )
}

class PieWordKinematics {
    var scaleX: Float = 1f
    var scaleY: Float = 1f
    var glowWeight: Float = 0f
    var isActive: Boolean = false
}

/**
 * Reusable per-line primitive buffers so 60–120Hz draw-phase neighbor push-apart
 * and baseline-locked scaling allocate zero arrays per frame.
 */
class PieLineTransformState(initialCapacity: Int = 16) {
    val wordSample = PieWordKinematics()
    var scaleX = FloatArray(initialCapacity)
        private set
    var scaleY = FloatArray(initialCapacity)
        private set
    var glowWeight = FloatArray(initialCapacity)
        private set
    var deltaW = FloatArray(initialCapacity)
        private set
    var pushX = FloatArray(initialCapacity)
        private set

    fun ensureCapacity(count: Int) {
        if (count <= scaleX.size) return
        val newSize = maxOf(count, scaleX.size * 2)
        scaleX = FloatArray(newSize)
        scaleY = FloatArray(newSize)
        glowWeight = FloatArray(newSize)
        deltaW = FloatArray(newSize)
        pushX = FloatArray(newSize)
    }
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
        if (spec.motionMode == PieMotionMode.BOUNCY) lastWord.startMs + 480L else Long.MIN_VALUE,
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
    spec: PieStyleSpec,
    out: PieWordKinematics,
) {
    if (positionMs < word.startMs) {
        out.scaleX = 1f
        out.scaleY = 1f
        out.glowWeight = 0f
        out.isActive = false
        return
    }

    val durationMs = (word.endMs - word.startMs).coerceAtLeast(120L).toFloat()
    val wordLen = word.text.length.coerceAtLeast(1)
    val rawProgress = (word.charsSungAt(positionMs) / wordLen).coerceIn(0f, 1f)
    val sweepProgress = if (spec.sweepExponent == 1.0f) rawProgress else rawProgress.pow(spec.sweepExponent)

    when (spec.motionMode) {
        PieMotionMode.SWIPE -> {
            val releaseMs = 180f
            if (positionMs > word.endMs + releaseMs.toLong()) {
                out.scaleX = 1f
                out.scaleY = 1f
                out.glowWeight = 0f
                out.isActive = false
                return
            }
            val release = if (positionMs <= word.endMs) {
                1f
            } else {
                1f - smooth(((positionMs - word.endMs) / releaseMs).coerceIn(0f, 1f))
            }
            val env = smooth(sweepProgress) * release
            val scale = 1f + (spec.wordMaxScale - 1f) * env
            out.scaleX = scale
            out.scaleY = scale
            out.glowWeight = (env * 0.90f).coerceIn(0f, 1f)
            out.isActive = env > 0.004f
        }

        PieMotionMode.SIGNATURE -> {
            val releaseMs = 260f
            if (positionMs > word.endMs + releaseMs.toLong()) {
                out.scaleX = 1f
                out.scaleY = 1f
                out.glowWeight = 0f
                out.isActive = false
                return
            }
            val release = if (positionMs <= word.endMs) {
                1f
            } else {
                1f - smooth(((positionMs - word.endMs) / releaseMs).coerceIn(0f, 1f))
            }
            val env = smooth(sweepProgress) * release
            val heldBoost = ((durationMs - 320f) / 900f).coerceIn(0f, 1f)
            val targetDelta = 0.028f + (spec.wordMaxScale - 1.028f) * heldBoost
            val scale = 1f + targetDelta * env
            out.scaleX = scale
            out.scaleY = scale
            out.glowWeight = env.coerceIn(0f, 1f)
            out.isActive = env > 0.004f
        }

        PieMotionMode.BOUNCY -> {
            val elapsedMs = (positionMs - word.startMs).toFloat()
            val springWindowMs = 440f
            val releaseMs = 200f
            val tailWindowEnd = maxOf(word.startMs + springWindowMs.toLong(), word.endMs + releaseMs.toLong())
            if (positionMs > tailWindowEnd) {
                out.scaleX = 1f
                out.scaleY = 1f
                out.glowWeight = 0f
                out.isActive = false
                return
            }
            val rampMs = minOf(durationMs * 0.38f, 140f).coerceAtLeast(65f)
            val attack = smooth((elapsedMs / rampMs).coerceIn(0f, 1f))
            val u = ((elapsedMs - rampMs) / (springWindowMs - rampMs)).coerceIn(0f, 1f)
            val fadeTail = 1f - smooth(((u - 0.70f) / 0.30f).coerceIn(0f, 1f))
            val springVal = (attack * exp(-5.0f * u) * cos(2.2f * PI.toFloat() * u) * fadeTail)
                .coerceAtLeast(-0.08f)

            val release = if (positionMs <= word.endMs) {
                1f
            } else {
                1f - smooth(((positionMs - word.endMs) / releaseMs).coerceIn(0f, 1f))
            }
            val sustain = if (durationMs > 340f) 0.28f * smooth(sweepProgress) * release else 0f
            val combined = if (springVal >= 0f) {
                maxOf(springVal, sustain)
            } else {
                springVal * (1f - sustain) + sustain
            }

            val peakDeltaY = spec.wordMaxScale - 1f
            val peakDeltaX = 0.045f
            out.scaleY = 1f + peakDeltaY * combined
            out.scaleX = 1f + peakDeltaX * combined

            val glowPulse = (attack * exp(-3.4f * u) * fadeTail).coerceIn(0f, 1f)
            val holdGlow = (0.55f * smooth(sweepProgress) * release).coerceIn(0f, 1f)
            out.glowWeight = maxOf(glowPulse, holdGlow).coerceIn(0f, 1f)
            out.isActive = abs(combined) > 0.004f || out.glowWeight > 0.004f
        }

        PieMotionMode.EXPRESSIVE -> {
            val releaseMs = 300f
            if (positionMs > word.endMs + releaseMs.toLong()) {
                out.scaleX = 1f
                out.scaleY = 1f
                out.glowWeight = 0f
                out.isActive = false
                return
            }
            val release = if (positionMs <= word.endMs) {
                1f
            } else {
                1f - smooth(((positionMs - word.endMs) / releaseMs).coerceIn(0f, 1f))
            }
            val env = smooth(sweepProgress) * release
            val heldBoost = ((durationMs - 260f) / 850f).coerceIn(0f, 1f)
            val targetDelta = 0.042f + (spec.wordMaxScale - 1.042f) * heldBoost
            val scale = 1f + targetDelta * env
            out.scaleX = scale
            out.scaleY = scale
            out.glowWeight = env.coerceIn(0f, 1f)
            out.isActive = env > 0.004f
        }

        PieMotionMode.VIVI_FLUID -> {
            out.scaleX = 1f
            out.scaleY = 1f
            out.glowWeight = 0f
            out.isActive = false
        }
    }
}

private fun resolveHorizontalAnchor(
    textAlign: TextAlign,
    lineIsRtl: Boolean,
): HorizontalAnchor = when (textAlign) {
    TextAlign.Center -> HorizontalAnchor.CENTER
    TextAlign.Right, TextAlign.End -> HorizontalAnchor.RIGHT
    TextAlign.Left, TextAlign.Start -> HorizontalAnchor.LEFT
    else -> if (lineIsRtl) HorizontalAnchor.RIGHT else HorizontalAnchor.LEFT
}

private fun computeVisualLineTransforms(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    visualLine: Int,
    visualWords: List<VisualWordSlice>,
    positionMs: Long,
    inset: Float,
    outerLeft: Float,
    outerRight: Float,
    spec: PieStyleSpec,
    textAlign: TextAlign,
    state: PieLineTransformState,
): Boolean {
    val count = visualWords.size
    if (count == 0) return false
    state.ensureCapacity(count)

    val sample = state.wordSample
    var totalDelta = 0f
    var anyActive = false

    for (i in 0 until count) {
        val vw = visualWords[i]
        val word = line.words.getOrNull(vw.wordIndex)
        if (word != null) {
            samplePieWordKinematics(word, positionMs, spec, sample)
            state.scaleX[i] = sample.scaleX
            state.scaleY[i] = sample.scaleY
            state.glowWeight[i] = sample.glowWeight
            val wordW = (vw.right - vw.left).coerceAtLeast(1f)
            val dw = wordW * (sample.scaleX - 1f).coerceAtLeast(0f)
            state.deltaW[i] = dw
            totalDelta += dw
            if (sample.isActive || sample.scaleX != 1f || sample.scaleY != 1f) {
                anyActive = true
            }
        } else {
            state.scaleX[i] = 1f
            state.scaleY[i] = 1f
            state.glowWeight[i] = 0f
            state.deltaW[i] = 0f
        }
    }

    if (!anyActive && totalDelta <= 0.001f) {
        for (i in 0 until count) {
            state.pushX[i] = 0f
        }
        return false
    }

    val lineLeft = layout.getLineLeft(visualLine) + inset
    val lineRight = layout.getLineRight(visualLine) + inset
    val availLeft = (lineLeft - outerLeft - 1f).coerceAtLeast(0f)
    val availRight = (outerRight - lineRight - 1f).coerceAtLeast(0f)
    val anchor = resolveHorizontalAnchor(textAlign, layout.isLineRtl(visualLine))
    val maxRoom = when (anchor) {
        HorizontalAnchor.LEFT -> availRight
        HorizontalAnchor.RIGHT -> availLeft
        HorizontalAnchor.CENTER -> minOf(availLeft, availRight) * 2f
    }

    if (totalDelta > maxRoom && totalDelta > 0.01f) {
        val fitRatio = (maxRoom / totalDelta).coerceIn(0f, 1f)
        totalDelta = 0f
        for (i in 0 until count) {
            val sx = 1f + (state.scaleX[i] - 1f) * fitRatio
            val sy = 1f + (state.scaleY[i] - 1f) * fitRatio
            state.scaleX[i] = sx
            state.scaleY[i] = sy
            val wordW = (visualWords[i].right - visualWords[i].left).coerceAtLeast(1f)
            val dw = wordW * (sx - 1f).coerceAtLeast(0f)
            state.deltaW[i] = dw
            totalDelta += dw
        }
    }

    var acc = 0f
    for (i in 0 until count) {
        state.pushX[i] = acc
        acc += state.deltaW[i]
    }
    val lineShift = when (anchor) {
        HorizontalAnchor.LEFT -> 0f
        HorizontalAnchor.CENTER -> -acc * 0.5f
        HorizontalAnchor.RIGHT -> -acc
    }
    for (i in 0 until count) {
        state.pushX[i] += lineShift
    }

    return true
}

private fun ViviLyricLine.isPieAnimating(positionMs: Long, spec: PieStyleSpec): Boolean {
    val first = words.firstOrNull() ?: return false
    if (positionMs < first.startMs) return false
    return positionMs <= pieAnimatesUntilMs(this, spec)
}

/**
 * Baseline-locked, neighbor-push-apart word transform pass shared by all four Pie styles.
 * Clips each word strictly in source coordinates inside its transform so letters never collide,
 * bleed into neighbors, or dip below the baseline on either Latin or Hindi/Devanagari lyrics.
 */
fun ContentDrawScope.pieTransformWords(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    inset: Float,
    spec: PieStyleSpec,
    textAlign: TextAlign,
    state: PieLineTransformState,
) {
    if (!line.isPieAnimating(positionMs, spec)) {
        drawContent()
        return
    }
    val outerLeft = 0f
    val outerRight = size.width
    val maxOverhangPad = spec.maxOverhangPadDp.toPx()

    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEnd = layout.getLineEnd(visualLine, visibleEnd = true)
        if (lineStart >= lineEnd) continue
        val top = layout.getLineTop(visualLine) + inset
        val bottom = layout.getLineBottom(visualLine) + inset
        val srcClipTop = if (visualLine == 0) 0f else top
        val srcClipBottom = if (visualLine == layout.lineCount - 1) size.height else bottom
        val baselineY = layout.multiParagraph.getLineBaseline(visualLine) + inset

        val visualWords = layout.collectVisualLineWords(
            line = line,
            visualLine = visualLine,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            maxOverhangPad = maxOverhangPad,
        )
        if (visualWords.isEmpty()) {
            clipRect(left = outerLeft, top = srcClipTop, right = outerRight, bottom = srcClipBottom) {
                this@pieTransformWords.drawContent()
            }
            continue
        }

        val hasTransform = computeVisualLineTransforms(
            layout = layout,
            line = line,
            visualLine = visualLine,
            visualWords = visualWords,
            positionMs = positionMs,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            spec = spec,
            textAlign = textAlign,
            state = state,
        )
        if (!hasTransform) {
            clipRect(left = outerLeft, top = srcClipTop, right = outerRight, bottom = srcClipBottom) {
                this@pieTransformWords.drawContent()
            }
            continue
        }

        val count = visualWords.size
        val firstSliceLeft = visualWords[0].sliceLeft
        if (firstSliceLeft > outerLeft) {
            translate(left = state.pushX[0], top = 0f) {
                clipRect(left = outerLeft, top = srcClipTop, right = firstSliceLeft, bottom = srcClipBottom) {
                    this@pieTransformWords.drawContent()
                }
            }
        }

        var prevSliceRight = firstSliceLeft
        for (i in 0 until count) {
            val vw = visualWords[i]
            val push = state.pushX[i]
            if (i > 0 && vw.sliceLeft > prevSliceRight) {
                translate(left = push, top = 0f) {
                    clipRect(left = prevSliceRight, top = srcClipTop, right = vw.sliceLeft, bottom = srcClipBottom) {
                        this@pieTransformWords.drawContent()
                    }
                }
            }

            val sLeft = if (i == 0) vw.sliceLeft else maxOf(vw.sliceLeft, prevSliceRight)
            val sRight = vw.sliceRight
            if (sRight > sLeft) {
                val sx = state.scaleX[i]
                val sy = state.scaleY[i]
                translate(left = push, top = 0f) {
                    if (abs(sx - 1f) > 0.0005f || abs(sy - 1f) > 0.0005f) {
                        scale(
                            scaleX = sx,
                            scaleY = sy,
                            pivot = Offset(vw.left, baselineY),
                        ) {
                            clipRect(left = sLeft, top = srcClipTop, right = sRight, bottom = srcClipBottom) {
                                this@pieTransformWords.drawContent()
                            }
                        }
                    } else {
                        clipRect(left = sLeft, top = srcClipTop, right = sRight, bottom = srcClipBottom) {
                            this@pieTransformWords.drawContent()
                        }
                    }
                }
            }
            prevSliceRight = maxOf(prevSliceRight, sRight)
        }

        if (prevSliceRight < outerRight) {
            val trailingPush = state.pushX[count - 1] + state.deltaW[count - 1]
            translate(left = trailingPush, top = 0f) {
                clipRect(left = prevSliceRight, top = srcClipTop, right = outerRight, bottom = srcClipBottom) {
                    this@pieTransformWords.drawContent()
                }
            }
        }
    }
}

/**
 * Normalized soft white glow pass pixel-locked to [pieTransformWords].
 * Each glowing word composites via an isolated [saveLayer] alpha so adjacent words never
 * dim each other and Devanagari shirorekhas stay flat without overlap dots.
 */
fun ContentDrawScope.pieGlowWords(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    inset: Float,
    spec: PieStyleSpec,
    textAlign: TextAlign,
    state: PieLineTransformState,
    layerPaint: Paint,
) {
    if (!line.isPieAnimating(positionMs, spec)) return
    val outerLeft = 0f
    val outerRight = size.width
    val maxOverhangPad = spec.maxOverhangPadDp.toPx()

    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEnd = layout.getLineEnd(visualLine, visibleEnd = true)
        if (lineStart >= lineEnd) continue
        val top = layout.getLineTop(visualLine) + inset
        val bottom = layout.getLineBottom(visualLine) + inset
        val srcClipTop = if (visualLine == 0) 0f else top
        val srcClipBottom = if (visualLine == layout.lineCount - 1) size.height else bottom
        val baselineY = layout.multiParagraph.getLineBaseline(visualLine) + inset

        val visualWords = layout.collectVisualLineWords(
            line = line,
            visualLine = visualLine,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            maxOverhangPad = maxOverhangPad,
        )
        if (visualWords.isEmpty()) continue

        val hasTransform = computeVisualLineTransforms(
            layout = layout,
            line = line,
            visualLine = visualLine,
            visualWords = visualWords,
            positionMs = positionMs,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            spec = spec,
            textAlign = textAlign,
            state = state,
        )
        if (!hasTransform) continue

        var prevSliceRight = visualWords[0].sliceLeft
        for (i in visualWords.indices) {
            val vw = visualWords[i]
            val sLeft = if (i == 0) vw.sliceLeft else maxOf(vw.sliceLeft, prevSliceRight)
            val sRight = vw.sliceRight
            prevSliceRight = maxOf(prevSliceRight, sRight)

            val bloomAlpha = state.glowWeight[i].coerceIn(0f, 1f)
            if (bloomAlpha <= 0.01f || sRight <= sLeft) continue

            val push = state.pushX[i]
            val sx = state.scaleX[i]
            val sy = state.scaleY[i]

            val destLeft = (push + vw.left + (sLeft - vw.left) * sx - 2f).coerceIn(0f, size.width)
            val destRight = (push + vw.left + (sRight - vw.left) * sx + 2f).coerceIn(0f, size.width)
            val destTop = (baselineY + (srcClipTop - baselineY) * sy - 2f).coerceIn(0f, size.height)
            val destBottom = (baselineY + (srcClipBottom - baselineY) * sy + 2f).coerceIn(0f, size.height)
            if (destRight <= destLeft || destBottom <= destTop) continue

            layerPaint.alpha = bloomAlpha
            val canvas = drawContext.canvas
            canvas.saveLayer(Rect(destLeft, destTop, destRight, destBottom), layerPaint)
            try {
                translate(left = push, top = 0f) {
                    if (abs(sx - 1f) > 0.0005f || abs(sy - 1f) > 0.0005f) {
                        scale(
                            scaleX = sx,
                            scaleY = sy,
                            pivot = Offset(vw.left, baselineY),
                        ) {
                            clipRect(left = sLeft, top = srcClipTop, right = sRight, bottom = srcClipBottom) {
                                this@pieGlowWords.drawContent()
                            }
                        }
                    } else {
                        clipRect(left = sLeft, top = srcClipTop, right = sRight, bottom = srcClipBottom) {
                            this@pieGlowWords.drawContent()
                        }
                    }
                }
            } finally {
                canvas.restore()
                layerPaint.alpha = 1f
            }
        }
    }
}

/**
 * Dedicated bright moving white light-edge pass for PieSwipe, gliding crisply along
 * the active sweep frontier and pixel-locked to [pieTransformWords].
 */
fun ContentDrawScope.pieFrontierBeam(
    layout: TextLayoutResult,
    line: ViviLyricLine,
    positionMs: Long,
    inset: Float,
    spec: PieStyleSpec,
    revealedChars: Float,
    textAlign: TextAlign,
    state: PieLineTransformState,
    layerPaint: Paint,
) {
    if (spec.frontierGlintAlpha <= 0.01f) return
    val textLen = layout.layoutInput.text.length
    if (revealedChars <= 0f || revealedChars >= textLen) return

    val outerLeft = 0f
    val outerRight = size.width
    val maxOverhangPad = spec.maxOverhangPadDp.toPx()
    val halfBeam = spec.frontierGlintWidthDp.toPx() * 0.5f

    for (visualLine in 0 until layout.lineCount) {
        val lineStart = layout.getLineStart(visualLine)
        val lineEndVisible = layout.getLineEnd(visualLine, visibleEnd = true)
        if (lineStart >= lineEndVisible) continue
        if (revealedChars < lineStart || revealedChars >= lineEndVisible) continue

        val top = layout.getLineTop(visualLine) + inset
        val bottom = layout.getLineBottom(visualLine) + inset
        val srcClipTop = if (visualLine == 0) 0f else top
        val srcClipBottom = if (visualLine == layout.lineCount - 1) size.height else bottom
        val baselineY = layout.multiParagraph.getLineBaseline(visualLine) + inset

        val visualWords = layout.collectVisualLineWords(
            line = line,
            visualLine = visualLine,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            maxOverhangPad = maxOverhangPad,
        )
        if (visualWords.isEmpty()) continue

        val hasTransform = computeVisualLineTransforms(
            layout = layout,
            line = line,
            visualLine = visualLine,
            visualWords = visualWords,
            positionMs = positionMs,
            inset = inset,
            outerLeft = outerLeft,
            outerRight = outerRight,
            spec = spec,
            textAlign = textAlign,
            state = state,
        )

        val rawCharPos = if (layout.isLineMixedBidi(visualLine)) {
            val activeVw = visualWords.firstOrNull { vw ->
                val w = line.words.getOrNull(vw.wordIndex)
                w != null && positionMs in w.startMs until w.endMs
            } ?: continue
            val word = line.words[activeVw.wordIndex]
            val span = line.wordSpans.getOrNull(activeVw.wordIndex) ?: continue
            val totalChars = (span.last + 1 - span.first).coerceAtLeast(1).toFloat()
            val rawFrac = (word.charsSungAt(positionMs) / word.text.length.coerceAtLeast(1)).coerceIn(0f, 1f)
            val shapedFrac = if (spec.sweepExponent == 1.0f) rawFrac else rawFrac.pow(spec.sweepExponent)
            val segStartFrac = (activeVw.start - span.first) / totalChars
            val segEndFrac = (activeVw.end - span.first) / totalChars
            val localProg = ((shapedFrac - segStartFrac) / (segEndFrac - segStartFrac).coerceAtLeast(0.001f))
                .coerceIn(0f, 1f)
            if (activeVw.isRtl) {
                activeVw.right - (activeVw.right - activeVw.left) * localProg
            } else {
                activeVw.left + (activeVw.right - activeVw.left) * localProg
            }
        } else {
            val lineLeft = layout.getLineLeft(visualLine) + inset
            val lineRight = layout.getLineRight(visualLine) + inset
            (horizontalAt(layout, revealedChars, visualLine, line.sweepSpans) + inset)
                .coerceIn(lineLeft, lineRight)
        }

        var beamCenterX = rawCharPos
        if (hasTransform) {
            for (i in visualWords.indices) {
                val vw = visualWords[i]
                if (rawCharPos >= vw.sliceLeft && rawCharPos <= vw.sliceRight) {
                    beamCenterX = state.pushX[i] + vw.left + (rawCharPos - vw.left) * state.scaleX[i]
                    break
                }
            }
        }

        val gLeft = (beamCenterX - halfBeam).coerceAtLeast(outerLeft)
        val gRight = (beamCenterX + halfBeam).coerceAtMost(outerRight)
        if (gRight <= gLeft + 1f) continue

        layerPaint.alpha = 1f
        val bounds = Rect(gLeft, srcClipTop, gRight, srcClipBottom)
        val canvas = drawContext.canvas
        canvas.saveLayer(bounds, layerPaint)
        try {
            clipRect(left = gLeft, top = srcClipTop, right = gRight, bottom = srcClipBottom) {
                if (!hasTransform) {
                    this@pieFrontierBeam.drawContent()
                } else {
                    var prevSliceRight = visualWords[0].sliceLeft
                    for (i in visualWords.indices) {
                        val vw = visualWords[i]
                        val sLeft = if (i == 0) vw.sliceLeft else maxOf(vw.sliceLeft, prevSliceRight)
                        val sRight = vw.sliceRight
                        prevSliceRight = maxOf(prevSliceRight, sRight)
                        if (sRight <= sLeft) continue

                        val push = state.pushX[i]
                        val sx = state.scaleX[i]
                        val sy = state.scaleY[i]
                        val destLeft = push + vw.left + (sLeft - vw.left) * sx
                        val destRight = push + vw.left + (sRight - vw.left) * sx
                        if (destRight < gLeft || destLeft > gRight) continue

                        translate(left = push, top = 0f) {
                            if (abs(sx - 1f) > 0.0005f || abs(sy - 1f) > 0.0005f) {
                                scale(sx, sy, pivot = Offset(vw.left, baselineY)) {
                                    clipRect(left = sLeft, top = srcClipTop, right = sRight, bottom = srcClipBottom) {
                                        this@pieFrontierBeam.drawContent()
                                    }
                                }
                            } else {
                                clipRect(left = sLeft, top = srcClipTop, right = sRight, bottom = srcClipBottom) {
                                    this@pieFrontierBeam.drawContent()
                                }
                            }
                        }
                    }
                }
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.30f to Color.White.copy(alpha = 0.72f),
                        0.50f to Color.White,
                        0.70f to Color.White.copy(alpha = 0.72f),
                        1.0f to Color.Transparent,
                        startX = gLeft,
                        endX = gRight,
                    ),
                    topLeft = Offset(gLeft, srcClipTop),
                    size = Size(gRight - gLeft, srcClipBottom - srcClipTop),
                    blendMode = BlendMode.DstIn,
                )
            }
        } finally {
            canvas.restore()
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
    sweepExponent: Float = 1.0f,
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
                sweepExponent = sweepExponent,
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
    sweepExponent: Float,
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
        val rawFrac = (word.charsSungAt(positionMs) / word.text.length.coerceAtLeast(1)).coerceIn(0f, 1f)
        val shapedFrac = if (sweepExponent == 1.0f) rawFrac else rawFrac.pow(sweepExponent)
        val segStartFrac = (vw.start - span.first) / totalChars
        val segEndFrac = (vw.end - span.first) / totalChars
        val localProgress = ((shapedFrac - segStartFrac) / (segEndFrac - segStartFrac).coerceAtLeast(0.001f))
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
