package com.roaa.expensetracker.composable.screens

import com.roaa.expensetracker.composable.glass.GlassDefaults
import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.aay.compose.donutChart.model.PieChartData
import com.roaa.expensetracker.activity.LocalCurrency
import com.roaa.expensetracker.composable.CustomFonts
import com.roaa.expensetracker.composable.cardBackgroundColor
import com.roaa.expensetracker.composable.color1
import com.roaa.expensetracker.composable.color2
import com.roaa.expensetracker.composable.color3
import com.roaa.expensetracker.composable.color4
import com.roaa.expensetracker.composable.color5
import com.roaa.expensetracker.composable.color6
import com.roaa.expensetracker.composable.color7
import com.roaa.expensetracker.composable.color8
import com.roaa.expensetracker.composable.components.BankChips
import com.roaa.expensetracker.composable.components.BottomSheetContentItemDetails
import com.roaa.expensetracker.composable.components.CategoryChips
import com.roaa.expensetracker.composable.components.CategoryTypeChips
import com.roaa.expensetracker.composable.components.ChipsForFilter
import com.roaa.expensetracker.composable.components.DatePickerModal
import com.roaa.expensetracker.composable.components.ErrorRow
import com.roaa.expensetracker.composable.components.Header
import com.roaa.expensetracker.composable.components.SingleTransaction
import com.roaa.expensetracker.composable.components.TopBar
import com.roaa.expensetracker.composable.navigation.NavigationManager
import com.roaa.expensetracker.composable.navigation.handleBackNavigation
import com.roaa.expensetracker.composable.orange
import com.roaa.expensetracker.composable.statisticsComponent.AnimatedPieChart
import com.roaa.expensetracker.composable.statisticsComponent.BarChartStatisticsScreen
import com.roaa.expensetracker.composable.statisticsComponent.BarChartTest
import com.roaa.expensetracker.composable.statisticsComponent.PieData
import com.roaa.expensetracker.composable.statisticsComponent.Test
import com.roaa.expensetracker.composable.utils.IconState
import com.roaa.expensetracker.composable.utils.toPalette
import com.roaa.expensetracker.converters.TransactionConverter
import com.roaa.expensetracker.hilt.AllViewModel
import com.roaa.expensetracker.model.BankAccountsClass
import com.roaa.expensetracker.model.CategoryClass
import com.roaa.expensetracker.utilities.BankChipItem
import com.roaa.expensetracker.utilities.CategoryChipItem
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.Constants.INCOME
import com.roaa.expensetracker.utilities.LongMillisToNormalLong
import com.roaa.expensetracker.utilities.colorList
import com.roaa.expensetracker.utilities.createListForBarGraph
import com.roaa.expensetracker.utilities.getDatesBetween
import com.roaa.expensetracker.utilities.getDayDifference
import com.roaa.expensetracker.utilities.getPreviousAndNext100Months
import com.roaa.expensetracker.utilities.getPreviousAndNext100Weeks
import com.roaa.expensetracker.utilities.getPreviousAndNext500Days
import com.roaa.expensetracker.utilities.getPreviousAndNext500DaysForFilter
import com.roaa.expensetracker.utilities.parseAmount
import com.roaa.expensetracker.utilities.toDisplayDate
import com.roaa.expensetracker.utilities.toDisplayStringForMonthWithYear
import com.roaa.expensetracker.utilities.toLocalDate
import com.roaa.expensetracker.utilities.toLong
import com.roaa.expensetracker.utilities.toLongMillis
import com.roaa.expensetracker.utilities.utilityModalClass.CategorySummaryClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyTotalExpenseIncomeClass
import com.roaa.expensetracker.utilities.utilityModalClass.emptyTransactionWithDetailsClass
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** Earlier statistics screen with sample data. Not used by the navigation. */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun StatisticsScreen(
    navHostController: NavHostController,
    navigationManager: NavigationManager,
) {
    val options = listOf("Day", "Week", "Month")
    var selectedIndex by remember { mutableIntStateOf(0) }
    val rememberLazyListState = rememberLazyListState()
    val scrollState = rememberScrollState()
    var filterRowContent by remember { mutableStateOf(getPreviousAndNext500Days(LocalDate.now())) }
    var selectedIndexForFilterChip by remember { mutableStateOf(filterRowContent.size / 2) }
    var categoryWiseDropDown by remember { mutableStateOf(true) }
    var expenseWiseDropDown by remember { mutableStateOf(true) }
    var incomeWiseDropDown by remember { mutableStateOf(true) }
    LaunchedEffect(selectedIndex) {
        filterRowContent = when (selectedIndex) {
            0 -> getPreviousAndNext500DaysForFilter(LocalDate.now())
            1 -> getPreviousAndNext100Weeks()
            2 -> getPreviousAndNext100Months(LocalDate.now())
            else -> getPreviousAndNext500Days(LocalDate.now())
        }
        selectedIndexForFilterChip = filterRowContent.size / 2
        rememberLazyListState.scrollToItem((filterRowContent.size / 2))
    }

    BackHandler() {
        handleBackNavigation(navigationManager)
    }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopBar(
                title = "Statistics",
                showDelete = false,
                sendUserBackToPreviousActivity = { handleBackNavigation(navigationManager) },
                delete = {})
        },
    ) {
        Column(
            modifier = Modifier
                .padding(it)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .animateContentSize(), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row {
                Column {
                    FilledTonalButton(
                        onClick = {}, contentPadding = PaddingValues(
                            start = 24.dp, top = 12.dp, end = 20.dp, bottom = 12.dp
                        ), colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            text = "last 1 month", style = typography.titleMedium
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Settings")

                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row {
                Column {
                    ThreeOptionTextSwitch(
                        selectedIndex = selectedIndex,
                        items = options,
                        onSelectionChange = {
                            selectedIndex = it
                        })
                }
                IconButton(onClick = {}) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Settings")
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(
                state = rememberLazyListState, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filterRowContent) { index, text ->
                    ChipsForFilter(
                        index, selectedIndexForFilterChip, text
                    ) { selectedIndexForFilterChip = it }
                }

            }
            Spacer(Modifier.height(32.dp))
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
                shape = RoundedCornerShape(25.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { categoryWiseDropDown = !categoryWiseDropDown },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category wise analysis",
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                .weight(0.9f),
                            style = typography.titleMedium
                        )
                        IconButton(onClick = { categoryWiseDropDown = !categoryWiseDropDown }) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "down")
                        }
                    }
                    AnimatedVisibility(categoryWiseDropDown) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AnimatedPieChart(
                                    Modifier.size(240.dp), listOf(
                                        PieData("Food", 40f, color1),
                                        PieData("Transportation", 62f, color2),
                                        PieData("Fuel", 50f, color3),
                                        PieData("Other", 100f, color4),
                                        PieData("Food", 40f, color5),
                                        PieData("Transportation", 62f, color6),
                                        PieData("Fuel", 50f, color7),
                                        PieData("Other", 100f, color8)
                                    )
                                )
                                //Test(Modifier, pieDataList)
                                Text("Testing")
                            }
                            Spacer(Modifier.height(8.dp))
                            CategoryStatEntry(Modifier, color1)
                            CategoryStatEntry(Modifier, color2)
                            CategoryStatEntry(Modifier, color3)
                            CategoryStatEntry(Modifier, color4)
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(48.dp))
            Row {
                Column {
                    ThreeOptionTextSwitch(
                        selectedIndex = selectedIndex,
                        items = options,
                        onSelectionChange = {
                            selectedIndex = it
                        })
                }
            }
            Spacer(Modifier.height(16.dp))
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
                shape = RoundedCornerShape(25.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expenseWiseDropDown = !expenseWiseDropDown },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Expense Analysis",
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                .weight(0.9f),
                            style = typography.titleMedium
                        )
                        IconButton(onClick = { expenseWiseDropDown = !expenseWiseDropDown }) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "down")
                        }
                    }

                    AnimatedVisibility(expenseWiseDropDown) {
                        Column {
                            val palette = toPalette(orange)
                            BarChartTest(
                                modifier = Modifier, palette = palette
                            )
                        }

                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Card(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBackgroundColor),
                shape = RoundedCornerShape(25.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { incomeWiseDropDown = !incomeWiseDropDown },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Income Analysis",
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                .weight(0.9f),
                            style = typography.titleMedium
                        )
                        IconButton(onClick = { incomeWiseDropDown = !incomeWiseDropDown }) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "down")
                        }
                    }
                    AnimatedVisibility(incomeWiseDropDown) {
                        val palette = toPalette(orange)
                        BarChartTest(
                            modifier = Modifier, palette = palette
                        )

                    }
                }
            }
        }


    }
}


