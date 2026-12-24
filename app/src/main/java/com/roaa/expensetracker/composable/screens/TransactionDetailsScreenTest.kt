package com.roaa.expensetracker.composable.screens

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.roaa.expensetracker.R
import com.roaa.expensetracker.activity.LocalCurrency
import com.roaa.expensetracker.composable.CustomFonts.numberFont
import com.roaa.expensetracker.composable.components.ConfirmationAlertDialog
import com.roaa.expensetracker.composable.components.EditBottomSheet
import com.roaa.expensetracker.composable.components.TopBarForTransactionDetailsScreen
import com.roaa.expensetracker.composable.components.bottomSheetStartEndPadding
import com.roaa.expensetracker.composable.components.bottomSheetTopBottomPadding
import com.roaa.expensetracker.composable.components.spaceHeightInDetail
import com.roaa.expensetracker.composable.components.valueArrangement
import com.roaa.expensetracker.composable.greenColor
import com.roaa.expensetracker.composable.navigation.NavigationManager
import com.roaa.expensetracker.composable.navigation.onBackPressed
import com.roaa.expensetracker.composable.orange
import com.roaa.expensetracker.composable.secondaryAlpha
import com.roaa.expensetracker.composable.utils.IconState
import com.roaa.expensetracker.composable.utils.toPalette
import com.roaa.expensetracker.hilt.AllViewModel
import com.roaa.expensetracker.utilities.Constants.EXPENSE
import com.roaa.expensetracker.utilities.toDisplayStringForMonthWithYear
import com.roaa.expensetracker.utilities.toLocalDate
import kotlinx.coroutines.launch

