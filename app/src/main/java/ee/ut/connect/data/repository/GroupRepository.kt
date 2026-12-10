package ee.ut.connect.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import ee.ut.connect.data.model.ChatMessage

data class ConnectGroup(val id: String, val name: String, val memberIds: List<String>, val createdBy: String, val unreadCount: Int = 0)

class GroupRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : LiveChatRepository {
    private val unreadRepository = UnreadRepository(auth, firestore)

    fun observeGroups(onResult: (Result<List<ConnectGroup>>) -> Unit): ListenerRegistration {
        val uid = auth.currentUser?.uid ?: return EmptyGroupListener.also {
            onResult(Result.failure(IllegalStateException("Sign in to see groups")))
        }
        return firestore.collection("groups").whereArrayContains("memberIds", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) onResult(Result.failure(error))
                else onResult(Result.success(snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val members = (doc.get("memberIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    ConnectGroup(doc.id, name, members, doc.getString("createdBy").orEmpty())
                }.sortedBy { it.name.lowercase() }))
            }
    }

    fun createGroup(name: String, callback: (Result<Unit>) -> Unit) {
        val uid = auth.currentUser?.uid ?: return callback(Result.failure(IllegalStateException("Sign in first")))
        val title = name.trim()
        if (title.length !in 2..60) return callback(Result.failure(IllegalArgumentException("Group name must be 2–60 characters.")))
        firestore.collection("groups").add(mapOf(
            "name" to title, "memberIds" to listOf(uid), "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
        )).addOnSuccessListener { callback(Result.success(Unit)) }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun addMember(groupId: String, personId: String, callback: (Result<Unit>) -> Unit) {
        if (personId == auth.currentUser?.uid) return callback(Result.failure(IllegalArgumentException("You are already in this group.")))
        firestore.collection("groups").document(groupId).update("memberIds", FieldValue.arrayUnion(personId))
            .addOnSuccessListener { callback(Result.success(Unit)) }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun observeGroup(groupId: String, callback: (Result<ConnectGroup>) -> Unit): ListenerRegistration =
        firestore.collection("groups").document(groupId).addSnapshotListener { group, error ->
            if (error != null || group == null || !group.exists()) {
                callback(Result.failure(error ?: IllegalStateException("Group unavailable")))
            } else {
                val members = (group.get("memberIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
                callback(Result.success(ConnectGroup(group.id, group.getString("name").orEmpty(),
                    members, group.getString("createdBy").orEmpty())))
            }
        }

    fun observeMemberProfiles(memberIds: List<String>, callback: (Map<String, String>) -> Unit): ListenerRegistration =
        firestore.collection("users").whereIn(com.google.firebase.firestore.FieldPath.documentId(), memberIds)
            .addSnapshotListener { snapshot, _ ->
                callback(snapshot?.documents.orEmpty().associate { profile ->
                    val name = profile.getString("displayName") ?: "Member"
                    val username = profile.getString("username")
                    profile.id to if (username.isNullOrBlank()) name else "$name (@$username)"
                })
            }

    fun addMemberByUsername(groupId: String, username: String, callback: (Result<Unit>) -> Unit) {
        val handle = username.trim().removePrefix("@").lowercase()
        if (!handle.matches(Regex("[a-z0-9_]{3,20}"))) {
            return callback(Result.failure(IllegalArgumentException("Enter a valid username.")))
        }
        firestore.collection("usernames").document(handle).get()
            .addOnSuccessListener { reservation ->
                val uid = reservation.getString("uid")
                if (uid == null) callback(Result.failure(IllegalArgumentException("Username not found.")))
                else addMember(groupId, uid, callback)
            }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun removeMember(groupId: String, personId: String, callback: (Result<Unit>) -> Unit) {
        firestore.collection("groups").document(groupId).update("memberIds", FieldValue.arrayRemove(personId))
            .addOnSuccessListener { callback(Result.success(Unit)) }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    override fun open(otherId: String, callback: (Result<String>) -> Unit) {
        if (auth.currentUser == null) callback(Result.failure(IllegalStateException("Sign in first")))
        else callback(Result.success(otherId))
    }

    override fun observe(chatId: String, callback: (Result<ChatSnapshot>) -> Unit): ListenerRegistration =
        messages(chatId).orderBy("createdAt").addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) callback(Result.failure(error))
            else if (snapshot != null) callback(Result.success(ChatSnapshot(snapshot.documents.mapNotNull { it.toChatMessage() }, snapshot.metadata.isFromCache)))
        }

    override fun markRead(chatId: String) {
        unreadRepository.markGroupRead(chatId)
    }

    override fun send(chatId: String, text: String, callback: (Result<Unit>) -> Unit) {
        val body = text.trim()
        if (body.length !in 1..2000) {
            return callback(Result.failure(IllegalArgumentException("Message must be 1–2000 characters.")))
        }
        // Keep text messages readable by older versions of Connect.
        addMessage(chatId, mapOf("text" to body), callback)
    }

    override fun sendPhoto(chatId: String, jpeg: ByteArray, caption: String, callback: (Result<Unit>) -> Unit) {
        if (jpeg.size !in 1..200_000 || caption.length > 2000) {
            return callback(Result.failure(IllegalArgumentException("Photo must be 1–200 KB.")))
        }
        addMessage(chatId, mapOf("type" to "image", "imageBytes" to Blob.fromBytes(jpeg), "text" to caption), callback)
    }

    override fun sendDocument(chatId: String, name: String, mimeType: String, bytes: ByteArray,
                              caption: String, callback: (Result<Unit>) -> Unit) {
        if (name.isBlank() || name.length > 120 || mimeType.length !in 1..100 ||
            bytes.size !in 1..200_000 || caption.length > 2000) {
            return callback(Result.failure(IllegalArgumentException("Document must be 1–200 KB; name and caption must be short.")))
        }
        addMessage(chatId, mapOf(
            "type" to "document",
            "documentName" to name,
            "documentMimeType" to mimeType,
            "documentBytes" to Blob.fromBytes(bytes),
            "text" to caption,
        ), callback)
    }

    override fun sendLocation(chatId: String, latitude: Double, longitude: Double, callback: (Result<Unit>) -> Unit) {
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            return callback(Result.failure(IllegalArgumentException("Location is unavailable.")))
        }
        addMessage(chatId, mapOf("type" to "location", "latitude" to latitude, "longitude" to longitude), callback)
    }

    private fun messages(chatId: String) =
        firestore.collection("groups").document(chatId).collection("messages")

    private fun addMessage(chatId: String, content: Map<String, Any>, callback: (Result<Unit>) -> Unit) {
        val uid = auth.currentUser?.uid ?: return callback(Result.failure(IllegalStateException("Sign in first")))
        firestore.collection("users").document(uid).get().addOnSuccessListener { profile ->
            val name = profile.getString("displayName")
            if (name == null) {
                callback(Result.failure(IllegalStateException("Profile unavailable")))
                return@addOnSuccessListener
            }
            messages(chatId).add(content + mapOf(
                "senderId" to uid,
                "senderName" to name,
                "createdAt" to FieldValue.serverTimestamp(),
            )).addOnSuccessListener { callback(Result.success(Unit)) }
                .addOnFailureListener { callback(Result.failure(it)) }
        }.addOnFailureListener { callback(Result.failure(it)) }
    }

    private object EmptyGroupListener : ListenerRegistration { override fun remove() = Unit }
}
