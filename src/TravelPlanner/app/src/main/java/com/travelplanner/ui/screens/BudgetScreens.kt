package com.travelplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalActivity
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.travelplanner.data.ExpenseCategory
import com.travelplanner.data.Trip
import com.travelplanner.logic.BudgetCalculator
import com.travelplanner.logic.Money
import com.travelplanner.logic.Permissions
import com.travelplanner.ui.CURRENCIES
import com.travelplanner.ui.Routes
import com.travelplanner.ui.TripTab
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.Banner
import com.travelplanner.ui.components.ChoiceChips
import com.travelplanner.ui.components.ConfirmDialog
import com.travelplanner.ui.components.DateField
import com.travelplanner.ui.components.DropdownField
import com.travelplanner.ui.components.EmptyState
import com.travelplanner.ui.components.FormScaffold
import com.travelplanner.ui.components.IconTile
import com.travelplanner.ui.components.SectionHeader
import com.travelplanner.ui.components.TripTabScaffold
import com.travelplanner.ui.formatMoney
import com.travelplanner.ui.formatShortDate
import com.travelplanner.ui.theme.CatAccommodation
import com.travelplanner.ui.theme.CatActivities
import com.travelplanner.ui.theme.CatFood
import com.travelplanner.ui.theme.CatOther
import com.travelplanner.ui.theme.CatTransportation
import java.time.LocalDate

fun categoryIcon(category: ExpenseCategory): ImageVector = when (category) {
    ExpenseCategory.TRANSPORTATION -> Icons.Outlined.DirectionsCar
    ExpenseCategory.ACCOMMODATION -> Icons.Outlined.Hotel
    ExpenseCategory.FOOD -> Icons.Outlined.Restaurant
    ExpenseCategory.ACTIVITIES -> Icons.Outlined.LocalActivity
    ExpenseCategory.OTHER -> Icons.Outlined.MoreHoriz
}

fun categoryColor(category: ExpenseCategory): Color = when (category) {
    ExpenseCategory.TRANSPORTATION -> CatTransportation
    ExpenseCategory.ACCOMMODATION -> CatAccommodation
    ExpenseCategory.FOOD -> CatFood
    ExpenseCategory.ACTIVITIES -> CatActivities
    ExpenseCategory.OTHER -> CatOther
}

