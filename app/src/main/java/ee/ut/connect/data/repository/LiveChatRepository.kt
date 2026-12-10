package ee.ut.connect.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import ee.ut.connect.data.model.ChatMessage

data class ChatSnapshot(val messages: List<ChatMessage>, val fromCache: Boolean)

interface LiveChatRepository {
    fun open(otherId: String, callback: (Result<String>) -> Unit)
    fun observe(chatId: String, callback: (Result<ChatSnapshot>) -> Unit): ListenerRegistration
    fun send(chatId: String, text: String, callback: (Result<Unit>) -> Unit)
    fun sendPhoto(chatId: String, jpeg: ByteArray, caption: String, callback: (Result<Unit>) -> Unit)
    fun sendDocument(chatId: String, name: String, mimeType: String, bytes: ByteArray,
                     caption: String, callback: (Result<Unit>) -> Unit)
    fun sendLocation(chatId: String, latitude: Double, longitude: Double,
                     callback: (Result<Unit>) -> Unit)
    fun markRead(chatId: String)
}

internal fun DocumentSnapshot.toChatMessage(): ChatMessage? {
    val senderId = getString("senderId") ?: return null
    return ChatMessage(
        id = id,
        senderId = senderId,
        text = getString("text").orEmpty(),
        imageBytes = getBlob("imageBytes")?.toBytes(),
        documentName = getString("documentName"),
        documentBytes = getBlob("documentBytes")?.toBytes(),
        documentMimeType = getString("documentMimeType"),
        latitude = getDouble("latitude"),
        longitude = getDouble("longitude"),
        senderName = getString("senderName"),
        pending = metadata.hasPendingWrites(),
    )
}
