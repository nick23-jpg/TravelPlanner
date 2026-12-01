package com.travelplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.travelplanner.ui.AuthViewModel
import com.travelplanner.ui.Routes
import com.travelplanner.ui.TripTab
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.screens.AccountScreen
import com.travelplanner.ui.screens.ActivityFormScreen
import com.travelplanner.ui.screens.BookingsScreen
import com.travelplanner.ui.screens.BudgetScreen
import com.travelplanner.ui.screens.CoverPhotoScreen
import com.travelplanner.ui.screens.DashboardScreen
import com.travelplanner.ui.screens.ExpenseFormScreen
import com.travelplanner.ui.screens.ItineraryScreen
import com.travelplanner.ui.screens.MembersScreen
import com.travelplanner.ui.screens.MoreScreen
import com.travelplanner.ui.screens.ResetPasswordScreen
import com.travelplanner.ui.screens.SignInScreen
import com.travelplanner.ui.screens.SignUpScreen
import com.travelplanner.ui.screens.StayFormScreen
import com.travelplanner.ui.screens.StopsScreen
import com.travelplanner.ui.screens.TransportFormScreen
import com.travelplanner.ui.screens.TravelInfoScreen
import com.travelplanner.ui.screens.TripFormScreen
import com.travelplanner.ui.screens.TripListScreen
import com.travelplanner.ui.theme.TravelPlannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TravelPlannerTheme {
                TravelPlannerApp()
            }
        }
    }
}

// Every screen and how to get between them. The two ViewModels are created once here and shared,
// so all screens see the same signed-in user and the same trips.
@Composable
fun TravelPlannerApp() {
    val auth: AuthViewModel = viewModel()
    val vm: TripViewModel = viewModel()
    val user by auth.currentUser.collectAsState()
    val nav = rememberNavController()

    // FR-8.2: open on My trips if someone is still signed in, otherwise on Sign in.
    val start = remember { if (auth.currentUser.value != null) Routes.TRIPS else Routes.SIGN_IN }

    // Clears the back stack, so Back can't return to a signed-out (or signed-in) screen.
    fun goToRoot(route: String) = nav.navigate(route) { popUpTo(nav.graph.id) { inclusive = true } }

    NavHost(navController = nav, startDestination = start) {

        // ---------- Accounts (FR-8) ----------
        composable(Routes.SIGN_IN) {
            SignInScreen(
                auth,
                onSignedIn = { goToRoot(Routes.TRIPS) },
                onCreateAccount = { nav.navigate(Routes.SIGN_UP) },
                onForgotPassword = { nav.navigate(Routes.RESET_PASSWORD) }
            )
        }
        composable(Routes.SIGN_UP) {
            SignUpScreen(auth, onBack = { nav.popBackStack() }, onCreated = { goToRoot(Routes.TRIPS) })
        }
        composable(Routes.RESET_PASSWORD) {
            ResetPasswordScreen(auth, onBack = { nav.popBackStack() }, onDone = { nav.popBackStack() })
        }
        composable(Routes.ACCOUNT) {
            val u = user ?: return@composable
            AccountScreen(
                auth, vm, u,
                onBack = { nav.popBackStack() },
                onOpenTrip = { nav.navigate(Routes.tab(it, TripTab.DASHBOARD)) },
                onSignedOut = { goToRoot(Routes.SIGN_IN) }
            )
        }

        // ---------- Trips (FR-1) ----------
        composable(Routes.TRIPS) {
            val u = user ?: return@composable
            TripListScreen(
                vm, u,
                onAddTrip = { nav.navigate(Routes.tripForm()) },
                onOpenTrip = { nav.navigate(Routes.tab(it, TripTab.DASHBOARD)) },
                onOpenAccount = { nav.navigate(Routes.ACCOUNT) }
            )
        }
        composable(
            Routes.TRIP_FORM,
            arguments = listOf(navArgument("tripId") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            val editingId = entry.arguments?.getString("tripId")
            TripFormScreen(vm, editingId) { savedId ->
                nav.popBackStack()
                // A new trip opens on its dashboard straight away.
                if (editingId == null && savedId != null) nav.navigate(Routes.tab(savedId, TripTab.DASHBOARD))
            }
        }

        // ---------- The five trip tabs (FR-6, FR-2, FR-3, FR-4, More) ----------
        tripScreen(Routes.DASHBOARD) { id -> DashboardScreen(vm, id, nav) }
        tripScreen(Routes.ITINERARY) { id -> ItineraryScreen(vm, id, nav) }
        tripScreen(Routes.BUDGET) { id -> BudgetScreen(vm, id, nav) }
        tripScreen(Routes.BOOKINGS) { id -> BookingsScreen(vm, id, nav) }
        tripScreen(Routes.MORE) { id -> MoreScreen(vm, id, nav) }

        // ---------- Forms and sub-screens ----------
        tripItemScreen(Routes.ACTIVITY_FORM) { id, item -> ActivityFormScreen(vm, id, item) { nav.popBackStack() } }
        tripItemScreen(Routes.EXPENSE_FORM) { id, item -> ExpenseFormScreen(vm, id, item) { nav.popBackStack() } }
        tripItemScreen(Routes.STAY_FORM) { id, item -> StayFormScreen(vm, id, item) { nav.popBackStack() } }
        tripItemScreen(Routes.TRANSPORT_FORM) { id, item -> TransportFormScreen(vm, id, item) { nav.popBackStack() } }
        tripScreen(Routes.STOPS) { id -> StopsScreen(vm, id) { nav.popBackStack() } }
        tripScreen(Routes.TRAVEL_INFO) { id -> TravelInfoScreen(vm, id) { nav.popBackStack() } }
        tripScreen(Routes.MEMBERS) { id -> MembersScreen(vm, id) { nav.popBackStack() } }
        tripScreen(Routes.COVER_PHOTO) { id -> CoverPhotoScreen(vm, id) { nav.popBackStack() } }
    }
}

// A screen whose route has {tripId}.
private fun NavGraphBuilder.tripScreen(route: String, content: @Composable (tripId: String) -> Unit) {
    composable(route, arguments = listOf(navArgument("tripId") { type = NavType.StringType })) { entry ->
        val tripId = entry.arguments?.getString("tripId") ?: return@composable
        content(tripId)
    }
}

// A form whose route has {tripId} and an optional {itemId} (missing = add new).
private fun NavGraphBuilder.tripItemScreen(route: String, content: @Composable (tripId: String, itemId: String?) -> Unit) {
    composable(
        route,
        arguments = listOf(
            navArgument("tripId") { type = NavType.StringType },
            navArgument("itemId") { type = NavType.StringType; nullable = true; defaultValue = null }
        )
    ) { entry ->
        val tripId = entry.arguments?.getString("tripId") ?: return@composable
        content(tripId, entry.arguments?.getString("itemId"))
    }
}
