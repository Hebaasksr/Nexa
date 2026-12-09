package com.nexa.app.data

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.suspendCancellableCoroutine
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.google.android.gms.tasks.Task as GmsTask

private const val TAG = "NexaData"


object DataErrors {
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun report(action: String, error: Throwable) {
        Log.w(TAG, "$action failed", error)
        // Right after sign-out, open listeners fail with PERMISSION_DENIED before they are removed.
        if (FirebaseAuth.getInstance().currentUser == null) return
        _messages.tryEmit("$action failed: ${error.message ?: error::class.java.simpleName}")
    }
}

suspend fun <T> GmsTask<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        val error = task.exception
        when {
            error != null -> continuation.resumeWithException(error)
            task.isCanceled -> continuation.cancel()
            else -> continuation.resume(task.result)
        }
    }
}


fun <T> Query.observe(label: String, map: (DocumentSnapshot) -> T?): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            DataErrors.report("Loading $label", error)
            trySend(emptyList())
            return@addSnapshotListener
        }
        if (snapshot != null) trySend(snapshot.documents.mapNotNull(map))
    }
    awaitClose { registration.remove() }
}

fun <T> DocumentReference.observe(label: String, map: (DocumentSnapshot) -> T?): Flow<T?> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            DataErrors.report("Loading $label", error)
            trySend(null)
            return@addSnapshotListener
        }
        trySend(snapshot?.takeIf { it.exists() }?.let(map))
    }
    awaitClose { registration.remove() }
}

fun <T> mergeLists(flows: List<Flow<List<T>>>): Flow<List<T>> = when (flows.size) {
    0 -> flowOf(emptyList())
    1 -> flows[0]
    else -> flows.drop(1).fold(flows[0]) { merged, next -> merged.combine(next) { a, b -> a + b } }
}


fun <T> perProject(projectIds: Collection<String>, query: (String) -> Flow<List<T>>): Flow<List<T>> =
    mergeLists(projectIds.distinct().sorted().map(query))


fun LocalDate.toTimestamp(): Timestamp {
    val instant = atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant()
    return Timestamp(instant.epochSecond, 0)
}

fun Timestamp.toLocalDateTime(): LocalDateTime =
    Instant.ofEpochSecond(seconds, nanoseconds.toLong()).atZone(ZoneId.systemDefault()).toLocalDateTime()

fun Timestamp.toLocalDate(): LocalDate = toLocalDateTime().toLocalDate()