/** Sample category row with fixed values, tinted with [color]. */
@Composable
fun CategoryStatEntry(modifier: Modifier = Modifier, color: Color) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { }
                .background(color.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(0.8f), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    modifier = Modifier
                        .size(36.dp)
                        .fillMaxSize(),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
                    ) {
                        val image = rememberAsyncImagePainter(IconState.fromNumber(1))
                        Image(
                            painter = image,
                            contentDescription = "Image 1",
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }


                Spacer(modifier = Modifier.width(16.dp))

                Row() {
                    Text(
                        text = "Food & Expense",
                        style = typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "(60%)",
                        style = typography.bodyLarge.copy(fontFamily = CustomFonts.numberFont),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }


//                Spacer(modifier = Modifier.width(16.dp))
            }
            Text(
                text = parseAmount(BigDecimal(34735)),
                style = typography.bodyLarge.copy(fontFamily = CustomFonts.numberFont)
            )
        }
    }
}

@Preview
@Composable
private fun CategoryStatEntryPreview() {
    CategoryStatEntry(Modifier, color1)
}


/** Statistics screen with totals and charts for the chosen filters. */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter", "UnusedBoxWithConstraintsScope")
@Composable
fun StatisticsScreenTest(
    navHostController: NavHostController,
    navigationManager: NavigationManager,
    viewModel: AllViewModel,
) {
    val options = listOf("Expense", "Income")
    var selectedIndex by remember { mutableIntStateOf(0) }
    var startDate by remember { mutableStateOf<Long>(LocalDate.now().minusMonths(1).toLong()) }
    var endDate by remember { mutableStateOf<Long>(LocalDate.now().toLong()) }
    val scrollState = rememberScrollState()
    var showFilterBottomSheet by remember { mutableStateOf(false) }
    var categoryType by remember { mutableStateOf(EXPENSE) }
    val detailsBottomSheet = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var showBankAccountAnalysisBottomSheet by remember { mutableStateOf(false) }
    var showCategoryAnalysisBottomSheet by remember { mutableStateOf(false) }

    //Flows
    val transactionsForTimePeriodFromRoom by viewModel.transactionsViewModel.getTotalTransactionForPeriod(
        startDate, endDate
    ).collectAsState(
        listOf(emptyTransactionWithDetailsClass)
    )
    val bankAccountList by viewModel.bankAccountsViewModel.allBankAccountList.collectAsState()
    val allExpenseCategoryList by viewModel.categoryViewModel.onlyExpenseCategoryNames.collectAsStateWithLifecycle()
    val allIncomeCategoryList by viewModel.categoryViewModel.onlyIncomeCategoryNames.collectAsStateWithLifecycle()
    var showTransactionDetailsBottomSheet by remember { mutableStateOf(false) }
    var selectedTransaction by remember { mutableStateOf(emptyTransactionWithDetailsClass) }
    val totalAmountListForTimePeriodFromRoom by viewModel.transactionsViewModel.getListOfTotalAmountPerDayForRangeForCompose(
        startDate, endDate
    ).collectAsState(listOf(emptyTotalExpenseIncomeClass))

    var selectedCategoryTypeIndex by remember { mutableIntStateOf(if (categoryType == EXPENSE) 0 else 1) }
    val totalAmountMap = totalAmountListForTimePeriodFromRoom.associateBy { it.date }
    var selectedCategoryList by remember { mutableStateOf(allExpenseCategoryList) }
    var selectedBankAccountList by remember { mutableStateOf(bankAccountList) }
    val filteredTransactions =
        transactionsForTimePeriodFromRoom.filter { it.transaction.type == categoryType }
            .filter { it.category in selectedCategoryList }
            .filter { it.BankAccount in selectedBankAccountList }
    val filteredTransactionsTotalAmount = filteredTransactions.sumOf { it.transaction.amount }


    val title = if (categoryType == EXPENSE) "Total Expense" else "Total Income"
    val transactionCount = filteredTransactions.size


    var currentTimePeriodExpenseAllDayAndDatesListAndMaxValue = createListForBarGraph(
        getDatesBetween(
            startDate.toLocalDate(), endDate.toLocalDate()
        ), totalAmountMap
    )

    var totalAmount = BigDecimal.ZERO

    val categoryListData =
        filteredTransactions.groupBy { it.category }
            .mapValues { (category, list) ->
                totalAmount += list.fold(BigDecimal.ZERO) { acc, i -> acc + i.transaction.amount }
                CategorySummaryClass(
                    category,
                    list.size,
                    ((list.size.toBigDecimal().div(transactionCount.toBigDecimal())) * BigDecimal(
                        100
                    )),
                    list.sumOf { it.transaction.amount },
                    colorList.random()
                )
            }
    categoryListData.onEachIndexed { index, entry ->
        entry.value.color = colorList[index % colorList.size]
        entry.value.percentage =
            ((entry.value.totalAmount.divide(
                if (totalAmount == BigDecimal.ZERO) BigDecimal.ONE else totalAmount, 2,
                RoundingMode.HALF_UP
            )).multiply(BigDecimal(100)))
    }
    val sortedCategoryListData = categoryListData.toList()
        .sortedByDescending { it.second.totalAmount } // Sort by value
        .toMap()

    val transactionsMap =
        filteredTransactions.sortedByDescending { it.transaction.date }
            .groupBy { it.transaction.date }
            .toSortedMap()

    val transactionConverterList = transactionsMap.map {
        TransactionConverter(it.key.toString(), it.value)
    }.reversed()


    BackHandler() {
        handleBackNavigation(navigationManager)
    }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopBar(
                title = "Statistics",
                showDelete = false,
                sendUserBackToPreviousActivity = { handleBackNavigation(navigationManager) },
                delete = {})
        },
    ) {
        Column(
            modifier = Modifier
                .padding(it)
                .fillMaxSize()
                .animateContentSize(), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Column {
                            FilledTonalButton(
                                onClick = { showFilterBottomSheet = !showFilterBottomSheet },
                                contentPadding = PaddingValues(
                                    start = 24.dp, top = 12.dp, end = 20.dp, bottom = 12.dp
                                ),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Text(
                                    text = "${
                                        startDate.toLocalDate().toDisplayStringForMonthWithYear()
                                            .split(",")[0]
                                    }-${endDate.toLocalDate().toDisplayStringForMonthWithYear()}",
                                    style = typography.titleMedium
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.FilterList, contentDescription = "Settings")

                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
//                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
//                        Column {
//                            TextSwitch(
//                                selectedIndex = selectedIndex,
//                                items = options,
//                                onSelectionChange = {
//                                    selectedIndex = it
//                                })
//                        }
//                    }
                    Spacer(Modifier.height(24.dp))
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                            ) {
                                AnimatedContent(targetState = title) {
                                    Text(
                                        text = it,
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = 4.dp
                                        ),
                                        style = typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                                AnimatedContent(targetState = filteredTransactionsTotalAmount) {
                                    Text(
                                        text = "${LocalCurrency.current.currencySymbol} ${
                                            parseAmount(
                                                it
                                            )
                                        }",
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = 0.dp
                                        ),
                                        style = typography.headlineMedium.copy(fontFamily = CustomFonts.numberFont)
                                    )
                                }
                                AnimatedContent(targetState = transactionCount) {
                                    Text(
                                        text = "${it} Transaction",
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp, vertical = 8.dp
                                        ),
                                        style = typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    )
                                }
                            }
                            FilledTonalButton(
                                onClick = {}, contentPadding = PaddingValues(
                                    start = 24.dp, top = 12.dp, end = 20.dp, bottom = 12.dp
                                ), colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ), modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "Daily", style = typography.bodyMedium
                                )
                                Icon(
                                    Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Settings"
                                )

                            }
                        }

                        key(currentTimePeriodExpenseAllDayAndDatesListAndMaxValue.first) {
                            Column {
                                val palette = toPalette(orange)
                                BarChartStatisticsScreen(
                                    modifier = Modifier,
                                    currentTimePeriodExpenseAllDayAndDatesListAndMaxValue.first,
                                    palette = palette,
                                    selectedIndex = selectedIndex
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                    Column(
                        verticalArrangement = Arrangement.Top,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            text = "Category",
                            style = typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column {
                            Spacer(Modifier.height(16.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            ) {
                                val pieDataList = sortedCategoryListData.map {
                                    PieChartData(
                                        partName = it.key.categoryName,
                                        data = if (it.value.totalAmount == BigDecimal.ZERO) 1.0 else it.value.totalAmount.toDouble(),
                                        color = it.value.color,
                                    )
                                }
                                key(sortedCategoryListData) {
                                    Test(
                                        Modifier,
                                        sortedCategoryListData,
                                        MaterialTheme.colorScheme.onSurface,
                                        MaterialTheme.colorScheme.surface
                                    )
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                            Column {
                                sortedCategoryListData.values.toList().forEach {
                                    CategoryStatEntryTest(Modifier, it)
                                }
                            }
                        }
                    }
                    //bottom statistics
                    if (false) {
                        Spacer(Modifier.height(24.dp))
                        Row(Modifier.padding(horizontal = 16.dp)) {
                            FilledTonalButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    showBankAccountAnalysisBottomSheet =
                                        !showBankAccountAnalysisBottomSheet
                                },
                                contentPadding = PaddingValues(
                                    start = 24.dp, top = 12.dp, end = 20.dp, bottom = 12.dp
                                ),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row {
                                        Icon(
                                            Icons.Rounded.BarChart,
                                            contentDescription = "Settings",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Bank Account Analysis",
                                            style = typography.titleMedium
                                        )
                                    }

                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Settings"
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.padding(horizontal = 16.dp)) {
                            FilledTonalButton(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    showCategoryAnalysisBottomSheet =
                                        !showCategoryAnalysisBottomSheet
                                },
                                contentPadding = PaddingValues(
                                    start = 24.dp, top = 12.dp, end = 20.dp, bottom = 12.dp
                                ),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row {
                                        Icon(
                                            Icons.Rounded.BubbleChart,
                                            contentDescription = "pie chart",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Category Wise Analysis",
                                            style = typography.titleMedium
                                        )
                                    }

                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Settings"
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        text = "Transactions",
                        style = typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(0.dp))
                }
                transactionConverterList.forEach { (date, transactionList) ->
                    val newdate = transactionList.get(0).transaction.date
                    item {
                        Header(
                            if (newdate == System.currentTimeMillis()
                                    .LongMillisToNormalLong()
                            ) "Today"
                            else date.toLocalDate().toDisplayDate()
                        )
                    }
                    items(transactionList, key = { it.transaction.id }) { item ->
                        SingleTransaction(item, onSingleItemClick = {
                            selectedTransaction = it
                            showTransactionDetailsBottomSheet = !showTransactionDetailsBottomSheet
                        },false)
                    }
                }

                //Spacer(Modifier.height(32.dp))
            }
        }
    }
    if (showFilterBottomSheet) {
        FilterBottomSheet(
            modifier = Modifier,
            viewModel = viewModel,
            closeBottomSheet = { showFilterBottomSheet = !showFilterBottomSheet },
            startDateOuter = startDate,
            endDateOuter = endDate,
            bankAccountList = bankAccountList,
            selectedBankAccount = selectedBankAccountList,
            categoryTypeList = options,
            selectedCategoryTypeIndexOuter = selectedCategoryTypeIndex,
            selectedCategoryList = selectedCategoryList,
            allExpenseCategoryList = allExpenseCategoryList,
            allIncomeCategoryList = allIncomeCategoryList,
            saveButtonClicked = { startDateFinal, endDateFinal, durationFinal, bankAccountListInner, type, selectedCategoryListInner ->
                startDate = startDateFinal
                endDate = endDateFinal
                selectedBankAccountList = bankAccountListInner
                selectedCategoryTypeIndex = if (type == EXPENSE) 0 else 1
                categoryType = type
                selectedCategoryList = selectedCategoryListInner
                showFilterBottomSheet = !showFilterBottomSheet

            },
        )
    }

    if (showTransactionDetailsBottomSheet) {
        BottomSheetContentItemDetails(
            detailsBottomSheet,
            viewModel,
            selectedTransaction,
            { showTransactionDetailsBottomSheet = !showTransactionDetailsBottomSheet })
    }

    if (showBankAccountAnalysisBottomSheet) {
//        BankAnalysisBottomSheet(
//            Modifier,
//            { showBankAccountAnalysisBottomSheet = !showBankAccountAnalysisBottomSheet },
//            bankAccountList,
//            transactionsForTimePeriodFromRoom
//        )
    }

    if (showCategoryAnalysisBottomSheet) {
        // BankAnalysisBottomSheet()
    }


}

/** One category row with its share of the total. */
@Composable
fun CategoryStatEntryTest(
    modifier: Modifier = Modifier, categorySummaryClass: CategorySummaryClass
) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(0.8f), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    modifier = Modifier
                        .size(36.dp)
                        .fillMaxSize(),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center
                    ) {
                        val image =
                            rememberAsyncImagePainter(IconState.fromNumber(categorySummaryClass.categoryClass.categoryIconNumber))
                        Image(
                            painter = image,
                            contentDescription = "Image 1",
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }


                Spacer(modifier = Modifier.width(16.dp))
                Row() {
                    Box(
                        Modifier.background(
                            categorySummaryClass.color, RoundedCornerShape(
                                topEnd = 0.dp,
                                topStart = 15.dp,
                                bottomEnd = 0.dp,
                                bottomStart = 15.dp
                            )
                        )
                    ) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(
                                text = "${String.format("%.2f", categorySummaryClass.percentage)}%",
                                style = typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(5.dp))
                    Box(
                        Modifier.background(
                            categorySummaryClass.color.copy(alpha = 0.5f),
                            RoundedCornerShape(
                                topEnd = 15.dp,
                                topStart = 0.dp,
                                bottomEnd = 15.dp,
                                bottomStart = 0.dp
                            )
                        )
                    ) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(
                                text = "${categorySummaryClass.categoryClass.categoryName} X${categorySummaryClass.transactionCount}",
                                style = typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Text(
                text = "${LocalCurrency.current.currencySymbol} ${parseAmount(categorySummaryClass.totalAmount)}",
                style = typography.bodyMedium.copy(fontFamily = CustomFonts.numberFont)
            )
        }
    }
}