// FR-3.3: spent and remaining. FR-3.4: totals by category. FR-3.5: overspend warning.
// FR-3.6: tap an expense to edit or delete it (Members only their own, FR-5.3).
@Composable
fun BudgetScreen(vm: TripViewModel, tripId: String, nav: NavController) {
    val trips by vm.myTrips.collectAsState()
    val userId by vm.currentUserId.collectAsState()
    val trip = trips.find { it.id == tripId } ?: return
    val organizer = Permissions.isOrganizer(trip, userId)
    var editingBudget by remember { mutableStateOf(false) }
    val spent = BudgetCalculator.totalSpent(trip)
    val byCategory = BudgetCalculator.spentByCategory(trip)

    TripTabScaffold(
        tab = TripTab.BUDGET, tripId = tripId, navController = nav, title = "Budget", subtitle = trip.name,
        actions = {
            if (organizer) IconButton(onClick = { editingBudget = true }) { Icon(Icons.Outlined.Edit, contentDescription = "Set budget") }
        },
        floatingActionButton = {
            if (Permissions.canAddEntries(trip, userId)) {
                ExtendedFloatingActionButton(
                    onClick = { nav.navigate(Routes.expenseForm(tripId)) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Add expense") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { BudgetSummary(trip, spent, organizer) { editingBudget = true } }
            if (BudgetCalculator.isOverBudget(trip)) {
                item {
                    Banner(
                        "Over budget: you've spent ${formatMoney(spent, trip.currency)}, which is " +
                            "${formatMoney(-(BudgetCalculator.remaining(trip) ?: 0L), trip.currency)} more than the budget.",
                        MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Outlined.WarningAmber
                    )
                }
            }

            item { SectionHeader("By category") }
            items(ExpenseCategory.values().toList(), key = { "cat-" + it.name }) { category ->
                val amount = byCategory[category] ?: 0L
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(categoryIcon(category), categoryColor(category))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(category.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text(formatMoney(amount, trip.currency), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        }
                        LinearProgressIndicator(
                            progress = { if (spent == 0L) 0f else amount.toFloat() / spent.toFloat() },
                            color = categoryColor(category),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(50))
                        )
                    }
                }
            }

            item { SectionHeader("Expenses") }
            if (trip.expenses.isEmpty()) item { EmptyState("No expenses yet.") }
            items(trip.expenses.sortedByDescending { it.date }, key = { it.id }) { expense ->
                val canEdit = Permissions.canEditEntry(trip, userId, expense.addedBy)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (canEdit) Modifier.clickable { nav.navigate(Routes.expenseForm(tripId, expense.id)) } else Modifier)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(categoryIcon(expense.category), categoryColor(expense.category))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(expense.note.ifBlank { expense.category.label }, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${expense.category.label} · ${formatShortDate(expense.date)} · added by ${vm.user(expense.addedBy)?.firstName ?: "unknown"}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(formatMoney(expense.amountCents, trip.currency), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }

    if (editingBudget) {
        SetBudgetDialog(trip, onSave = { amount, currency -> vm.setBudget(tripId, amount, currency) }, onClose = { editingBudget = false })
    }
}

@Composable
private fun BudgetSummary(trip: Trip, spent: Long, organizer: Boolean, onSetBudget: () -> Unit) {
    val budget = trip.budgetCents
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Spent so far", style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatMoney(spent, trip.currency), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (budget != null) {
                    val remaining = BudgetCalculator.remaining(trip) ?: 0L
                    Pill(if (remaining >= 0) "${formatMoney(remaining, trip.currency)} left" else "${formatMoney(-remaining, trip.currency)} over")
                }
            }
            if (budget == null) {
                Text(if (organizer) "No budget set yet." else "The Organizer hasn't set a budget yet.")
                if (organizer) Button(onClick = onSetBudget) { Text("Set budget") }
            } else {
                LinearProgressIndicator(
                    progress = { BudgetCalculator.fractionUsed(trip).coerceIn(0f, 1f) },
                    color = if (BudgetCalculator.isOverBudget(trip)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                )
                Text(
                    "${(BudgetCalculator.fractionUsed(trip) * 100).toInt()}% of your ${formatMoney(budget, trip.currency)} ${trip.currency} budget",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// FR-3.1: an amount greater than 0, in a currency the user chooses.
@Composable
private fun SetBudgetDialog(trip: Trip, onSave: (String, String) -> Map<String, String>, onClose: () -> Unit) {
    var amount by rememberSaveable { mutableStateOf(trip.budgetCents?.let { Money.centsToInput(it) } ?: "") }
    var currency by rememberSaveable { mutableStateOf(trip.currency) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Trip budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextInput("Total budget", amount, { amount = it }, errors["amount"], keyboard = KeyboardType.Decimal)
                DropdownField("Currency", CURRENCIES, currency, { it }, { currency = it }, errors["currency"])
                errors["form"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                errors = onSave(amount, currency)
                if (errors.isEmpty()) onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}

// FR-3.2 and FR-3.6: add or edit an expense. Delete is in the top bar when editing.
@Composable
fun ExpenseFormScreen(vm: TripViewModel, tripId: String, expenseId: String?, onDone: () -> Unit) {
    val trip = remember(tripId) { vm.myTrips.value.find { it.id == tripId } } ?: return
    val existing = remember(expenseId) { expenseId?.let { id -> trip.expenses.find { it.id == id } } }
    val today = LocalDate.now().toString()
    val defaultDate = if (today in trip.startDate..trip.endDate) today else trip.startDate

    var amount by rememberSaveable { mutableStateOf(existing?.let { Money.centsToInput(it.amountCents) } ?: "") }
    var category by rememberSaveable { mutableStateOf(existing?.category) }
    var date by rememberSaveable { mutableStateOf(existing?.date ?: defaultDate) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    // US-07: after a save that leaves the trip over budget, warn and offer two choices.
    var showOverBudget by remember { mutableStateOf(false) }
    var adjustingBudget by remember { mutableStateOf(false) }
    val organizer = Permissions.isOrganizer(trip, vm.currentUserId.collectAsState().value)
    val latest = vm.myTrips.collectAsState().value.find { it.id == tripId } ?: trip

    FormScaffold(
        title = if (existing == null) "Add expense" else "Edit expense",
        onBack = onDone,
        actions = {
            if (existing != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete expense") }
        }
    ) {
        TextInput("Amount (${trip.currency})", amount, { amount = it }, errors["amount"], keyboard = KeyboardType.Decimal)
        Text("Category", style = MaterialTheme.typography.labelLarge)
        ChoiceChips(ExpenseCategory.values().toList(), category, { it.label }) { category = it }
        errors["category"]?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        DateField("Date", date, { date = it }, errors["date"])
        TextInput("Note (optional)", note, { note = it }, null)
        errors["form"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = {
                val result = vm.saveExpense(tripId, expenseId, amount, category, date, note)
                errors = result.errors
                if (errors.isEmpty()) {
                    if (result.overBudget) showOverBudget = true else onDone()
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) { Text(if (existing == null) "Add expense" else "Save changes") }
    }

    if (showOverBudget) {
        val spent = BudgetCalculator.totalSpent(latest)
        val over = -(BudgetCalculator.remaining(latest) ?: 0L)
        AlertDialog(
            onDismissRequest = { showOverBudget = false; onDone() },
            icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null) },
            title = { Text("You're over budget") },
            text = {
                Text(
                    "The expense was saved. Spending is now ${formatMoney(spent, latest.currency)}, " +
                        "which is ${formatMoney(over, latest.currency)} over the budget." +
                        if (organizer) "" else " Only the Organizer can change the budget."
                )
            },
            confirmButton = {
                if (organizer) {
                    TextButton(onClick = { showOverBudget = false; adjustingBudget = true }) { Text("Adjust budget") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverBudget = false; onDone() }) { Text("Review expenses") }
            }
        )
    }

    if (adjustingBudget) {
        SetBudgetDialog(
            latest,
            onSave = { amount, currency -> vm.setBudget(tripId, amount, currency) },
            onClose = { adjustingBudget = false; onDone() }
        )
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            title = "Delete this expense?",
            text = "${formatMoney(existing.amountCents, trip.currency)} for ${existing.category.label} will be removed.",
            confirmLabel = "Delete",
            onConfirm = {
                vm.deleteExpense(tripId, existing.id)
                confirmDelete = false
                onDone()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
