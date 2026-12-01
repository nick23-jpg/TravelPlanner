package com.travelplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import com.travelplanner.ui.AuthViewModel
import com.travelplanner.ui.components.DropdownField
import com.travelplanner.ui.components.FormScaffold
import com.travelplanner.ui.components.TripPhoto
import com.travelplanner.ui.components.errorText

// ---------- FR-8.2: Sign in ----------

@Composable
fun SignInScreen(auth: AuthViewModel, onSignedIn: () -> Unit, onCreateAccount: () -> Unit, onForgotPassword: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            TripPhoto("bali", Modifier.fillMaxSize())
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
            )
            Column(Modifier.align(Alignment.BottomStart).padding(24.dp)) {
                Text("Every trip, one place.", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text("Itineraries, budgets and bookings for you and your group. Fully offline.", color = Color.White, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Welcome back", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError = error != null, modifier = Modifier.fillMaxWidth()
            )
            PasswordField("Password", password, { password = it }, error)
            TextButton(onClick = onForgotPassword, modifier = Modifier.align(Alignment.End)) { Text("Forgot password?") }
            Button(
                onClick = {
                    error = auth.signIn(email, password)
                    if (error == null) onSignedIn()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Sign in") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("New here?", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onCreateAccount) { Text("Create an account") }
            }
        }
    }
}

// ---------- FR-8.1: Create account (and choose the security question for FR-8.3) ----------

@Composable
fun SignUpScreen(auth: AuthViewModel, onBack: () -> Unit, onCreated: () -> Unit) {
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var question by rememberSaveable { mutableStateOf("") }
    var answer by rememberSaveable { mutableStateOf("") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }

    FormScaffold(title = "Create account", onBack = onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextInput("First name", firstName, { firstName = it }, errors["firstName"], Modifier.weight(1f))
            TextInput("Last name", lastName, { lastName = it }, errors["lastName"], Modifier.weight(1f))
        }
        TextInput("Email", email, { email = it }, errors["email"], keyboard = KeyboardType.Email)
        TextInput("Phone (optional)", phone, { phone = it }, errors["phone"], keyboard = KeyboardType.Phone)
        PasswordField("Password", password, { password = it }, errors["password"] ?: "At least 8 characters, with a letter and a number", isError = errors.containsKey("password"))
        PasswordField("Confirm password", confirm, { confirm = it }, errors["confirm"])
        Text("For resetting your password", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
        DropdownField(
            label = "Security question",
            options = AuthViewModel.SECURITY_QUESTIONS,
            selected = question.ifEmpty { null },
            optionLabel = { it },
            onSelect = { question = it },
            error = errors["question"]
        )
        TextInput("Answer", answer, { answer = it }, errors["answer"])
        Button(
            onClick = {
                errors = auth.signUp(firstName, lastName, email, phone, password, confirm, question, answer)
                if (errors.isEmpty()) onCreated()
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) { Text("Create account") }
    }
}

// ---------- FR-8.3: Reset password with the security question ----------

@Composable
fun ResetPasswordScreen(auth: AuthViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var question by rememberSaveable { mutableStateOf<String?>(null) }
    var answer by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var done by remember { mutableStateOf(false) }

    FormScaffold(title = "Reset password", onBack = onBack) {
        if (done) {
            Text("Your password has been changed. Sign in with your new password.")
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Back to sign in") }
            return@FormScaffold
        }
        TextInput("Email", email, { email = it; question = null }, errors["email"], keyboard = KeyboardType.Email)
        val q = question
        if (q == null) {
            Button(
                onClick = {
                    question = auth.securityQuestionFor(email)
                    errors = if (question == null) mapOf("email" to "No account uses this email") else emptyMap()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Continue") }
        } else {
            Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            TextInput("Your answer", answer, { answer = it }, errors["answer"])
            PasswordField("New password", password, { password = it }, errors["password"])
            PasswordField("Confirm new password", confirm, { confirm = it }, errors["confirm"])
            Button(
                onClick = {
                    errors = auth.resetPassword(email, answer, password, confirm)
                    done = errors.isEmpty()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Change password") }
        }
    }
}

// ---------- Shared fields ----------
// TextInput shows the error in red under the field; when there is no error it shows the helper text.

@Composable
fun TextInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    helper: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        isError = error != null,
        supportingText = errorText(error ?: helper),
        modifier = modifier
    )
}

// helper is shown under the field; isError decides whether it is shown in red.
@Composable
fun PasswordField(label: String, value: String, onValueChange: (String) -> Unit, helper: String?, isError: Boolean = helper != null) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password"
                )
            }
        },
        isError = isError,
        supportingText = errorText(helper),
        modifier = Modifier.fillMaxWidth()
    )
}
