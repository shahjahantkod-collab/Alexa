package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.domain.model.AlexaNote
import com.example.domain.model.AlexaReminder
import com.example.domain.model.AlexaTask
import com.example.domain.model.AutomationRoutine
import com.example.domain.model.ChatMessage
import com.example.domain.model.CustomVoiceResponse
import com.example.domain.model.SmartDevice
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AlexaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>,
        descending: Boolean = true
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/$collectionName"
        val direction = if (descending) Query.Direction.DESCENDING else Query.Direction.ASCENDING
        emitAll(
            userDoc(uid).collection(collectionName)
                .orderBy("createdAt", direction)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(userId: String): Flow<List<ChatMessage>> =
        observeSubcollection(userId, "messages", ChatMessage::class.java, descending = false)

    fun observeTasks(userId: String): Flow<List<AlexaTask>> =
        observeSubcollection(userId, "tasks", AlexaTask::class.java)

    fun observeReminders(userId: String): Flow<List<AlexaReminder>> =
        observeSubcollection(userId, "reminders", AlexaReminder::class.java)

    fun observeNotes(userId: String): Flow<List<AlexaNote>> =
        observeSubcollection(userId, "notes", AlexaNote::class.java)

    fun observeDevices(userId: String): Flow<List<SmartDevice>> =
        observeSubcollection(userId, "devices", SmartDevice::class.java)

    fun observeRoutines(userId: String): Flow<List<AutomationRoutine>> =
        observeSubcollection(userId, "routines", AutomationRoutine::class.java)

    fun observeCustomResponses(userId: String): Flow<List<CustomVoiceResponse>> =
        observeSubcollection(userId, "customResponses", CustomVoiceResponse::class.java)

    suspend fun addMessage(
        role: String,
        text: String,
        intentTag: String,
        language: String
    ): Result<Unit> {
        val cleanText = text.trim().take(8000)
        val cleanRole = if (role == "USER") "USER" else "ALEXA"
        val cleanIntent = intentTag.trim().ifBlank { "CHAT" }.take(64)
        val cleanLang = if (language in listOf("EN", "BN", "HI")) language else "EN"
        var path = "users/unauthenticated/messages"
        return try {
            require(cleanText.isNotEmpty()) { "Message text cannot be empty." }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("messages").document()
            path = ref.path
            ref.set(
                mapOf(
                    "role" to cleanRole,
                    "text" to cleanText,
                    "intentTag" to cleanIntent,
                    "language" to cleanLang,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(messageId: String): Result<Unit> =
        deleteDoc("messages", messageId)

    suspend fun clearMessages(messageIds: List<String>): Result<Unit> {
        var path = "users/unauthenticated/messages"
        return try {
            val uid = requireUserId()
            path = "users/$uid/messages"
            val batch = db.batch()
            messageIds.take(400).forEach { id ->
                if (id.isNotBlank()) {
                    batch.delete(userDoc(uid).collection("messages").document(id))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addTask(title: String, priority: String = "MEDIUM"): Result<Unit> {
        val cleanTitle = title.trim().take(200)
        val cleanPriority = if (priority in listOf("LOW", "MEDIUM", "HIGH")) priority else "MEDIUM"
        var path = "users/unauthenticated/tasks"
        return try {
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty." }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document()
            path = ref.path
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "completed" to false,
                    "priority" to cleanPriority,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTask(taskId: String, completed: Boolean): Result<Unit> =
        updateDoc(
            "tasks",
            taskId,
            mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
        )

    suspend fun deleteTask(taskId: String): Result<Unit> =
        deleteDoc("tasks", taskId)

    suspend fun addReminder(title: String, timeLabel: String): Result<Unit> {
        val cleanTitle = title.trim().take(200)
        val cleanTime = timeLabel.trim().ifBlank { "09:00 AM" }.take(64)
        var path = "users/unauthenticated/reminders"
        return try {
            require(cleanTitle.isNotEmpty()) { "Reminder title cannot be empty." }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document()
            path = ref.path
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "timeLabel" to cleanTime,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminder(reminderId: String, active: Boolean): Result<Unit> =
        updateDoc(
            "reminders",
            reminderId,
            mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
        )

    suspend fun deleteReminder(reminderId: String): Result<Unit> =
        deleteDoc("reminders", reminderId)

    suspend fun addNote(title: String, content: String): Result<Unit> {
        val cleanTitle = title.trim().ifBlank { "Voice Note" }.take(160)
        val cleanContent = content.trim().take(5000)
        var path = "users/unauthenticated/notes"
        return try {
            require(cleanTitle.isNotEmpty()) { "Note title cannot be empty." }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("notes").document()
            path = ref.path
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> =
        deleteDoc("notes", noteId)

    suspend fun addDevice(
        name: String,
        deviceType: String,
        protocol: String,
        room: String
    ): Result<Unit> {
        val cleanName = name.trim().take(80)
        val cleanType = if (deviceType in listOf("LIGHT", "PLUG", "FAN", "AC", "TV")) deviceType else "LIGHT"
        val cleanProto = if (protocol in listOf("WIFI", "MATTER")) protocol else "WIFI"
        val cleanRoom = room.trim().ifBlank { "Living Room" }.take(64)
        var path = "users/unauthenticated/devices"
        return try {
            require(cleanName.isNotEmpty()) { "Device name cannot be empty." }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("devices").document()
            path = ref.path
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "deviceType" to cleanType,
                    "protocol" to cleanProto,
                    "room" to cleanRoom,
                    "powerOn" to false,
                    "level" to 75L,
                    "temperature" to 22L,
                    "mode" to "Auto",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDeviceState(
        deviceId: String,
        powerOn: Boolean,
        level: Long,
        temperature: Long,
        mode: String
    ): Result<Unit> {
        val safeLevel = level.coerceIn(0L, 100L)
        val safeTemp = temperature.coerceIn(16L, 32L)
        val safeMode = mode.trim().ifBlank { "Auto" }.take(40)
        return updateDoc(
            "devices",
            deviceId,
            mapOf(
                "powerOn" to powerOn,
                "level" to safeLevel,
                "temperature" to safeTemp,
                "mode" to safeMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    suspend fun deleteDevice(deviceId: String): Result<Unit> =
        deleteDoc("devices", deviceId)

    suspend fun addRoutine(
        name: String,
        triggerPhrase: String,
        actionSummary: String,
        targetDeviceType: String
    ): Result<Unit> {
        val cleanName = name.trim().take(100)
        val cleanTrigger = triggerPhrase.trim().take(140)
        val cleanSummary = actionSummary.trim().take(240)
        val cleanTarget = if (targetDeviceType in listOf("ALL", "LIGHT", "PLUG", "FAN", "AC", "TV")) targetDeviceType else "ALL"
        var path = "users/unauthenticated/routines"
        return try {
            require(cleanName.isNotEmpty() && cleanTrigger.isNotEmpty() && cleanSummary.isNotEmpty()) {
                "Routine details cannot be empty."
            }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("routines").document()
            path = ref.path
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "triggerPhrase" to cleanTrigger,
                    "actionSummary" to cleanSummary,
                    "targetDeviceType" to cleanTarget,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoutine(routineId: String, active: Boolean): Result<Unit> =
        updateDoc(
            "routines",
            routineId,
            mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
        )

    suspend fun deleteRoutine(routineId: String): Result<Unit> =
        deleteDoc("routines", routineId)

    suspend fun addCustomResponse(
        triggerPhrase: String,
        responseText: String,
        language: String
    ): Result<Unit> {
        val cleanTrigger = triggerPhrase.trim().take(160)
        val cleanResponse = responseText.trim().take(1000)
        val cleanLang = if (language in listOf("EN", "BN", "HI")) language else "EN"
        var path = "users/unauthenticated/customResponses"
        return try {
            require(cleanTrigger.isNotEmpty() && cleanResponse.isNotEmpty()) {
                "Trigger phrase and response text cannot be empty."
            }
            val uid = requireUserId()
            val ref = userDoc(uid).collection("customResponses").document()
            path = ref.path
            ref.set(
                mapOf(
                    "triggerPhrase" to cleanTrigger,
                    "responseText" to cleanResponse,
                    "language" to cleanLang,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomResponse(responseId: String): Result<Unit> =
        deleteDoc("customResponses", responseId)

    private suspend fun updateDoc(
        collectionName: String,
        docId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        var path = "users/unauthenticated/$collectionName/$docId"
        return try {
            require(docId.isNotBlank()) { "Document ID cannot be blank." }
            val uid = requireUserId()
            val ref = userDoc(uid).collection(collectionName).document(docId)
            path = ref.path
            ref.update(fields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(collectionName: String, docId: String): Result<Unit> {
        var path = "users/unauthenticated/$collectionName/$docId"
        return try {
            require(docId.isNotBlank()) { "Document ID cannot be blank." }
            val uid = requireUserId()
            val ref = userDoc(uid).collection(collectionName).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
