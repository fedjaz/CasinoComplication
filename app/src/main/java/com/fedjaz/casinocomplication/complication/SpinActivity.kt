package com.fedjaz.casinocomplication.complication

import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay

class SpinActivity : ComponentActivity() {

    companion object {
        const val EXTRA_REEL_INDEX = "reel_index"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Disable all window enter/exit animations
        window.setWindowAnimations(0)

        val slotState = SlotState(this)

        // Prevent double-tap
        if (slotState.isSpinning) {
            finish()
            return
        }
        slotState.isSpinning = true

        // Capture current reel values so overlay starts matching the complications
        val currentReels = slotState.reels()

        // Blank complications before overlay appears
        SlotState.blank = true
        BaseReelComplicationService.requestUpdateAll(this)

        // Pre-determine final results
        val finalReel1 = SlotSymbol.random()
        val finalReel2 = SlotSymbol.random()
        val finalReel3 = SlotSymbol.random()

        setContent {
            SpinOverlay(
                currentReels = currentReels,
                finalReels = listOf(finalReel1, finalReel2, finalReel3),
                onRestore = {
                    slotState.saveReels(finalReel1, finalReel2, finalReel3)
                    slotState.isSpinning = false
                    SlotState.blank = false
                    BaseReelComplicationService.requestUpdateAll(this)
                },
                onFinish = {
                    finish()
                }
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        SlotState.spinning = false
        SlotState.blank = false
    }
}

@Composable
private fun SpinOverlay(
    currentReels: List<SlotSymbol>,
    finalReels: List<SlotSymbol>,
    onRestore: () -> Unit,
    onFinish: () -> Unit
) {
    val symbols = SlotSymbol.entries

    var showContent by remember { mutableStateOf(false) }
    var spinning by remember { mutableStateOf(false) }
    var animationComplete by remember { mutableStateOf(false) }

    val context = LocalContext.current

    // Wait for complications to blank, then show overlay and spin
    LaunchedEffect(Unit) {
        delay(450L)
        showContent = true
        spinning = true
    }

    // Vibration: continuous rumble until first reel stops, then clicks for reels 2 and 3
    LaunchedEffect(spinning) {
        if (!spinning) return@LaunchedEffect
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return@LaunchedEffect
        val startTime = System.currentTimeMillis()

        // Continuous vibration that slows down until first reel stops (1500ms)
        while (System.currentTimeMillis() - startTime < 1500L) {
            val progress = ((System.currentTimeMillis() - startTime) / 1500f).coerceIn(0f, 1f)
            val interval = (40 + 260 * progress).toLong()
            vibrator.vibrate(VibrationEffect.createOneShot(20, 60))
            delay(interval)
        }

        // Click when second reel stops (2000ms)
        delay((2000L - (System.currentTimeMillis() - startTime)).coerceAtLeast(0))
        vibrator.vibrate(VibrationEffect.createOneShot(30, 60))

        // Click when third reel stops (2500ms)
        delay((2500L - (System.currentTimeMillis() - startTime)).coerceAtLeast(0))
        vibrator.vibrate(VibrationEffect.createOneShot(30, 60))
    }

    // When the last reel finishes, restore complications and dismiss
    LaunchedEffect(animationComplete) {
        if (!animationComplete) return@LaunchedEffect
        onRestore()
        delay(800L)
        showContent = false
        delay(50L)
        onFinish()
    }

    if (showContent) {
        val density = LocalDensity.current
        val iconSize = with(density) { 43.toDp() }
        val clipSize = with(density) { 100.toDp() }
        val globalYShift = with(density) { (-19).toDp() }
        val sideYShift = with(density) { (-6).toDp() }
        val sideXShift = with(density) { 27.toDp() }
        val topXShift = with(density) { (-1).toDp() }
        val rightXExtra = with(density) { 1.toDp() }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().offset(y = globalYShift),
            contentAlignment = Alignment.Center
        ) {
            val screenWidth = maxWidth
            val screenHeight = maxHeight

            // Reel 1 - Top center (stops second)
            SpinningReel(
                symbols = symbols,
                startSymbol = currentReels[0],
                finalSymbol = finalReels[0],
                spinning = spinning,
                duration = 2000L,
                iconSize = iconSize,
                clipSize = clipSize,
                modifier = Modifier
                    .offset(x = topXShift, y = (-screenHeight * 0.28f))
            )

            // Reel 2 - Left (stops first)
            SpinningReel(
                symbols = symbols,
                startSymbol = currentReels[1],
                finalSymbol = finalReels[1],
                spinning = spinning,
                duration = 1500L,
                iconSize = iconSize,
                clipSize = clipSize,
                modifier = Modifier
                    .offset(
                        x = -screenWidth * 0.27f + sideXShift,
                        y = (-screenHeight * 0.18f) + sideYShift
                    )
            )

            // Reel 3 - Right (triggers completion)
            SpinningReel(
                symbols = symbols,
                startSymbol = currentReels[2],
                finalSymbol = finalReels[2],
                spinning = spinning,
                duration = 2500L,
                iconSize = iconSize,
                clipSize = clipSize,
                onComplete = { animationComplete = true },
                modifier = Modifier
                    .offset(
                        x = screenWidth * 0.27f - sideXShift - rightXExtra,
                        y = (-screenHeight * 0.18f) + sideYShift
                    )
            )
        }
    }
}

@Composable
private fun SpinningReel(
    symbols: List<SlotSymbol>,
    startSymbol: SlotSymbol,
    finalSymbol: SlotSymbol,
    spinning: Boolean,
    duration: Long,
    iconSize: Dp,
    clipSize: Dp,
    onComplete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val clipSizePx = with(density) { clipSize.toPx() }
    val totalSymbols = symbols.size
    val startIdx = startSymbol.ordinal
    val finalIdx = finalSymbol.ordinal

    // Scroll through several full rotations before landing on final symbol
    val fullRotations = (duration / 500).toInt()
    val totalSteps = fullRotations * totalSymbols +
            ((finalIdx - startIdx + totalSymbols) % totalSymbols)
    val totalDistance = totalSteps * clipSizePx

    var scrollOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(spinning) {
        if (!spinning) return@LaunchedEffect

        val startTime = System.currentTimeMillis()

        while (true) {
            val elapsed = (System.currentTimeMillis() - startTime).toFloat()
            val progress = (elapsed / duration).coerceIn(0f, 1f)
            // Cubic ease-out for realistic deceleration
            val t = 1f - progress
            val easedProgress = 1f - t * t * t
            scrollOffset = totalDistance * easedProgress

            if (progress >= 1f) break
            delay(16L)
        }
        scrollOffset = totalDistance
        onComplete?.invoke()
    }

    Box(
        modifier = modifier
            .size(clipSize)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val symbolProgress = scrollOffset / clipSizePx
        val currentIdx = (startIdx + symbolProgress.toInt()) % totalSymbols
        val fractional = scrollOffset % clipSizePx
        val fractionDp = with(density) { fractional.toDp() }

        // Current symbol (scrolling down and out)
        Image(
            painter = painterResource(symbols[currentIdx].iconRes),
            contentDescription = null,
            modifier = Modifier
                .size(iconSize)
                .offset(y = fractionDp)
        )

        // Next symbol (entering from top)
        val nextIdx = (currentIdx + 1) % totalSymbols
        Image(
            painter = painterResource(symbols[nextIdx].iconRes),
            contentDescription = null,
            modifier = Modifier
                .size(iconSize)
                .offset(y = fractionDp - clipSize)
        )
    }
}
