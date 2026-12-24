package com.roaa.expensetracker.composable.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FloatTweenSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.roaa.expensetracker.composable.WavyShape
import com.roaa.expensetracker.composable.colorBad
import com.roaa.expensetracker.composable.colorGood
import com.roaa.expensetracker.composable.colorNotGood
import com.roaa.expensetracker.composable.numberFormat
import com.roaa.expensetracker.composable.ui.StatCard
import com.roaa.expensetracker.composable.ui.StatCardForHomeCard
import com.roaa.expensetracker.composable.utils.combineColors
import com.roaa.expensetracker.composable.utils.harmonize
import com.roaa.expensetracker.composable.utils.toPalette
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

/** Card comparing [spend] with [budget]. Tapping it flips between spent and remaining. */
@Composable
fun SpendsBudgetCard(
    modifier: Modifier = Modifier,
    budget: BigDecimal,
    spend: BigDecimal,
) {
    var flipCard by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val temp = spend.divide(if(budget == BigDecimal.ZERO) BigDecimal.ONE else budget, 4, RoundingMode.HALF_UP)
    val percent = BigDecimal.ONE.minus(temp)

    val showPercentSpent = temp.multiply(BigDecimal(100)).setScale(2, RoundingMode.HALF_UP)
    val showPercentRemaining = BigDecimal.ONE.minus(temp).multiply(BigDecimal(100)).setScale(
        2,
        RoundingMode.HALF_UP
    )

//    val percentFormatted =  remember{
//        val formatter = NumberFormat.getNumberInstance(Locale.getDefault())
//        formatter.maximumFractionDigits = 2
//        formatter.minimumFractionDigits = 0
//
//        formatter.format(percent.times(100))
//    }

    val shift = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        /** Runs the wave animation in an endless loop. */
        fun anim() {
            coroutineScope.launch {
                shift.animateTo(
                    1f,
                    animationSpec = FloatTweenSpec(4000, 0, LinearEasing)
                )
                shift.animateTo(0f)
                anim()
            }
        }
        anim()
    }

    val percentWithNewSpentAnimated = animateFloatAsState(
        label = "percentWithNewSpentAnimated",
        targetValue = percent.toFloat(),
        animationSpec = TweenSpec(300),
    ).value

    val harmonizedColor = toPalette(
        harmonize(
            combineColors(
                listOf(
                    colorBad,
                    colorNotGood,
                    colorGood,
                ),
                percentWithNewSpentAnimated.coerceIn(0f, 1f),
            )
        )
    )

    StatCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable { flipCard = !flipCard },
        colors = CardDefaults.cardColors(
            containerColor = harmonizedColor.container,
            contentColor = harmonizedColor.onContainer,
        ),
        flip = flipCard,
        value = numberFormat(
            context,
            BigDecimal(if (flipCard) (budget - spend).toDouble() else spend.toDouble()),
        ),
        budget = budget.toString(),
        label = if (flipCard) "Remaining" else "Spent",
        content = {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (flipCard) "${showPercentRemaining}% of budget remaining" else "${showPercentSpent}% of budget spent",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        backdropContent = {
            Box(
                modifier = Modifier
                    .background(
                        harmonizedColor.main,
                        shape = WavyShape(
                            period = 30.dp,
                            amplitude = 2.dp,
                            shift = shift.value,
                        ),
                    )
                    .fillMaxHeight()
                    .fillMaxWidth(percent.toFloat()),
            )
        }
    )
}

