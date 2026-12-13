package com.tazzifood.app.domain.repository

import android.content.Context
import com.tazzifood.app.domain.model.PlatformModule
import com.tazzifood.app.domain.model.ServicePillar
import com.tazzifood.app.domain.model.ServiceStep
import com.tazzifood.app.domain.model.UserSessionState
import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato de autenticação preparado para integração com Firebase Authentication
 * e Google Sign-In via Credential Manager.
 */
interface AuthRepository {
    val sessionState: StateFlow<UserSessionState>
    val isFirebaseIntegrationActive: Boolean

    suspend fun signInWithEmail(email: String, password: String): Result<Unit>
    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<Unit>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun signInWithGoogle(activityContext: Context): Result<Unit>
    suspend fun attemptSilentSignIn(activityContext: Context)
    suspend fun signInWithGoogleToken(idToken: String): Result<Unit>
    suspend fun signOut()
}

/**
 * Contrato de leitura dos pilares de apresentação e prontidão da plataforma.
 */
interface PlatformOverviewRepository {
    fun getServicePillars(): List<ServicePillar>
    fun getServiceSteps(): List<ServiceStep>
    fun getPlatformModules(): List<PlatformModule>
}
