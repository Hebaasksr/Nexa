package com.nexa.app.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.nexa.app.data.model.ChatMessage
import com.nexa.app.data.model.Collections
import com.nexa.app.data.model.Notification
import com.nexa.app.data.model.ProjectFile
import com.nexa.app.data.model.toChatMessage
import com.nexa.app.data.model.toNotification
import com.nexa.app.data.model.toProjectFile
import kotlinx.coroutines.flow.Flow

/**
 * Project files: metadata in Firestore (projectFiles), content in Cloud Storage at
 * projects/{projectId}/files/{fileId} (M3A section 6, FileRepository).
 */
class FileRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
) {
    private val files get() = db.collection(Collections.PROJECT_FILES)

    fun filesForProjects(projectIds: Collection<String>): Flow<List<ProjectFile>> = perProject(projectIds) { id ->
        files.whereEqualTo("projectId", id).observe("files") { it.toProjectFile() }
    }

    /** Uploads the file to Storage, then saves its metadata. Returns the saved metadata. */
    suspend fun uploadFile(projectId: String, uploaderId: String, uri: Uri, resolver: ContentResolver): ProjectFile {
        var name = "File"
        var size = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                name = cursor.getString(0) ?: name
                if (!cursor.isNull(1)) size = cursor.getLong(1)
            }
        }
        val doc = files.document()
        val ref = storage.reference.child("projects/$projectId/files/${doc.id}")
        ref.putFile(uri).await()
        val url = ref.downloadUrl.await().toString()
        val file = ProjectFile(
            fileId = doc.id,
            projectId = projectId,
            uploadedById = uploaderId,
            fileName = name,
            storageUrl = url,
            sizeBytes = size,
            contentType = resolver.getType(uri),
        )
        doc.set(file.toMap()).await()
        return file
    }

    suspend fun deleteFile(file: ProjectFile) {
        runCatching { storage.reference.child("projects/${file.projectId}/files/${file.fileId}").delete().await() }
        files.document(file.fileId).delete().await()
    }
}

/** Project chat (M3A section 6, ChatRepository). Messages are sorted by sentAt on the device. */
class ChatRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val messages get() = db.collection(Collections.CHAT_MESSAGES)

    fun messagesForProjects(projectIds: Collection<String>): Flow<List<ChatMessage>> = perProject(projectIds) { id ->
        messages.whereEqualTo("projectId", id).observe("messages") { it.toChatMessage() }
    }

    fun sendMessage(projectId: String, senderId: String, body: String, attachmentFileId: String?) {
        val ref = messages.document()
        val message = ChatMessage(
            messageId = ref.id,
            projectId = projectId,
            senderId = senderId,
            attachmentFileId = attachmentFileId,
            body = body.trim(),
        )
        ref.set(message.toMap()).addOnFailureListener { DataErrors.report("Sending the message", it) }
    }
}

/** In-app notifications (M3A section 6, NotificationRepository). */
class NotificationRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val notifications get() = db.collection(Collections.NOTIFICATIONS)

    fun forUser(userId: String): Flow<List<Notification>> =
        notifications.whereEqualTo("userId", userId).observe("notifications") { it.toNotification() }

    /** Sends a notification to another member (assignment, comment, mention). */
    fun notify(userId: String, projectId: String, title: String, body: String) {
        val ref = notifications.document()
        ref.set(Notification(ref.id, userId, projectId, title, body).toMap())
            .addOnFailureListener { DataErrors.report("Sending a notification", it) }
    }

    fun markRead(notificationIds: Collection<String>) {
        if (notificationIds.isEmpty()) return
        notificationIds.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.update(notifications.document(it), "isRead", true) }
            batch.commit().addOnFailureListener { DataErrors.report("Marking notifications as read", it) }
        }
    }
}