/** Home screen version of [SpendsBudgetCard]. [budget] must not be zero. */
@Composable
fun SpendsBudgetCardForHomeScreen(
    modifier: Modifier = Modifier,
    budget: BigDecimal,
    spend: BigDecimal,
) {
    var flipCard by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val temp = spend.divide(budget, 4, RoundingMode.HALF_UP)
    val percent = BigDecimal.ONE.minus(temp)

    val showPercentSpent = temp.multiply(BigDecimal(100)).setScale(2, RoundingMode.HALF_UP)
    val showPercentRemaining = BigDecimal.ONE.minus(temp).multiply(BigDecimal(100)).setScale(
        2,
        RoundingMode.HALF_UP
    )

//    val percentFormatted =  remember{
//        val formatter = NumberFormat.getNumberInstance(Locale.getDefault())
//        formatter.maximumFractionDigits = 2
//        formatter.minimumFractionDigits = 0
//
//        formatter.format(percent.times(100))
//    }

    val shift = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        /** Runs the wave animation in an endless loop. */
        fun anim() {
            coroutineScope.launch {
                shift.animateTo(
                    1f,
                    animationSpec = FloatTweenSpec(4000, 0, LinearEasing)
                )
                shift.animateTo(0f)
                anim()
            }
        }
        anim()
    }

    val percentWithNewSpentAnimated = animateFloatAsState(
        label = "percentWithNewSpentAnimated",
        targetValue = percent.toFloat(),
        animationSpec = TweenSpec(300),
    ).value

    val harmonizedColor = toPalette(
        harmonize(
            combineColors(
                listOf(
                    colorBad,
                    colorNotGood,
                    colorGood,
                ),
                percentWithNewSpentAnimated.coerceIn(0f, 1f),
            )
        )
    )

    StatCardForHomeCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable { flipCard = !flipCard },
        colors = CardDefaults.cardColors(
            containerColor = harmonizedColor.container,
            contentColor = harmonizedColor.onContainer,
        ),
        flip = flipCard,
        value = numberFormat(
            context,
            BigDecimal(if (flipCard) (budget - spend).toDouble() else spend.toDouble()),
        ),
        budget = budget.toString(),
        label = if (flipCard) "Remaining" else "Spent",
        content = {
            Text(
                text = if (flipCard) "${showPercentRemaining}% remaining" else "${showPercentSpent}% spent",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        backdropContent = {
            Box(
                modifier = Modifier
                    .background(
                        harmonizedColor.main,
                        shape = WavyShape(
                            period = 30.dp,
                            amplitude = 2.dp,
                            shift = shift.value,
                        ),
                    )
                    .fillMaxHeight()
                    .fillMaxWidth(percent.toFloat()),
            )
        }
    )
}

//
//@Preview(name = "The budget is almost completely spent")
//@Composable
//private fun Preview() {
//    ExpenseTrackerTheme {
//        SpendsBudgetCard(
//            modifier = Modifier.height(IntrinsicSize.Min),
//            spend = 3740f,
//            budget = 60000f,
//        )
//    }
//}
//
//@Preview(name = "Budget half spent")
//@Composable
//private fun PreviewHalf() {
//    ExpenseTrackerTheme {
//        SpendsBudgetCard(
//            modifier = Modifier.height(IntrinsicSize.Min),
//            spend = 30740f,
//            budget = 60000f,
//        )
//    }
//}
//
//@Preview(name = "Almost no budget")
//@Composable
//private fun PreviewFull() {
//    ExpenseTrackerTheme {
//        SpendsBudgetCard(
//            modifier = Modifier.height(IntrinsicSize.Min),
//            spend = 45740f,
//            budget = 60000f,
//        )
//    }
//}
//
//@Preview(name = "Overspending budget")
//@Composable
//private fun PreviewOverspending() {
//    ExpenseTrackerTheme {
//        SpendsBudgetCard(
//            modifier = Modifier.height(IntrinsicSize.Min),
//            spend = 0f,
//            budget = 60000f,
//        )
//    }
//}
//
//@Preview(name = "Might mode", uiMode = UI_MODE_NIGHT_YES)
//@Composable
//private fun PreviewNightMode() {
//    ExpenseTrackerTheme {
//        SpendsBudgetCard(
//            modifier = Modifier.height(IntrinsicSize.Min),
//            spend = 14740f,
//            budget = 60000f,
//        )
//    }
//}