/** Details of the selected transaction, with options to edit, delete or exclude it from the budget. */
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailsScreen(
    modifier: Modifier = Modifier,
    rootNavController: NavHostController,
    navigationManager: NavigationManager,
    viewModel: AllViewModel,
) {
    val singleTransaction by viewModel.uiViewModel.transactionDetailsWithViewModelFlow.collectAsState()
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var excludeTransactionFromBudget by remember { mutableStateOf(!singleTransaction.transaction.includeInRespectiveBudget) }

    Scaffold(containerColor = Color.Transparent, topBar = {
        TopBarForTransactionDetailsScreen("", false, {
            rootNavController.onBackPressed()
        }, {})
    }) {
        Surface {
            val scroll = rememberScrollState()
            val colorPalette =
                toPalette(if (singleTransaction.transaction.type == EXPENSE) orange else greenColor)
            val labelAndValueStyle = typography.bodyMedium
            val image =
                rememberAsyncImagePainter(
                    if (singleTransaction.transaction.type == EXPENSE)
                        R.drawable.expense_icon_new
                    else
                        R.drawable.income_icon_new
                )

            val gradient =
                Brush.verticalGradient(
                    listOf(
                        colorPalette.main.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.surface
                    )
                )
            ConstraintLayout(
                Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                val (content, bottomRow) = createRefs()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .background(gradient)
                        .constrainAs(content) {
                            top.linkTo(parent.top)
                            bottom.linkTo(bottomRow.top)
                            start.linkTo(parent.start)
                            end.linkTo(parent.end)
                        }
                ) {

                    Spacer(Modifier.height(128.dp))
                    Card(
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.size(128.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = colorPalette.main.copy(
                                alpha = 0.3f
                            )
                        ),
                        onClick = {
                        }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = image,
                                modifier = Modifier.size(64.dp),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colorPalette.main)
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "${LocalCurrency.current.currencySymbol} ${singleTransaction.transaction.amount}",
                        style = typography.displayMedium.copy(fontFamily = numberFont),
                        color = colorPalette.main
                    )
//        Text(text = "Food & Drink", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(0.dp))
                    Text(
                        text = singleTransaction.transaction.note,
                        style = typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                    Spacer(Modifier.height(24.dp))

                    var categoryMenuExpanded by remember { mutableStateOf(false) }
                    val categoryList by viewModel.categoryViewModel.allCategoryList.collectAsState()
//                var selectedCategory by remember {
//                    mutableStateOf(
//                        firstSampleClass.apply {
//                            categoryName = "Food & Expense"
//                            categoryIconNumber = 1
//                        }
//                    )
//                }

                    Box(
                        modifier = modifier.wrapContentWidth()
                    ) {
                        Button(
                            modifier = Modifier.padding(end = 0.dp),
                            onClick = { categoryMenuExpanded = !categoryMenuExpanded },
                            colors = ButtonColors(
                                containerColor = colorPalette.container.copy(alpha = 0.3f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                disabledContainerColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(
                                start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp
                            )
                        ) {
                            val newImage =
                                rememberAsyncImagePainter(IconState.fromNumber(singleTransaction.category.categoryIconNumber))
                            Image(
                                painter = newImage,
                                contentDescription = "Test Image",
                                modifier = Modifier.size(24.dp),
                            )

                            Text(
                                text = singleTransaction.category.categoryName,
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .padding(start = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
//                        Icon(
//                            Icons.Filled.KeyboardArrowDown,
//                            "backIcon",
//                            modifier = Modifier
//                        )
                        }
//                    DropDownMenu(
//                        Modifier,
//                        categoryMenuExpanded,
//                        orangePalette,
//                        onDismiss = { categoryMenuExpanded = false },
//                        categoryList,
//                        selectedCategorySetter = {
//                            selectedCategory = it
////                    scope.launch {
////                        uiViewModel.errorStatusInAddBottomSheet.emit(false)
////                    }
//                        },
//                    )

                    }

                    if (false) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(
                                5.dp,
                                Alignment.CenterHorizontally
                            ),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                            modifier = Modifier
                                .wrapContentHeight()
                                .fillMaxWidth()
                                .padding(top = 12.dp)

                        ) {
                            TagChip("Morning")
                            TagChip("Akurdi")
                            TagChip("Money")
                            TagChip("Hello Tag")
                            TagChip("Paid by Hrishi")
                            TagChip("Pune")
                        }
                        Spacer(Modifier.height(48.dp))
                    }
                    Spacer(Modifier.height(50.dp))
                    Row(
                        Modifier.padding(bottomSheetStartEndPadding, bottomSheetTopBottomPadding)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(16.dp),
                        ) {
                            Spacer(Modifier.width(12.dp))
                            Column {
                                ValueLabelList(
                                    Modifier,
                                    labelAndValueStyle,
                                    "Type",
                                    singleTransaction.transaction.type,
                                    23,
                                    Icons.Outlined.Cable
                                )
                                Spacer(Modifier.height(spaceHeightInDetail))
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    thickness = 1.dp
                                )
                                Spacer(Modifier.height(spaceHeightInDetail))
                                ValueLabelList(
                                    Modifier,
                                    labelAndValueStyle,
                                    "Category",
                                    singleTransaction.category.categoryName,
                                    23,
                                    Icons.Outlined.Category
                                )
                                Spacer(Modifier.height(spaceHeightInDetail))
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    thickness = 1.dp
                                )
                                Spacer(Modifier.height(spaceHeightInDetail))
                                ValueLabelList(
                                    Modifier,
                                    labelAndValueStyle,
                                    "Date",
                                    singleTransaction.transaction.date.toLocalDate()
                                        .toDisplayStringForMonthWithYear(),
                                    23,
                                    Icons.Outlined.DateRange
                                )
                                Spacer(Modifier.height(spaceHeightInDetail))
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    thickness = 1.dp
                                )
                                Spacer(Modifier.height(spaceHeightInDetail))
                                ValueLabelList(
                                    Modifier,
                                    labelAndValueStyle,
                                    "Payment Method",
                                    singleTransaction.BankAccount.bankName,
                                    23,
                                    Icons.Outlined.Payment
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(
                        Modifier.padding(bottomSheetStartEndPadding, bottomSheetTopBottomPadding)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 16.dp),
                        ) {

                            Column {
                                TitleWithCheckBox(
                                    Modifier,
                                    labelAndValueStyle,
                                    "Exclude from budget",
                                    excludeTransactionFromBudget,
                                    {
                                        excludeTransactionFromBudget = it
                                        scope.launch {
                                            singleTransaction.transaction.let {
                                                val temp =
                                                    it.copy(includeInRespectiveBudget = !excludeTransactionFromBudget)
                                                viewModel.transactionsViewModel.updateForBudgetSwitchDataInDatabase(
                                                    temp
                                                )
                                            }

                                        }
                                    }
                                )

                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                Box(
                    Modifier
                        .padding(16.dp, 0.dp)
                        .constrainAs(bottomRow) {
                            bottom.linkTo(parent.bottom)
                            start.linkTo(parent.start)
                            end.linkTo(parent.end)
                        }) {
                    BottomActionRow(
                        Modifier,
                        { showDeleteConfirmation = !showDeleteConfirmation },
                        { showEdit = !showEdit })
                }
            }
        }
    }
    AnimatedVisibility(showDeleteConfirmation) {
        ConfirmationAlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            onConfirmation = {
                scope.launch {
                    viewModel.transactionsViewModel.deleteSingleTransaction(singleTransaction.transaction)
                    showDeleteConfirmation = false
                    rootNavController.onBackPressed()
                }
            },
            dialogTitle = "Delete Transaction",
            dialogText = "Are you sure, you want to delete this transaction",
            icon = ImageVector.vectorResource(R.drawable.icon_expense)
        )
    }
    AnimatedVisibility(showEdit) {

        EditBottomSheet(
            viewModel,
            singleTransaction,
            closeBottomSheet = {
                showEdit = !showEdit
            },
        )

    }
}

/** Row with an icon, a label and its value. */
@Composable
fun ValueLabelList(
    modifier: Modifier = Modifier,
    labelAndValueStyle: TextStyle,
    labelName: String,
    labelValue: String,
    iconNumber: Int,
    image: ImageVector
) {
    Row(
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Icon(
                image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = secondaryAlpha)
            )

            Text(
                text = labelName,
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = secondaryAlpha),
                style = labelAndValueStyle
            )
        }
        Row(
            Modifier.weight(1f),
            horizontalArrangement = valueArrangement,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = labelValue,
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = labelAndValueStyle
            )
        }
    }
}

