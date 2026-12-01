package com.travelplanner.ui

// Every screen's address. A route like "trip/{tripId}/budget" carries the trip's id,
// so the screen knows which trip to show. "?itemId=" is optional: no itemId means "add new".
object Routes {
    const val SIGN_IN = "signIn"
    const val SIGN_UP = "signUp"
    const val RESET_PASSWORD = "resetPassword"
    const val TRIPS = "trips"
    const val ACCOUNT = "account"

    const val TRIP_FORM = "tripForm?tripId={tripId}"
    fun tripForm(tripId: String? = null) = if (tripId == null) "tripForm" else "tripForm?tripId=$tripId"

    // The five tabs inside a trip
    const val DASHBOARD = "trip/{tripId}/dashboard"
    const val ITINERARY = "trip/{tripId}/itinerary"
    const val BUDGET = "trip/{tripId}/budget"
    const val BOOKINGS = "trip/{tripId}/bookings"
    const val MORE = "trip/{tripId}/more"
    fun tab(tripId: String, tab: TripTab) = "trip/$tripId/${tab.path}"

    // Forms and sub-screens inside a trip
    const val ACTIVITY_FORM = "trip/{tripId}/activity?itemId={itemId}"
    const val EXPENSE_FORM = "trip/{tripId}/expense?itemId={itemId}"
    const val STAY_FORM = "trip/{tripId}/stay?itemId={itemId}"
    const val TRANSPORT_FORM = "trip/{tripId}/transport?itemId={itemId}"
    const val STOPS = "trip/{tripId}/stops"
    const val TRAVEL_INFO = "trip/{tripId}/travelInfo"
    const val MEMBERS = "trip/{tripId}/members"
    const val COVER_PHOTO = "trip/{tripId}/cover"

    fun activityForm(tripId: String, itemId: String? = null) = withItem(tripId, "activity", itemId)
    fun expenseForm(tripId: String, itemId: String? = null) = withItem(tripId, "expense", itemId)
    fun stayForm(tripId: String, itemId: String? = null) = withItem(tripId, "stay", itemId)
    fun transportForm(tripId: String, itemId: String? = null) = withItem(tripId, "transport", itemId)
    fun stops(tripId: String) = "trip/$tripId/stops"
    fun travelInfo(tripId: String) = "trip/$tripId/travelInfo"
    fun members(tripId: String) = "trip/$tripId/members"
    fun coverPhoto(tripId: String) = "trip/$tripId/cover"

    private fun withItem(tripId: String, page: String, itemId: String?) =
        "trip/$tripId/$page" + (itemId?.let { "?itemId=$it" } ?: "")
}

enum class TripTab(val label: String, val path: String) {
    DASHBOARD("Dashboard", "dashboard"),
    ITINERARY("Itinerary", "itinerary"),
    BUDGET("Budget", "budget"),
    BOOKINGS("Bookings", "bookings"),
    MORE("More", "more")
}
