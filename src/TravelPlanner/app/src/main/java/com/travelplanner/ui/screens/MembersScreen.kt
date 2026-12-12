package com.travelplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.travelplanner.data.Activity
import com.travelplanner.data.Responsibility
import com.travelplanner.data.Role
import com.travelplanner.data.Trip
import com.travelplanner.data.User
import com.travelplanner.logic.Permissions
import com.travelplanner.ui.TripViewModel
import com.travelplanner.ui.components.Avatar
import com.travelplanner.ui.components.ConfirmDialog
import com.travelplanner.ui.components.DropdownField
import com.travelplanner.ui.components.EmptyState
import com.travelplanner.ui.components.FormScaffold
import com.travelplanner.ui.components.SectionHeader
import com.travelplanner.ui.formatShortDate
import com.travelplanner.ui.formatTime

// Group planning in one screen:
// FR-5.1 invite by email (Organizer), FR-5.7 member list with contact details,
// FR-5.8 remove a member (Organizer), FR-5.6 assign responsibilities and tick them off.
@Composable
fun MembersScreen(vm: TripViewModel, tripId: String, onBack: () -> Unit) {
    val trips by vm.myTrips.collectAsState()
    val userId by vm.currentUserId.collectAsState()
    vm.users.collectAsState().value // redraw when someone edits their contact details
    val trip = trips.find { it.id == tripId } ?: return
    val organizer = Permissions.isOrganizer(trip, userId)
    var email by rememberSaveable { mutableStateOf("") }
    var inviteMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var removing by remember { mutableStateOf<User?>(null) }
    var assigning by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<Responsibility?>(null) }

    FormScaffold(title = "Members", onBack = onBack) {
        Text(trip.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        // FR-5.1
        if (organizer) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Invite someone with an account on this phone", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextInput("Email", email, { email = it; inviteMessage = null }, null, Modifier.weight(1f), keyboard = KeyboardType.Email)
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            val error = vm.invite(tripId, email)
                            inviteMessage = if (error == null) true to "Invitation sent. They'll see it next time they sign in." else false to error
                            if (error == null) email = ""
                        }) { Text("Invite") }
                    }
                    inviteMessage?.let { (ok, message) ->
                        Text(message, style = MaterialTheme.typography.bodySmall, color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // FR-5.7 (and FR-5.3: everyone's role is shown)
        SectionHeader("On this trip")
        Permissions.peopleOn(trip).forEach { personId ->
            val person = vm.user(personId) ?: return@forEach
            PersonRow(
                person = person,
                isMe = personId == userId,
                role = if (personId == trip.ownerId) Role.ORGANIZER else Role.MEMBER,
                onRemove = if (organizer && personId != trip.ownerId) ({ removing = person }) else null
            )
        }
        trip.invitedIds.forEach { invitedId ->
            val person = vm.user(invitedId) ?: return@forEach
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(person.initials)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(person.fullName, style = MaterialTheme.typography.titleSmall)
                    Text("Invited · no reply yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (organizer) TextButton(onClick = { vm.cancelInvite(tripId, invitedId) }) { Text("Cancel invite") }
            }
        }
        // US-10: the Organizer sees who declined. Inviting them again clears this line.
        if (organizer) {
            trip.declinedIds.forEach { declinedId ->
                val person = vm.user(declinedId) ?: return@forEach
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(person.initials)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(person.fullName, style = MaterialTheme.typography.titleSmall)
                        Text("Declined the invitation", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { vm.dismissDeclined(tripId, declinedId) }) { Text("Dismiss") }
                }
            }
        }

        // FR-5.6
        SectionHeader("Responsibilities") {
            if (organizer) TextButton(onClick = { assigning = true }) { Text("Assign") }
        }
        if (trip.responsibilities.isEmpty()) EmptyState("Nothing assigned yet.")
        trip.responsibilities.sortedBy { it.done }.forEach { task ->
            ResponsibilityRow(
                task = task,
                assignee = vm.user(task.assigneeId),
                activity = task.activityId?.let { id -> trip.activities.find { it.id == id } },
                canToggle = Permissions.canToggleResponsibility(trip, userId, task),
                canEdit = organizer,
                onToggle = { vm.toggleResponsibility(tripId, task.id) },
                onEdit = { editingTask = task },
                onDelete = { vm.deleteResponsibility(tripId, task.id) }
            )
        }
    }

    // FR-5.8
    removing?.let { person ->
        ConfirmDialog(
            title = "Remove ${person.firstName}?",
            text = "${person.fullName} will lose access to \"${trip.name}\". Their open responsibilities go back to you.",
            confirmLabel = "Remove",
            onConfirm = { vm.removeMember(tripId, person.id); removing = null },
            onDismiss = { removing = null }
        )
    }

    if (assigning || editingTask != null) {
        ResponsibilityDialog(
            trip = trip,
            people = Permissions.peopleOn(trip).mapNotNull { vm.user(it) },
            task = editingTask,
            onSave = { title, assigneeId, activityId -> vm.saveResponsibility(tripId, editingTask?.id, title, assigneeId, activityId) },
            onClose = { assigning = false; editingTask = null }
        )
    }
}

@Composable
private fun PersonRow(person: User, isMe: Boolean, role: Role, onRemove: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(person.initials)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(person.fullName + if (isMe) " (you)" else "", style = MaterialTheme.typography.titleSmall)
            Text(
                listOf(if (role == Role.ORGANIZER) "Organizer" else "Member", person.email, person.phone).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onRemove != null) TextButton(onClick = onRemove) { Text("Remove", color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun ResponsibilityRow(
    task: Responsibility, assignee: User?, activity: Activity?, canToggle: Boolean, canEdit: Boolean,
    onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (canEdit) Modifier.clickable(onClick = onEdit) else Modifier)
    ) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = task.done, onCheckedChange = if (canToggle) ({ onToggle() }) else null)
            Column(Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                val parts = listOfNotNull(
                    assignee?.fullName ?: "Unassigned",
                    if (task.done) "Done" else "Open",
                    activity?.let { "For ${it.title}, ${formatShortDate(it.date)} ${formatTime(it.startTime)}" }
                )
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canEdit) IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = "Delete ${task.title}") }
        }
    }
}

// FR-5.6: a task, optionally tied to an activity, assigned to one person on the trip.
@Composable
private fun ResponsibilityDialog(
    trip: Trip, people: List<User>, task: Responsibility?,
    onSave: (String, String?, String?) -> Map<String, String>, onClose: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf(task?.title ?: "") }
    var assigneeId by rememberSaveable { mutableStateOf(task?.assigneeId) }
    var activityId by rememberSaveable { mutableStateOf(task?.activityId) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    val activities = trip.activities.sortedWith(compareBy({ it.date }, { it.startTime }))

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (task == null) "Assign a responsibility" else "Edit responsibility") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextInput("Task (e.g. Book the rental car)", title, { title = it }, errors["title"])
                DropdownField(
                    label = "Assign to",
                    options = people,
                    selected = people.find { it.id == assigneeId },
                    optionLabel = { it.fullName },
                    onSelect = { assigneeId = it.id },
                    error = errors["assignee"]
                )
                DropdownField(
                    label = "Activity (optional)",
                    options = listOf<Activity?>(null) + activities,
                    selected = activities.find { it.id == activityId },
                    optionLabel = { it?.let { a -> "${a.title} · ${formatShortDate(a.date)}" } ?: "No activity" },
                    onSelect = { activityId = it?.id }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                errors = onSave(title, assigneeId, activityId)
                if (errors.isEmpty()) onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
