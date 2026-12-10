package ee.ut.connect.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class LoginViewModel : ViewModel() {
    private var active = true
    var authenticated by mutableStateOf(false)
        private set
    var creatingAccount by mutableStateOf(false)
        private set
    fun toggleMode() { if (!busy) { creatingAccount = !creatingAccount; error = null } }
    fun updateEmail(value: String) { email = value; error = null }
    fun updatePassword(value: String) { password = value; error = null }
    fun updateDisplayName(value: String) { displayName = value; error = null }
    fun updateUsername(value: String) { username = value.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(20); error = null }
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var displayName by mutableStateOf("")
        private set
    var username by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var verificationEmail by mutableStateOf(auth.currentUser?.takeUnless { it.isEmailVerified }?.email)
        private set
    var verificationNotice by mutableStateOf<String?>(null)
        private set

    var resettingPassword by mutableStateOf(false)
        private set
    var resetNotice by mutableStateOf<String?>(null)
        private set

    fun showPasswordReset(show: Boolean) {
        if (busy) return
        resettingPassword = show
        resetNotice = null
        error = null
    }

    fun sendPasswordReset() {
        if (busy) return
        val address = email.trim()
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            error = "Enter a valid email address."
            return
        }
        busy = true
        error = null
        resetNotice = null
        auth.sendPasswordResetEmail(address).addOnCompleteListener { result ->
            if (!active) return@addOnCompleteListener
            busy = false
            if (result.isSuccessful || result.exception is com.google.firebase.auth.FirebaseAuthInvalidUserException) {
                resetNotice = "If an account exists for this email, you’ll receive a reset link."
            } else {
                error = "Could not request a reset link. Check your connection and try again."
            }
        }
    }

    fun resendVerification() {
        val user = auth.currentUser ?: return
        if (!busy) sendVerification(user)
    }

    fun checkVerification() {
        val user = auth.currentUser ?: return
        if (busy) return
        busy = true
        error = null
        verificationNotice = null
        user.reload().addOnCompleteListener { result ->
            if (!active) return@addOnCompleteListener
            busy = false
            val refreshedUser = auth.currentUser
            when {
                !result.isSuccessful -> error = "Could not check verification. Check your connection and try again."
                refreshedUser == null || refreshedUser.uid != user.uid -> backToSignIn()
                refreshedUser.isEmailVerified -> {
                    busy = true
                    loadProfile(refreshedUser, name = "", handle = "", createAccount = false)
                }
                else -> error = "Your email is still unverified. Open the link in your inbox, then try again."
            }
        }
    }

    fun backToSignIn() {
        if (busy) return
        auth.signOut()
        verificationEmail = null
        verificationNotice = null
        creatingAccount = false
        password = ""
        error = null
    }

    private fun sendVerification(user: FirebaseUser) {
        busy = true
        error = null
        verificationNotice = null
        user.sendEmailVerification().addOnCompleteListener { result ->
            if (!active) return@addOnCompleteListener
            busy = false
            if (result.isSuccessful) {
                verificationNotice = "Verification email sent. Check your spam folder if it doesn’t arrive."
            } else {
                error = result.exception?.localizedMessage ?: "Could not send the verification email. Try again."
            }
        }
    }

    private fun finishSignIn(user: FirebaseUser, createAccount: Boolean) {
        busy = false
        password = ""
        if (user.isEmailVerified) {
            verificationEmail = null
            authenticated = true
        } else {
            verificationEmail = user.email.orEmpty()
            if (createAccount) sendVerification(user)
        }
    }

    fun submit(createAccount: Boolean) {
        if (busy || authenticated) return
        val address = email.trim()
        val name = displayName.trim()
        val handle = username.trim().removePrefix("@").lowercase()
        if (address.isBlank() || password.isBlank()) {
            error = "Enter an email and password."
            return
        }
        if (createAccount && (name.length !in 2..40 || name.contains('\n'))) {
            error = "Enter a display name of 2 to 40 characters."
            return
        }
        if (createAccount && (handle.length !in 3..20 || !handle.matches(Regex("[a-z0-9_]+")))) {
            error = "Choose a username with 3–20 letters, numbers, or underscores."
            return
        }
        busy = true
        error = null
        authenticate(address, name, handle, createAccount)
    }

    private fun authenticate(address: String, name: String, handle: String, createAccount: Boolean) {
        val task = if (createAccount) auth.createUserWithEmailAndPassword(address, password)
        else auth.signInWithEmailAndPassword(address, password)
        task.addOnCompleteListener { result ->
            if (!active) return@addOnCompleteListener
            val user = if (result.isSuccessful) result.result?.user else null
            if (!result.isSuccessful || user == null) {
                busy = false
                error = result.exception?.localizedMessage ?: "Authentication failed. Please try again."
            } else {
                loadProfile(user, name, handle, createAccount)
            }
        }
    }

    private fun loadProfile(user: FirebaseUser, name: String, handle: String, createAccount: Boolean) {
        val profile = firestore.collection("users").document(user.uid)
        profile.get().addOnSuccessListener { existing ->
            if (!active) return@addOnSuccessListener
            if (existing.exists()) {
                finishSignIn(user, createAccount)
            } else {
                // Accounts made before profiles existed receive a private, neutral fallback name.
                val profileName = if (createAccount) name else "User ${user.uid.take(6)}"
                val profileData = mutableMapOf<String, Any>(
                    "displayName" to profileName,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                if (createAccount) {
                    profileData["username"] = handle
                    profileData["allowRequests"] = true
                }
                val saveTask = if (createAccount) {
                    val usernameRef = firestore.collection("usernames").document(handle)
                    firestore.runTransaction { transaction ->
                        val reservation = transaction.get(usernameRef)
                        require(!reservation.exists()) { "That username was just claimed. Sign in and choose another in Profile." }
                        transaction.set(usernameRef, mapOf("uid" to user.uid))
                        transaction.set(profile, profileData)
                        null
                    }
                } else profile.set(profileData)
                saveTask.addOnSuccessListener profileSaved@ {
                    if (!active) return@profileSaved
                    finishSignIn(user, createAccount)
                }.addOnFailureListener { exception ->
                    if (!active) return@addOnFailureListener
                    auth.signOut()
                    verificationEmail = null
                    busy = false
                    password = ""
                    if (createAccount && exception.hasUsernameTakenMessage()) {
                        creatingAccount = false
                        displayName = ""
                        username = ""
                        error = "That username is already taken. Your account was created. Sign in with this email, then choose a different username in Profile."
                    } else {
                        error = exception.localizedMessage ?: "Could not save your profile. Try signing in again."
                    }
                }
            }
        }.addOnFailureListener { exception ->
            if (!active) return@addOnFailureListener
            auth.signOut()
            verificationEmail = null
            busy = false
            error = exception.localizedMessage ?: "Could not load your profile. Try again."
        }
    }

    override fun onCleared() {
        active = false
        password = ""
        super.onCleared()
    }

    private fun Throwable.hasUsernameTakenMessage(): Boolean {
        var current: Throwable? = this
        while (current != null) {
            if (current.message?.contains(USERNAME_TAKEN_MARKER) == true) return true
            current = current.cause
        }
        return false
    }

    private companion object {
        const val USERNAME_TAKEN_MARKER = "That username was just claimed"
    }
}
