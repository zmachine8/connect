package ee.ut.connect.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ee.ut.connect.R

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.TextButton
import ee.ut.connect.ui.theme.ConnectDivider
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import ee.ut.connect.ui.theme.ConnectButton
import ee.ut.connect.ui.theme.connectFieldColors
import ee.ut.connect.ui.theme.AdaptiveContent
import ee.ut.connect.ui.theme.ConnectBackdrop
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun LoginRoute(onAuthenticated: () -> Unit) {
    val viewModel: LoginViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    androidx.compose.runtime.LaunchedEffect(viewModel.authenticated) {
        if (viewModel.authenticated) onAuthenticated()
    }

    val verificationEmail = viewModel.verificationEmail
    if (verificationEmail != null) {
        VerificationScreen(verificationEmail, viewModel)
        return
    }

    if (viewModel.resettingPassword) {
        PasswordResetScreen(viewModel)
        return
    }

    LoginScreen(
        creatingAccount = viewModel.creatingAccount,
        onToggleMode = viewModel::toggleMode,
        email = viewModel.email,
        password = viewModel.password,
        displayName = viewModel.displayName,
        username = viewModel.username,
        busy = viewModel.busy,
        error = viewModel.error,
        onEmailChanged = viewModel::updateEmail,
        onPasswordChanged = viewModel::updatePassword,
        onDisplayNameChanged = viewModel::updateDisplayName,
        onUsernameChanged = viewModel::updateUsername,
        onSignIn = { viewModel.submit(false) },
        onCreateAccount = { viewModel.submit(true) },
        onForgotPassword = { viewModel.showPasswordReset(true) },
    )
}

@Composable
private fun PasswordResetScreen(viewModel: LoginViewModel) {
    androidx.activity.compose.BackHandler(enabled = !viewModel.busy) { viewModel.showPasswordReset(false) }
    ConnectBackdrop(login = true) {
        AdaptiveContent(Modifier) { compact ->
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 480.dp)
                    .fillMaxWidth().verticalScroll(rememberScrollState()).padding(if (compact) 16.dp else 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ConnectWordmark(compact)
                Text("Reset password", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = viewModel.email,
                    onValueChange = viewModel::updateEmail,
                    label = { Text("Email") },
                    singleLine = true,
                    enabled = !viewModel.busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = connectFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                viewModel.resetNotice?.let { Text(it) }
                viewModel.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (viewModel.busy) CircularProgressIndicator()
                ConnectButton(
                    onClick = viewModel::sendPasswordReset,
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Send reset link") }
                TextButton(onClick = { viewModel.showPasswordReset(false) }, enabled = !viewModel.busy) {
                    Text("Back to sign in")
                }
            }
        }
    }
}

@Composable
private fun VerificationScreen(email: String, viewModel: LoginViewModel) {
    ConnectBackdrop(login = true) {
        AdaptiveContent(Modifier) { compact ->
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 480.dp)
                    .fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ConnectWordmark(compact)
                Text("Verify your email", style = MaterialTheme.typography.headlineSmall)
                Text("Open the verification link for $email, then return to Connect.")
                viewModel.verificationNotice?.let { Text(it) }
                viewModel.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (viewModel.busy) CircularProgressIndicator()
                ConnectButton(
                    onClick = viewModel::checkVerification,
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Check verification") }
                OutlinedButton(
                    onClick = viewModel::resendVerification,
                    enabled = !viewModel.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Send verification email") }
                TextButton(onClick = viewModel::backToSignIn, enabled = !viewModel.busy) {
                    Text("Back to sign in")
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    creatingAccount: Boolean,
    onToggleMode: () -> Unit,
    email: String,
    password: String,
    displayName: String,
    username: String,
    busy: Boolean,
    error: String?,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onDisplayNameChanged: (String) -> Unit,
    onUsernameChanged: (String) -> Unit,
    onSignIn: () -> Unit,
    onCreateAccount: () -> Unit,
    onForgotPassword: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    androidx.activity.compose.BackHandler(enabled = creatingAccount && !busy) {
        onToggleMode()
    }
    ConnectBackdrop(login = true) {
        AdaptiveContent(modifier) { compact ->
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 480.dp).fillMaxWidth().fillMaxHeight().verticalScroll(rememberScrollState()).padding(if (compact) 16.dp else 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                if (!compact && !creatingAccount) Spacer(Modifier.height(96.dp))
                ConnectWordmark(compact)
                Spacer(Modifier.height(if (compact) 12.dp else 24.dp))
                if (creatingAccount) OutlinedTextField(
                    colors = connectFieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    value = displayName,
                    onValueChange = onDisplayNameChanged,
                    label = { Text("Display name") },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (creatingAccount) OutlinedTextField(
                    colors = connectFieldColors(), shape = MaterialTheme.shapes.medium,
                    value = username, onValueChange = onUsernameChanged,
                    label = { Text("Username") }, singleLine = true, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                OutlinedTextField(
                    colors = connectFieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    value = email,
                    onValueChange = onEmailChanged,
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    colors = connectFieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    value = password,
                    onValueChange = onPasswordChanged,
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
                }
                if (busy) CircularProgressIndicator(modifier = Modifier.padding(top = 16.dp))
                ConnectButton(onClick = { if (creatingAccount) onCreateAccount() else onSignIn() }, enabled = !busy, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(if (creatingAccount) "Create account" else "Sign in", style = MaterialTheme.typography.labelLarge)
                }
                ConnectDivider(Modifier.padding(top = if (compact) 8.dp else 20.dp, bottom = 4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onToggleMode, enabled = !busy) {
                        Text(if (creatingAccount) "Back to sign in" else "Create account")
                    }
                    if (!creatingAccount) {
                        Text("|", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = onForgotPassword, enabled = !busy) { Text("Forgot password?") }
                    }
                }
            }
        }
    }
}


@Composable
private fun ConnectWordmark(compact: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Image(
            painter = painterResource(R.drawable.connect_mark),
            contentDescription = null,
            modifier = Modifier.size(if (compact) 44.dp else 72.dp),
        )
        Text(
            text = "Connect",
            style = (if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall).copy(
                brush = Brush.horizontalGradient(listOf(Color.White, colors.primary)),
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
            ),
        )
    }
}
