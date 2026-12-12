package com.travelplanner.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// FR-7.1 / NFR-4: data written to the JSON files comes back after a restart.
// NFR-6: a damaged file doesn't crash the app; it's set aside and reported.
class RepositoryTest {

    @get:Rule val folder = TemporaryFolder()

    private fun trip(id: String, owner: String = "sam") =
        Trip(id = id, name = "Trip $id", destination = "Toronto", startDate = "2027-06-01", endDate = "2027-06-10", travelers = 2, ownerId = owner)

    @Test fun `trips survive a restart`() {
        val file = File(folder.root, "trips.json")
        TripRepository(file).saveTrip(trip("a").copy(budgetCents = 100_000, currency = "CAD"))
        val reopened = TripRepository(file)
        assertEquals(1, reopened.trips.value.size)
        assertEquals(100_000L, reopened.getTrip("a")?.budgetCents)
    }

    @Test fun `saving a trip with the same id replaces it, delete removes it`() {
        val repo = TripRepository(File(folder.root, "trips.json"))
        repo.saveTrip(trip("a"))
        repo.saveTrip(trip("a").copy(name = "Renamed"))
        assertEquals(listOf("Renamed"), repo.trips.value.map { it.name })
        repo.deleteTrip("a")
        assertTrue(repo.trips.value.isEmpty())
    }

    @Test fun `iteration 1 trips without an owner are given to the first account`() {
        val file = File(folder.root, "trips.json")
        file.writeText("""[{"id":"old","name":"Old trip","destination":"London","startDate":"2026-12-20","endDate":"2026-12-27","travelers":1,"activities":[]}]""")
        val repo = TripRepository(file)
        assertEquals("", repo.getTrip("old")?.ownerId)
        repo.claimTripsWithoutOwner("sam")
        assertEquals("sam", TripRepository(file).getTrip("old")?.ownerId)
    }

    @Test fun `a damaged file does not crash and is kept aside (NFR-6)`() {
        val file = File(folder.root, "trips.json")
        file.writeText("{ this is not json")
        val repo = TripRepository(file)
        assertTrue(repo.trips.value.isEmpty())
        assertTrue(repo.loadFailed)
        assertTrue(File(folder.root, "trips.json.damaged").exists())
    }

    @Test fun `a damaged file is replaced by the last backup (R-01)`() {
        val file = File(folder.root, "trips.json")
        val repo = TripRepository(file)
        repo.saveTrip(trip("a"))
        repo.saveTrip(trip("b")) // the backup now holds the version with only trip "a"
        file.writeText("{ damaged")
        val reopened = TripRepository(file)
        assertTrue(reopened.loadFailed)
        assertEquals(listOf("a"), reopened.trips.value.map { it.id })
        assertTrue(File(folder.root, "trips.json.damaged").exists())
    }

    @Test fun `a save that cannot be written does not crash and keeps the last good file`() {
        val file = File(folder.root, "trips.json")
        val store = JsonFileStore(file, kotlinx.serialization.builtins.ListSerializer(Trip.serializer())) { emptyList() }
        assertTrue(store.save(listOf(trip("a"))))
        File(folder.root, "trips.json.tmp").mkdir() // a folder where the temporary file should go
        assertFalse(store.save(listOf(trip("b"))))
        assertTrue(store.saveFailed)
        assertEquals(listOf("a"), store.load().map { it.id })
    }

    @Test fun `users are found by email ignoring case, passwords are not stored in plain text (NFR-14)`() {
        val file = File(folder.root, "users.json")
        val repo = UserRepository(file)
        repo.saveUser(
            User(
                id = "sam", firstName = "Sam", lastName = "Rivera", email = "Sam.Rivera@Email.com",
                passwordHash = "HASH", passwordSalt = "SALT", securityQuestion = "Q?",
                securityAnswerHash = "AHASH", securityAnswerSalt = "ASALT"
            )
        )
        assertEquals("sam", UserRepository(file).findByEmail(" sam.rivera@email.com ")?.id)
        assertFalse(file.readText().contains("password1"))
    }

    @Test fun `the signed-in account is remembered (FR-8_2)`() {
        val file = File(folder.root, "session.json")
        SessionRepository(file).signIn("sam")
        assertEquals("sam", SessionRepository(file).userId.value)
        SessionRepository(file).signOut()
        assertNull(SessionRepository(file).userId.value)
    }
}
