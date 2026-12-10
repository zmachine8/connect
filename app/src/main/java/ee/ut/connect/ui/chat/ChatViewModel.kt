package ee.ut.connect.ui.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.FirebaseFirestoreException
import ee.ut.connect.data.model.ChatMessage
import ee.ut.connect.data.repository.LiveChatRepository

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    val loading: Boolean = true,
    val sending: Boolean = false,
    val uploading: Boolean = false,
    val error: String? = null,
    val loadError: String? = null,
    val fromCache: Boolean = false,
    val ready: Boolean = false,
    val locating: Boolean = false,
)

class ChatViewModel(private val otherId: String, private val repository: LiveChatRepository, private val savedState: SavedStateHandle) : ViewModel() {
    var uiState by mutableStateOf(ChatUiState(draft = savedState.get<String>("draft") ?: ""))
        private set
    private var chatId: String? = null
    private var listener: ListenerRegistration? = null
    private var active = true

    private var loadGeneration = 0

    init { retry() }

    fun retry() {
        listener?.remove()
        val generation = ++loadGeneration
        uiState = uiState.copy(loading = true, ready = false, loadError = null)
        repository.open(otherId) { result ->
            if (!active || generation != loadGeneration) return@open
            result.fold(onSuccess = { id ->
                chatId = id
                listener = repository.observe(id) { messages ->
                    if (!active || generation != loadGeneration) return@observe
                    uiState = messages.fold(
                        onSuccess = { snapshot ->
                            if (!snapshot.fromCache) repository.markRead(id)
                            uiState.copy(messages = snapshot.messages, loading = false,
                                ready = true, fromCache = snapshot.fromCache, loadError = null)
                        },
                        onFailure = { error ->
                            val accessDenied = error is FirebaseFirestoreException &&
                                error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                            uiState.copy(
                                messages = if (accessDenied) emptyList() else uiState.messages,
                                loading = false,
                                ready = false,
                                loadError = chatError(error, "Could not load this chat."),
                            )
                        },
                    )
                }
            }, onFailure = {
                uiState = uiState.copy(loading = false, ready = false, loadError = chatError(it, "Could not load this chat."))
            })
        }
    }

    fun updateDraft(value: String) { uiState = uiState.copy(draft = value); savedState["draft"] = value }

    fun send() {
        val id = chatId ?: return
        val text = uiState.draft.trim()
        if (text.isEmpty() || !uiState.ready || uiState.sending || uiState.uploading || uiState.locating) return
        val draft = uiState.draft
        updateDraft("")
        uiState = uiState.copy(sending = true, error = null)
        repository.send(id, text) { result ->
            if (!active) return@send
            if (result.isFailure && uiState.draft.isEmpty()) updateDraft(draft)
            uiState = uiState.copy(sending = false,
                error = result.exceptionOrNull()?.let { chatError(it, "Could not send. Try again.") })
        }
    }

    fun sendPhoto(jpeg: ByteArray, onComplete: (Boolean) -> Unit) {
        val id = chatId ?: return
        if (!uiState.ready || uiState.uploading || uiState.sending || uiState.locating) return
        val caption = uiState.draft.trim()
        uiState = uiState.copy(uploading = true, error = null)
        repository.sendPhoto(id, jpeg, caption) { result ->
            if (!active) return@sendPhoto
            uiState = uiState.copy(uploading = false,
                draft = if (result.isSuccess && uiState.draft.trim() == caption) "" else uiState.draft,
                error = result.exceptionOrNull()?.let { chatError(it, "Could not send. Try again.") })
            savedState["draft"] = uiState.draft
            onComplete(result.isSuccess)
        }
    }

    fun sendDocument(name: String, mimeType: String, bytes: ByteArray, onComplete: (Boolean) -> Unit) {
        val id = chatId ?: return
        if (!uiState.ready || uiState.uploading || uiState.sending || uiState.locating) return
        val caption = uiState.draft.trim()
        uiState = uiState.copy(uploading = true, error = null)
        repository.sendDocument(id, name, mimeType, bytes, caption) { result ->
            if (!active) return@sendDocument
            uiState = uiState.copy(uploading = false,
                draft = if (result.isSuccess && uiState.draft.trim() == caption) "" else uiState.draft,
                error = result.exceptionOrNull()?.let { chatError(it, "Could not send. Try again.") })
            savedState["draft"] = uiState.draft
            onComplete(result.isSuccess)
        }
    }

    fun sendLocation(latitude: Double, longitude: Double) {
        val id = chatId ?: return
        if (!uiState.ready || uiState.uploading || uiState.sending || uiState.locating) return
        uiState = uiState.copy(sending = true, error = null)
        repository.sendLocation(id, latitude, longitude) { result ->
            if (!active) return@sendLocation
            uiState = uiState.copy(sending = false, error = result.exceptionOrNull()?.let { chatError(it, "Could not send. Try again.") })
        }
    }

    fun setLocating(value: Boolean) {
        uiState = uiState.copy(locating = value, error = if (value) null else uiState.error)
    }

    private fun chatError(error: Throwable, fallback: String): String {
        if (error !is FirebaseFirestoreException) return fallback
        return when (error.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Chat is unavailable. Check your internet connection and try again."
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> "You no longer have access to this chat."
            else -> fallback
        }
    }

    fun showError(message: String) { uiState = uiState.copy(error = message) }


    override fun onCleared() {
        active = false
        listener?.remove()
        super.onCleared()
    }
}
