package com.monogate.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monogate.app.data.AppRepository
import com.monogate.app.domain.MathDifficulty
import com.monogate.app.domain.MathOperation
import com.monogate.app.domain.MathProblemGenerator
import com.monogate.app.ui.components.AppIconBadge
import com.monogate.app.ui.components.MonochromeKeypad
import com.monogate.app.ui.theme.LocalMonoPalette
import com.monogate.app.ui.theme.TabularMonoStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MathGateScreen(
    targetPackage: String,
    appLabel: String,
    isPreview: Boolean,
    unlockMinutes: Int,
    difficulty: MathDifficulty,
    allowedOperations: Set<MathOperation>,
    totalProblems: Int,
    monochromeIcons: Boolean,
    appRepository: AppRepository,
    onUnlocked: () -> Unit,
    onExitApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMonoPalette.current
    val scope = rememberCoroutineScope()

    val safeTotalProblems = totalProblems.coerceAtLeast(1)
    var currentStep by remember(targetPackage, isPreview) { mutableIntStateOf(1) }
    var problem by remember(targetPackage, isPreview) {
        mutableStateOf(MathProblemGenerator.generate(difficulty, allowedOperations))
    }
    var userInput by remember(targetPackage, isPreview) { mutableStateOf("") }
    var showError by remember(targetPackage, isPreview) { mutableStateOf(false) }
    var unlockedSuccess by remember(targetPackage, isPreview) { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }

    fun triggerWrongAnswerFeedback() {
        showError = true
        userInput = ""
        scope.launch {
            val offsets = listOf(-14f, 14f, -10f, 10f, -6f, 6f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 36))
            }
        }
    }

    fun submitAnswer() {
        if (userInput.isBlank() || unlockedSuccess) return
        if (problem.isCorrect(userInput)) {
            showError = false
            if (currentStep < safeTotalProblems) {
                currentStep += 1
                userInput = ""
                problem = MathProblemGenerator.generate(difficulty, allowedOperations)
            } else {
                unlockedSuccess = true
            }
        } else {
            triggerWrongAnswerFeedback()
        }
    }

    LaunchedEffect(unlockedSuccess) {
        if (unlockedSuccess) {
            delay(280L)
            onUnlocked()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.scrim)
            .safeDrawingPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(palette.surface)
                .border(1.dp, palette.borderStrong, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconBadge(
                        packageName = targetPackage,
                        label = appLabel,
                        appRepository = appRepository,
                        monochrome = monochromeIcons,
                        size = 36.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPreview) "PREVIEW GATE" else "OPENING APP",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.textSecondary
                        )
                        Text(
                            text = appLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (safeTotalProblems > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .border(1.dp, palette.borderStrong, RoundedCornerShape(100.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$currentStep/$safeTotalProblems",
                                style = TabularMonoStyle.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.textPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.border, CircleShape)
                            .clickable(enabled = !unlockedSuccess) {
                                showError = false
                                userInput = ""
                                problem = MathProblemGenerator.generate(difficulty, allowedOperations)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "New problem",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .border(1.dp, palette.border, CircleShape)
                            .clickable(onClick = onExitApp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Exit",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (unlockedSuccess) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.accent)
                        .padding(vertical = 36.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.onAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = if (isPreview) "CHALLENGE SOLVED" else "ACCESS GRANTED",
                        style = TabularMonoStyle.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = palette.onAccent
                    )
                    Text(
                        text = if (isPreview) "Preview complete" else "$unlockMinutes minutes unlocked",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onAccent.copy(alpha = 0.8f)
                    )
                }
            } else {
                // Math Problem Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceElevated)
                        .border(
                            width = 1.dp,
                            color = if (showError) palette.textPrimary else palette.border,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${difficulty.label.uppercase()} • ${unlockMinutes}M UNLOCK",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.textSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "${problem.expression} =",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .widthIn(min = 140.dp, max = 220.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface)
                            .border(
                                width = if (userInput.isNotEmpty() || showError) 1.5.dp else 1.dp,
                                color = if (userInput.isNotEmpty() || showError) palette.textPrimary else palette.borderStrong,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userInput.ifEmpty { "?" },
                            style = TabularMonoStyle.copy(
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (userInput.isEmpty()) palette.textMuted else palette.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (showError) "Incorrect — try again" else "Solve to continue",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = if (showError) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (showError) palette.textPrimary else palette.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                MonochromeKeypad(
                    onDigit = { digit ->
                        if (userInput.length < 6) {
                            showError = false
                            userInput += digit
                        }
                    },
                    onBackspace = {
                        if (userInput.isNotEmpty()) {
                            showError = false
                            userInput = userInput.dropLast(1)
                        }
                    },
                    onClear = {
                        showError = false
                        userInput = ""
                    },
                    onSubmit = ::submitAnswer,
                    submitEnabled = userInput.isNotEmpty()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onExitApp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isPreview) "CLOSE PREVIEW" else "STAY FOCUSED • EXIT APP",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.textSecondary
                )
            }
        }
    }
}
