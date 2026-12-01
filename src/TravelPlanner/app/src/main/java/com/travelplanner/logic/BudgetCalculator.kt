package com.travelplanner.logic

import com.travelplanner.data.ExpenseCategory
import com.travelplanner.data.Trip

// The budget numbers every screen shows (FR-3.3, FR-3.4, FR-3.5). All amounts are in cents.
object BudgetCalculator {

    fun totalSpent(trip: Trip): Long = trip.expenses.sumOf { it.amountCents }

    // FR-3.3: remaining = budget - total spent. null while no budget is set.
    fun remaining(trip: Trip): Long? = trip.budgetCents?.let { it - totalSpent(trip) }

    // FR-3.4: one total for every category, including the ones with nothing spent yet.
    fun spentByCategory(trip: Trip): Map<ExpenseCategory, Long> =
        ExpenseCategory.values().associateWith { category ->
            trip.expenses.filter { it.category == category }.sumOf { it.amountCents }
        }

    // Share of the budget used, from 0.0 upwards (can go above 1.0 when overspent).
    fun fractionUsed(trip: Trip): Float {
        val budget = trip.budgetCents ?: return 0f
        if (budget <= 0) return 0f
        return totalSpent(trip).toFloat() / budget.toFloat()
    }

    // FR-3.5: warn once spending goes past 100% of the budget.
    fun isOverBudget(trip: Trip): Boolean {
        val budget = trip.budgetCents ?: return false
        return totalSpent(trip) > budget
    }
}
