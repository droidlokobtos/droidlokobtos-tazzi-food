package com.tazzifood.app.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.tazzifood.app.R
import com.tazzifood.app.data.repository.FirebaseNotConfiguredException
import com.tazzifood.app.domain.model.UserSessionState
import com.tazzifood.app.domain.repository.AuthRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Implementação oficial com Firebase Authentication SDK, Jetpack Credential Manager
 * e sincronização segura do perfil no Cloud Firestore (sem armazenar senhas).
 *
 * Caso o arquivo google-services.json ainda não esteja presente, detecta com segurança
 * a ausência de FirebaseApp inicializado sem falhar na inicialização nem simular login.
 */
class FirebaseAuthRepository(
    context: Context,
) : AuthRepository {

    private val appContext = context.applicationContext
    private val _sessionState = MutableStateFlow<UserSessionState>(UserSessionState.Unauthenticated)
    override val sessionState: StateFlow<UserSessionState> = _sessionState.asStateFlow()
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val authInstance: FirebaseAuth?
    private val firestoreInstance: FirebaseFirestore?
    private val credentialManager: CredentialManager = CredentialManager.create(appContext)

    override val isFirebaseIntegrationActive: Boolean
        get() = authInstance != null && firestoreInstance != null

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user == null) {
            _sessionState.value = UserSessionState.Unauthenticated
        } else {
            _sessionState.value = user.toSessionState()
            sessionScope.launch {
                refreshSessionState(user)
            }
        }
    }

    init {
        val isInitialized = try {
            FirebaseApp.getApps(appContext).isNotEmpty() || FirebaseApp.initializeApp(appContext) != null
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseApp unavailable until google-services.json is provided: ${e.message}")
            false
        }

        if (isInitialized) {
            val auth = Firebase.auth
            val db = Firebase.firestore
            authInstance = auth
            firestoreInstance = db
            _sessionState.value = auth.currentUser.toSessionState()
            auth.addAuthStateListener(authStateListener)
        } else {
            authInstance = null
            firestoreInstance = null
            _sessionState.value = UserSessionState.Unauthenticated
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<Unit> {
        val auth = authInstance ?: return Result.failure(FirebaseNotConfiguredException())
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            result.user?.let {
                syncUserProfileToFirestore(it, overrideDisplayName = null)
                refreshSessionState(it)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapFirebaseAuthException(e))
        }
    }

    override suspend fun signUpWithEmail(
        name: String,
        email: String,
        password: String,
    ): Result<Unit> {
        val auth = authInstance ?: return Result.failure(FirebaseNotConfiguredException())
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user
            if (user != null) {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()
                user.updateProfile(profileUpdates).await()
                user.reload().await()
                val refreshedUser = auth.currentUser ?: user
                syncUserProfileToFirestore(refreshedUser, overrideDisplayName = name)
                refreshSessionState(refreshedUser, fallbackName = name)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapFirebaseAuthException(e))
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val auth = authInstance ?: return Result.failure(FirebaseNotConfiguredException())
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapFirebaseAuthException(e))
        }
    }

    override suspend fun signInWithGoogleToken(idToken: String): Result<Unit> {
        val auth = authInstance ?: return Result.failure(FirebaseNotConfiguredException())
        if (idToken.isBlank()) {
            return Result.failure(AuthUserMessageException(R.string.auth_error_google_unexpected))
        }
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            result.user?.let {
                syncUserProfileToFirestore(it, overrideDisplayName = null)
                refreshSessionState(it)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapFirebaseAuthException(e))
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<Unit> {
        if (!isFirebaseIntegrationActive) {
            return Result.failure(FirebaseNotConfiguredException())
        }
        val activity = activityContext.findActivity()
            ?: return Result.failure(AuthUserMessageException(R.string.auth_error_google_no_activity))
        val clientId = resolveWebClientId(appContext)
            ?: return Result.failure(AuthUserMessageException(R.string.auth_error_google_client_id_missing))

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdCredential = GoogleIdTokenCredential.createFrom(credential.data)
                signInWithGoogleToken(googleIdCredential.idToken)
            } else {
                Result.failure(AuthUserMessageException(R.string.auth_error_google_unexpected))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            Result.failure(GoogleSignInCancelledException())
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential available: ${e.message}", e)
            Result.failure(AuthUserMessageException(R.string.auth_error_google_no_credential))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            Result.failure(mapFirebaseAuthException(e))
        }
    }

    override suspend fun attemptSilentSignIn(activityContext: Context) {
        val auth = authInstance ?: return
        if (auth.currentUser != null) return
        val activity = activityContext.findActivity() ?: return
        val clientId = resolveWebClientId(appContext) ?: return

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        try {
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                signInWithGoogleToken(token)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Silent check fails cleanly when no authorized credential exists
        }
    }

    override suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                authInstance?.signOut()
                _sessionState.value = UserSessionState.Unauthenticated
            }
        }
    }

    /**
     * Persiste apenas metadados não sensíveis do cliente autenticado em users/{uid}.
     * Nunca grava senhas ou segredos no Cloud Firestore.
     */

    /**
     * Resolve o perfil administrativo no documento administrators/{uid}.
     * O aplicativo só reconhece o Master quando o e-mail está verificado e
     * os três atributos de autoridade correspondem ao registro ativo.
     * Falhas de leitura mantêm a sessão como cliente, sem conceder privilégios.
     */
    private suspend fun refreshSessionState(
        user: FirebaseUser,
        fallbackName: String? = null,
    ) {
        val baseSession = user.toSessionState(fallbackName)
        val db = firestoreInstance
        if (db == null || !user.isEmailVerified) {
            _sessionState.value = baseSession
            return
        }

        try {
            val snapshot = db.collection(FirestoreSchemaContract.Collections.ADMINISTRATORS)
                .document(user.uid)
                .get()
                .await()
            val data = snapshot.data
            val level = data?.get("level") as? String
            val rank = (data?.get("rank") as? Number)?.toInt()
            val isActive = data?.get("isActive") as? Boolean == true
            val isMaster = snapshot.exists() && isActive && level == "master" && rank == 0
            val permissions = (data?.get("permissions") as? List<*>)
                ?.filterIsInstance<String>()
                ?.toSet()
                .orEmpty()

            if (authInstance?.currentUser?.uid != user.uid) return
            _sessionState.value = if (isMaster) {
                baseSession.copy(
                    displayName = (data?.get("displayName") as? String)
                        ?.takeIf { it.isNotBlank() } ?: baseSession.displayName,
                    isAdmin = true,
                    adminLevel = level,
                    adminRank = rank,
                    adminPermissions = permissions,
                )
            } else {
                baseSession
            }
        } catch (_: Exception) {
            // Usuários sem registro administrativo podem receber PERMISSION_DENIED
            // pelas regras de leitura; isso deve mantê-los como clientes comuns.
            if (authInstance?.currentUser?.uid == user.uid) {
                _sessionState.value = baseSession
            }
        }
    }

    private suspend fun syncUserProfileToFirestore(
        user: FirebaseUser,
        overrideDisplayName: String?,
    ) {
        val db = firestoreInstance ?: return
        val docPath = "${FirestoreSchemaContract.Collections.USERS}/${user.uid}"
        val userDocRef = db.collection(FirestoreSchemaContract.Collections.USERS).document(user.uid)
        try {
            val docExists = userDocRef.get().await().exists()
            val resolvedName = overrideDisplayName?.takeIf { it.isNotBlank() }
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: FALLBACK_DISPLAY_NAME

            val payload = mutableMapOf<String, Any>(
                "uid" to user.uid,
                "displayName" to resolvedName,
                FirestoreSchemaContract.Fields.UPDATED_AT to FieldValue.serverTimestamp(),
            )
            val email = user.email
            if (!email.isNullOrBlank()) {
                payload["email"] = email
            }
            if (!docExists) {
                payload[FirestoreSchemaContract.Fields.CREATED_AT] = FieldValue.serverTimestamp()
                userDocRef.set(payload).await()
            } else {
                userDocRef.set(payload, SetOptions.merge()).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Structured diagnostic logging without blocking Firebase Auth completion
            handleFirestoreError(e, OperationType.WRITE, docPath)
        }
    }

    private fun FirebaseUser?.toSessionState(fallbackName: String? = null): UserSessionState {
        if (this == null) return UserSessionState.Unauthenticated
        val resolvedName = displayName?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")
            ?: ""
        return UserSessionState.Authenticated(
            uid = uid,
            displayName = resolvedName,
            email = email.orEmpty(),
        )
    }

    private fun resolveWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId == 0) return null
        return context.getString(resId).takeIf { it.isNotBlank() }
    }

    private fun mapFirebaseAuthException(exception: Exception): Exception {
        if (exception is FirebaseNetworkException) {
            return AuthUserMessageException(R.string.auth_error_network)
        }
        if (exception is FirebaseAuthException) {
            val messageRes = when (exception.errorCode) {
                "ERROR_INVALID_EMAIL" -> R.string.auth_error_email_invalid
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> R.string.auth_error_wrong_credentials
                "ERROR_USER_NOT_FOUND" -> R.string.auth_error_user_not_found
                "ERROR_USER_DISABLED" -> R.string.auth_error_user_disabled
                "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.auth_error_email_in_use
                "ERROR_WEAK_PASSWORD" -> R.string.auth_error_weak_password
                "ERROR_TOO_MANY_REQUESTS" -> R.string.auth_error_too_many_requests
                "ERROR_OPERATION_NOT_ALLOWED" -> R.string.auth_error_provider_disabled
                else -> R.string.auth_error_generic
            }
            return AuthUserMessageException(messageRes)
        }
        return exception
    }

    private companion object {
        const val TAG = "TazziFirebaseAuth"
        const val FALLBACK_DISPLAY_NAME = "Cliente Tazzi"
    }
}

class AuthUserMessageException(val messageRes: Int) : IllegalStateException()
class GoogleSignInCancelledException : CancellationException("Google Sign-In cancelled")

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
