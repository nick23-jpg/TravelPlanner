package com.travelplanner

import android.app.Application
import android.content.Context
import com.travelplanner.data.SessionRepository
import com.travelplanner.data.TripRepository
import com.travelplanner.data.UserRepository
import java.io.File

// Android creates this once, before any screen. It builds the repositories a single time and
// every ViewModel shares them, so the account screens and the trip screens always see the same data.
class TravelPlannerApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

// The three JSON files, all in the app's private storage (FR-7.1, NFR-12).
class AppContainer(context: Context) {
    val trips = TripRepository(File(context.filesDir, "trips.json"))
    val users = UserRepository(File(context.filesDir, "users.json"))
    val session = SessionRepository(File(context.filesDir, "session.json"))
}