/**
 * Sheet for filtering the statistics by date, account, type and category.
 *
 * Changes are kept in the sheet until the user applies them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    modifier: Modifier = Modifier,
    viewModel: AllViewModel,
    closeBottomSheet: () -> Unit,
    startDateOuter: Long,
    endDateOuter: Long,
    bankAccountList: List<BankAccountsClass>,
    selectedBankAccount: List<BankAccountsClass>,
    categoryTypeList: List<String>,
    selectedCategoryTypeIndexOuter: Int,
    selectedCategoryList: List<CategoryClass>,
    allExpenseCategoryList: List<CategoryClass>,
    allIncomeCategoryList: List<CategoryClass>,
    saveButtonClicked: (Long, Long, Long, List<BankAccountsClass>, String, List<CategoryClass>) -> Unit,
) {
    var startDate by remember { mutableStateOf<Long>(startDateOuter) }
    var endDate by remember { mutableStateOf<Long>(endDateOuter) }
    var selectedCategoryTypeIndex by remember { mutableStateOf(selectedCategoryTypeIndexOuter) }

    val uiCategoryList =
        if (selectedCategoryTypeIndex == 0) allExpenseCategoryList.map { CategoryChipItem(it) } else allIncomeCategoryList.map {
            CategoryChipItem(it)
        }
    val selectedCategorySet = selectedCategoryList.toSet()
    uiCategoryList.forEach { it.isSelected.value = it.categoryClass in selectedCategorySet }

    val uiBankAccountList = bankAccountList.map { BankChipItem(it) }
    val selectedBankAccountSet = selectedBankAccount.toSet()
    uiBankAccountList.forEach { it.isSelected.value = it.bankAccountsClass in selectedBankAccount }

    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedDuration by remember {
        mutableStateOf(
            getDayDifference(
                startDate.toLocalDate(),
                endDate.toLocalDate()
            )
        )
    }
    val showErrorStatus by viewModel.uiViewModel.errorStatusInStatisticsFilter.collectAsState(false)
    val scope = rememberCoroutineScope()

    LaunchedEffect(startDate, endDate) {
        if (endDate < startDate) {
            scope.launch {
                viewModel.uiViewModel.errorStatusInStatisticsFilter.emit(true)
                viewModel.uiViewModel.setErrorMessage("End Date should be greater than Start Date")
            }
        } else {
            viewModel.uiViewModel.errorStatusInStatisticsFilter.emit(false)
        }
        selectedDuration = getDayDifference(startDate.toLocalDate(), endDate.toLocalDate())
    }
    ModalBottomSheet(
        containerColor = GlassDefaults.sheetColor(),
        shape = GlassDefaults.SheetShape,
        onDismissRequest = closeBottomSheet,
        sheetState = bottomSheetState
    ) {
        FilterBottomSheetContent(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            closeBottomSheet,
            startDate,
            { startDate = it },
            endDate,
            { endDate = it },
            selectedDuration,
            uiBankAccountList,
            selectedBankAccount,
            categoryTypeList,
            selectedCategoryTypeIndex,
            { selectedCategoryTypeIndex = it },
            uiCategoryList,
            showErrorStatus,
            { startDate, endDate, selectedTypeIndex ->
                val selectedBankAccountList =
                    uiBankAccountList.filter { it.isSelected.value == true }
                        .map { it.bankAccountsClass }
                val selectedCategoryList =
                    uiCategoryList.filter { it.isSelected.value == true }.map { it.categoryClass }
                val type = if (selectedCategoryTypeIndex == 0) EXPENSE else INCOME
                saveButtonClicked(
                    startDate,
                    endDate,
                    selectedDuration,
                    selectedBankAccountList,
                    type,
                    selectedCategoryList
                )
            }
        )
    }
}

/** Content of [FilterBottomSheet]. All state is passed in. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheetContent(
    modifier: Modifier = Modifier,
    closeBottomSheet: () -> Unit,
    startDate: Long,
    setStartDate: (Long) -> Unit,
    endDate: Long,
    setEndDate: (Long) -> Unit,
    selectedDuration: Long,
    uiBankAccountList: List<BankChipItem>,
    selectedBankAccountList: List<BankAccountsClass>,
    categoryTypeList: List<String>,
    selectedCategoryTypeIndex: Int,
    setSelectedCategoryTypeIndex: (Int) -> Unit,
    uiCategoryList: List<CategoryChipItem>,
    showErrorStatus: Boolean,
    saveButtonClicked: (Long, Long, Int) -> Unit
) {
    val startDatePickerState =
        rememberDatePickerState(initialSelectedDateMillis = startDate.toLocalDate().toLongMillis())
    val endDatePickerState =
        rememberDatePickerState(initialSelectedDateMillis = endDate.toLocalDate().toLongMillis())
    var showStartDateDayPicker by remember { mutableStateOf(false) }
    var showEndDateDayPicker by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Column(
            verticalArrangement = Arrangement.Top, modifier = Modifier
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .background(
                            Color.Transparent, shape = RoundedCornerShape(25.dp)
                        )
                        .padding(start = 16.dp)
                        .border(
                            BorderStroke(
                                1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                            ), RoundedCornerShape(25.dp)
                        )
                        .clip(RoundedCornerShape(25.dp))
                        .clickable {
                            showStartDateDayPicker = !showStartDateDayPicker
                        }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = startDate.toLocalDate().toDisplayStringForMonthWithYear(),
                            textAlign = TextAlign.Center,
                            style = typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Box(
                    Modifier
                        .weight(1f)
                        .background(
                            Color.Transparent, shape = RoundedCornerShape(25.dp)
                        )
                        .padding(end = 16.dp)
                        .border(
                            BorderStroke(
                                1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                            ), RoundedCornerShape(25.dp)
                        )
                        .clip(RoundedCornerShape(25.dp))
                        .clickable {
                            showEndDateDayPicker = !showEndDateDayPicker
                        }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = endDate.toLocalDate().toDisplayStringForMonthWithYear(),
                            textAlign = TextAlign.Center,
                            style = typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy()
                        )
                    }
                }
            }
            Text(
                modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                text = "Selected duration ${selectedDuration} days",
                style = typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(24.dp))
            Text(
                modifier = modifier,
                text = "Account",
                style = typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier
            ) {
                uiBankAccountList.forEachIndexed { index, chipItem ->
                    BankChips(
                        bankAccountsClass = chipItem.bankAccountsClass,
                        isSelected = chipItem.isSelected.value,
                        setChipAsSelected = {
                            chipItem.isSelected.value = !chipItem.isSelected.value
                        })
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                modifier = modifier,
                text = "Category Type",
                style = typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categoryTypeList.forEachIndexed { index, categoryType ->
                    CategoryTypeChips(
                        index = index,
                        selectedIndex = selectedCategoryTypeIndex,
                        text = categoryType,
                        selectChip = {
                            setSelectedCategoryTypeIndex(index)
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                modifier = modifier,
                text = "Category",
                style = typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = modifier.animateContentSize()
            ) {
                uiCategoryList.forEachIndexed { index, chipItem ->
                    CategoryChips(
                        categoryClass = chipItem.categoryClass,
                        isSelected = chipItem.isSelected.value,
                        setChipAsSelected = {
                            chipItem.isSelected.value = !chipItem.isSelected.value
                        }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ErrorRow(showErrorStatus)
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(
                enabled = !showErrorStatus,
                onClick = {
                    saveButtonClicked(
                        startDate,
                        endDate,
                        selectedCategoryTypeIndex,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Apply",
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    textAlign = TextAlign.Center
                )

            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (showStartDateDayPicker) {
        DatePickerModal(startDatePickerState, {
            setStartDate(it ?: LocalDate.now().toLong())
        }) {
            showStartDateDayPicker = !showStartDateDayPicker
        }
    }
    if (showEndDateDayPicker) {
        DatePickerModal(endDatePickerState, {
            setEndDate(it ?: LocalDate.now().toLong())
        }) {
            showEndDateDayPicker = !showEndDateDayPicker
        }
    }
}

//@Preview(showBackground = true)
//@Composable
//private fun FilterBottomSheetContentPreview() {
//    FilterBottomSheetContent(
//        modifier = Modifier,
//        closeBottomSheet = {},
//        bankAccountList = listOf(),
//        selectedBankAccount = emptyBank,
//        setSelectedChip = {},
//        startDate = 1L,
//        setStartDate = {},
//        endDate = 1L,
//        setEndDate = {},
//        selectedDuration = 3L,
//        categoryTypeList = listOf(),
//        selectedCategoryTypeIndex = 0,
//        setSelectedCategoryTypeIndex = {},
//        list = listOf(),
//        showErrorStatus = false,
//        saveButtonClicked = {}
//    )
//}

//Bank Analysis Bottom sheet
//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun BankAnalysisBottomSheet(
//    modifier: Modifier = Modifier,
//    dismissBottomSheet: () -> Unit,
//    bankAccountList: List<BankAccountsClass>,
//    transactionsForTimePeriodFromRoom: List<TransactionWithDetails>
//) {
//    val bottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
//    var selectedBankAccount by remember { mutableStateOf(bankAccountList.get(0)) }
//    ModalBottomSheet(sheetState = bottomSheetState, onDismissRequest = { dismissBottomSheet() }) {
//        BankAnalysisBottomSheetContent(
//            Modifier.padding(horizontal = 16.dp),
//            bankAccountList, transactionsForTimePeriodFromRoom,
//            selectedBankAccount,
//        ) {
//            selectedBankAccount = it
//        }
//    }
//}
//
//@OptIn(ExperimentalLayoutApi::class)
//@Composable
//fun BankAnalysisBottomSheetContent(
//    modifier: Modifier = Modifier,
//    bankAccountList: List<BankAccountsClass>,
//    transactionsForTimePeriodFromRoom: List<TransactionWithDetails>,
//    selectedBankAccount: BankAccountsClass,
//    setSelectedBankAccount: (BankAccountsClass) -> Unit
//) {
//    Column(modifier = Modifier.fillMaxWidth()) {
//        Row(modifier) {
//            Text(
//                modifier = Modifier,
//                text = "Account",
//                style = typography.titleMedium,
//                color = MaterialTheme.colorScheme.onSurface
//            )
//        }
//        Spacer(Modifier.height(16.dp))
//        FlowRow(
//            horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()
//        ) {
//            bankAccountList.forEachIndexed { index, bankAccountsClass ->
//                BankChips(
//                    selectedBankAccount, bankAccountsClass
//                ) { setSelectedBankAccount(it) }
//            }
//        }
//        Spacer(Modifier.height(12.dp))
//        HorizontalDivider(
//            modifier = modifier,
//            thickness = 1.dp,
//            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
//        )
//        Spacer(Modifier.height(12.dp))
//
//        LazyColumn() {
//            item {
//                Column(
//                    Modifier.padding(horizontal = 16.dp),
//                    verticalArrangement = Arrangement.spacedBy(8.dp)
//                ) {
//                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
//                        SingleInfoBox(
//                            Modifier.weight(1f),
//                            "Minimum Spend",
//                            "${LocalCurrency.current.currencySymbol} 3000",
//                        )
//                        SingleInfoBox(
//                            Modifier.weight(1f),
//                            "Maximum Spend",
//                            "${LocalCurrency.current.currencySymbol} 3000",
//                        )
//                    }
//                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
//                        SingleInfoBox(
//                            Modifier.weight(1f),
//                            "Total Transactions",
//                            "39",
//                        )
//                    }
//                }
//                BarChartTest(Modifier, palette = toPalette(orange))
//            }
//            item {
//                if (transactionsForTimePeriodFromRoom.isNotEmpty()) {
//                    Text(
//                        modifier = modifier.padding(vertical = 8.dp),
//                        text = "Transactions",
//                        style = typography.titleMedium,
//                        color = MaterialTheme.colorScheme.onSurface
//                    )
//                }
//            }
//            items(transactionsForTimePeriodFromRoom, key = { it.transaction.id }) {
//                SingleTransaction(it) {
////                    singleTransaction = it
////                    bottomSheet = !bottomSheet
//                }
//            }
//        }
//    }
//}

//@Preview(showBackground = true)
//@Composable
//private fun BankAnalysisBottomSheetContentPreview() {
//    BankAnalysisBottomSheetContent(
//        modifier = Modifier.padding(horizontal = 16.dp),
//        transactionsForTimePeriodFromRoom = listOf(),
//        bankAccountList = listOf(emptyBank, emptyBank, emptyBank),
//        selectedBankAccount = emptyBank,
//        setSelectedBankAccount = { })
//}