/** Labelled checkbox for excluding the transaction from the budget. */
@Composable
fun TitleWithCheckBox(
    modifier: Modifier = Modifier,
    labelAndValueStyle: TextStyle,
    labelName: String,
    excludeTransactionFromBudget: Boolean,
    excludeTransactionFromBudgetSetter: (Boolean) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.weight(0.8f),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {

            Icon(
                Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = secondaryAlpha)
            )

            Text(
                text = labelName,
                modifier = Modifier.padding(start = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = secondaryAlpha),
                style = labelAndValueStyle
            )
        }
        Row(
            Modifier.weight(0.2f),
            horizontalArrangement = valueArrangement,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Switch(
                checked = excludeTransactionFromBudget,
                onCheckedChange = {
                    excludeTransactionFromBudgetSetter(it)
                },
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .scale(0.7f)
            )
//            Checkbox(
//                checked = excludeTransactionFromBudget,
//                onCheckedChange = { excludeTransactionFromBudget = it }
//            )
        }
    }
}

/** Row with the delete and edit buttons. */
@Composable
fun BottomActionRow(
    modifier: Modifier = Modifier,
    showDeleteButtonSetter: () -> Unit,
    showEditButtonSetter: () -> Unit
) {
    Row {
        TextButton(
            onClick = {
                showDeleteButtonSetter()
            },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "delete",
                modifier = Modifier.padding(end = 4.dp)
            )
            Text("Delete")
        }
        Spacer(Modifier.width(12.dp))
        TextButton(onClick = { showEditButtonSetter() }, modifier = Modifier.weight(1f)) {
            Icon(
                Icons.Filled.Edit,
                contentDescription = "edit",
                modifier = Modifier.padding(end = 4.dp)
            )
            Text("Edit")
        }
    }


}

/** Box with an icon and a labelled value, tinted with [color]. */
@Composable
fun SingleInfoBoxForTransactions(
    modifier: Modifier,
    label: String,
    value: String,
    color: Color,
    icon: Int
) {
    val paletteColor = toPalette(color)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                alpha = 0.3f
            )
        ),
        modifier = modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(5.dp, 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(50),
                modifier = Modifier.size(48.dp),
                colors = CardDefaults.cardColors(containerColor = paletteColor.main.copy(alpha = 0.1f))
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(icon),
                        modifier = Modifier.size(24.dp),
                        contentDescription = null
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = label, style = typography.labelLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface.copy(0.38f)
            )
            Spacer(Modifier.height(0.dp))
            Text(
                text = value, style = typography.titleMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

}

/** Chip showing a tag. Tapping it does nothing. */
@Composable
fun TagChip(text: String) {
    SuggestionChip(
        onClick = {  },
        label = { Text(text) },
        colors = SuggestionChipDefaults.suggestionChipColors(
            labelColor = MaterialTheme.colorScheme.onSurface.copy(
                0.6f
            )
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(15.dp)
    )
}

/** Selectable month chip. The year is left out when it equals [currentYear]. */
@Composable
fun MonthChip(
    monthWithYear: String,
    currentYear: String,
    selectedChip: String,
    selectedChipSetter: (String) -> Unit
) {
    val text = if (monthWithYear.split(" ").get(1) == currentYear) {
        monthWithYear.split(" ").get(0)
    } else {
        monthWithYear
    }
    FilterChip(
        selected = monthWithYear == selectedChip,
        onClick = { selectedChipSetter(monthWithYear) },
        label = {
            Text(
                text = text,
                style = typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            labelColor = MaterialTheme.colorScheme.onSurface.copy(
                0.6f
            )
        ),
        border = if (monthWithYear == selectedChip) BorderStroke(
            0.dp,
            Color.Transparent
        )
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(10.dp)
    )
}