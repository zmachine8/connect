package ee.ut.connect.ui.chat

import androidx.lifecycle.SavedStateHandle
import com.google.firebase.firestore.ListenerRegistration
import ee.ut.connect.data.model.ChatMessage
import ee.ut.connect.data.repository.ChatSnapshot
import ee.ut.connect.data.repository.LiveChatRepository
import org.junit.Assert.*
import org.junit.Test

class ChatViewModelTest {
    @Test
    fun retryReplacesFailedListenerAndLoadsEmptyChat() {
        val repository = ControlledChat()
        val model = ChatViewModel("chat", repository, SavedStateHandle())
        assertTrue(model.uiState.loading)
        repository.snapshot(Result.failure(IllegalStateException("test failure")))
        assertNotNull(model.uiState.loadError)
        assertFalse(model.uiState.ready)

        model.retry()
        assertTrue(model.uiState.loading)
        assertEquals(1, repository.removedListeners)
        repository.snapshot(Result.success(ChatSnapshot(emptyList(), fromCache = false)))
        assertTrue(model.uiState.ready)
        assertFalse(model.uiState.loading)
        assertNull(model.uiState.loadError)
        assertTrue(model.uiState.messages.isEmpty())
    }

    @Test
    fun secondSendIsIgnoredAndQueuedMessageBecomesAcknowledged() {
        val repository = ControlledChat()
        val model = ChatViewModel("chat", repository, SavedStateHandle())
        repository.snapshot(Result.success(ChatSnapshot(emptyList(), fromCache = true)))
        model.updateDraft("First")
        model.send()
        model.updateDraft("Second")
        model.send()
        assertEquals(listOf("First"), repository.sends)

        val message = ChatMessage("message", "sender", "First", pending = true)
        repository.snapshot(Result.success(ChatSnapshot(listOf(message), fromCache = true)))
        assertTrue(model.uiState.messages.single().pending)
        repository.snapshot(Result.success(ChatSnapshot(listOf(message.copy(pending = false)), fromCache = false)))
        repository.sendResult(Result.success(Unit))
        assertFalse(model.uiState.messages.single().pending)
        assertFalse(model.uiState.sending)
        assertEquals("Second", model.uiState.draft)
    }

    private class ControlledChat : LiveChatRepository {
        lateinit var snapshot: (Result<ChatSnapshot>) -> Unit
        lateinit var sendResult: (Result<Unit>) -> Unit
        val sends = mutableListOf<String>()
        var removedListeners = 0

        override fun open(otherId: String, callback: (Result<String>) -> Unit) =
            callback(Result.success(otherId))

        override fun observe(chatId: String, callback: (Result<ChatSnapshot>) -> Unit): ListenerRegistration {
            snapshot = callback
            return ListenerRegistration { removedListeners++ }
        }

        override fun send(chatId: String, text: String, callback: (Result<Unit>) -> Unit) {
            sends += text
            sendResult = callback
        }

        override fun markRead(chatId: String) = Unit
        override fun sendPhoto(chatId: String, jpeg: ByteArray, caption: String, callback: (Result<Unit>) -> Unit) =
            error("Unexpected photo")
        override fun sendDocument(chatId: String, name: String, mimeType: String, bytes: ByteArray,
                                  caption: String, callback: (Result<Unit>) -> Unit) = error("Unexpected document")
        override fun sendLocation(chatId: String, latitude: Double, longitude: Double,
                                  callback: (Result<Unit>) -> Unit) = error("Unexpected location")
    }
}
