package com.nexa.app.data

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nexa.app.data.model.Collections
import com.nexa.app.data.model.User
import com.nexa.app.data.model.toUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Firebase Authentication (email and password) plus the users/{userId} profile document.
 * M3A section 6: signUp, signIn, sendPasswordReset, getUser, updateProfile.
 */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    val currentUser: FirebaseUser? get() = auth.currentUser

    /** Emits the signed-in Firebase user, or null after sign-out. */
    fun authState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun getUser(userId: String): Flow<User?> =
        db.collection(Collections.USERS).document(userId).observe("your profile") { it.toUser() }

    suspend fun signUp(fullName: String, email: String, password: String): User {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val firebaseUser = result.user ?: error("Account was not created")
        firebaseUser.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(fullName.trim()).build()).await()
        val user = User(userId = firebaseUser.uid, fullName = fullName.trim(), email = email.trim().lowercase())
        db.collection(Collections.USERS).document(firebaseUser.uid).set(user.toMap()).await()
        return user
    }

    suspend fun signIn(email: String, password: String) {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        // Accounts created in the Firebase console have no users/{uid} document yet.
        result.user?.let { ensureProfile(it) }
    }

    suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun updateProfile(fullName: String, photoUrl: String? = null) {
        val user = auth.currentUser ?: error("Not signed in")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(fullName.trim()).build()).await()
        val changes = mutableMapOf<String, Any?>("fullName" to fullName.trim())
        if (photoUrl != null) changes["photoUrl"] = photoUrl
        db.collection(Collections.USERS).document(user.uid).set(changes, SetOptions.merge()).await()
    }

    /** Firebase requires a recent sign-in, so the current password is checked first. */
    suspend fun changePassword(currentPassword: String, newPassword: String) {
        val user = auth.currentUser ?: error("Not signed in")
        val email = user.email ?: error("This account has no email address")
        user.reauthenticate(EmailAuthProvider.getCredential(email, currentPassword)).await()
        user.updatePassword(newPassword).await()
    }

    /** Deletes the profile document and the Firebase account. Project data stays with the team. */
    suspend fun deleteAccount(currentPassword: String) {
        val user = auth.currentUser ?: error("Not signed in")
        val email = user.email ?: error("This account has no email address")
        user.reauthenticate(EmailAuthProvider.getCredential(email, currentPassword)).await()
        db.collection(Collections.USERS).document(user.uid).delete().await()
        user.delete().await()
    }

    fun signOut() = auth.signOut()

    private suspend fun ensureProfile(firebaseUser: FirebaseUser) {
        val ref = db.collection(Collections.USERS).document(firebaseUser.uid)
        val existing = runCatching { ref.get().await() }.getOrNull()
        if (existing == null || !existing.exists()) {
            val name = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: firebaseUser.email.orEmpty().substringBefore("@")
            ref.set(User(firebaseUser.uid, name, firebaseUser.email.orEmpty().lowercase()).toMap()).await()
        }
    }

    companion object {
        /** Turns Firebase Auth errors into short messages for the sign-in screens. */
        fun friendlyMessage(error: Throwable): String {
            val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
            return when (code) {
                "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
                "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" ->
                    "Email or password is incorrect."
                "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists. Sign in instead."
                "ERROR_WEAK_PASSWORD" -> "Choose a stronger password."
                "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Wait a moment and try again."
                "ERROR_USER_DISABLED" -> "This account has been disabled."
                "ERROR_REQUIRES_RECENT_LOGIN" -> "Please sign in again, then retry."
                else -> error.message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Check your connection and try again."
            }
        }
    }
}
