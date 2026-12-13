package com.tazzifood.app.data.repository

import android.content.Context
import com.tazzifood.app.R
import com.tazzifood.app.domain.model.ModuleKind
import com.tazzifood.app.domain.model.ModulePhaseStatus
import com.tazzifood.app.domain.model.PillarType
import com.tazzifood.app.domain.model.PlatformModule
import com.tazzifood.app.domain.model.ServicePillar
import com.tazzifood.app.domain.model.ServiceStep
import com.tazzifood.app.domain.model.UserSessionState
import com.tazzifood.app.domain.repository.AuthRepository
import com.tazzifood.app.domain.repository.PlatformOverviewRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Implementação segura de espera quando o Firebase ainda não foi provisionado.
 * Nunca simula autenticação bem-sucedida e nunca armazena senhas.
 */
class StandbyAuthRepository : AuthRepository {
    private val _sessionState = MutableStateFlow<UserSessionState>(UserSessionState.Unauthenticated)
    override val sessionState: StateFlow<UserSessionState> = _sessionState.asStateFlow()

    override val isFirebaseIntegrationActive: Boolean = false

    override suspend fun signInWithEmail(email: String, password: String): Result<Unit> =
        Result.failure(FirebaseNotConfiguredException())

    override suspend fun signUpWithEmail(name: String, email: String, password: String): Result<Unit> =
        Result.failure(FirebaseNotConfiguredException())

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> =
        Result.failure(FirebaseNotConfiguredException())

    override suspend fun signInWithGoogle(activityContext: Context): Result<Unit> =
        Result.failure(FirebaseNotConfiguredException())

    override suspend fun attemptSilentSignIn(activityContext: Context) = Unit

    override suspend fun signInWithGoogleToken(idToken: String): Result<Unit> =
        Result.failure(FirebaseNotConfiguredException())

    override suspend fun signOut() {
        _sessionState.value = UserSessionState.Unauthenticated
    }
}

class FirebaseNotConfiguredException :
    IllegalStateException("Firebase Authentication is not configured for this build.")

/**
 * Fonte estruturada de informações reais sobre a proposta de serviço e
 * prontidão técnica da plataforma TAZZI FOOD.
 */
class LocalPlatformOverviewRepository : PlatformOverviewRepository {
    override fun getServicePillars(): List<ServicePillar> = listOf(
        ServicePillar(
            id = "curation",
            type = PillarType.CURATION,
            titleRes = R.string.pillar_curation_title,
            descriptionRes = R.string.pillar_curation_desc,
        ),
        ServicePillar(
            id = "logistics",
            type = PillarType.LOGISTICS,
            titleRes = R.string.pillar_logistics_title,
            descriptionRes = R.string.pillar_logistics_desc,
        ),
        ServicePillar(
            id = "experience",
            type = PillarType.EXPERIENCE,
            titleRes = R.string.pillar_experience_title,
            descriptionRes = R.string.pillar_experience_desc,
        ),
    )

    override fun getServiceSteps(): List<ServiceStep> = listOf(
        ServiceStep(
            numberRes = R.string.step_01_label,
            titleRes = R.string.step_01_title,
            descriptionRes = R.string.step_01_desc,
        ),
        ServiceStep(
            numberRes = R.string.step_02_label,
            titleRes = R.string.step_02_title,
            descriptionRes = R.string.step_02_desc,
        ),
        ServiceStep(
            numberRes = R.string.step_03_label,
            titleRes = R.string.step_03_title,
            descriptionRes = R.string.step_03_desc,
        ),
        ServiceStep(
            numberRes = R.string.step_04_label,
            titleRes = R.string.step_04_title,
            descriptionRes = R.string.step_04_desc,
        ),
    )

    override fun getPlatformModules(): List<PlatformModule> = listOf(
        PlatformModule(
            id = "design_system",
            kind = ModuleKind.DESIGN_SYSTEM,
            titleRes = R.string.module_ui_title,
            descriptionRes = R.string.module_ui_desc,
            status = ModulePhaseStatus.FOUNDATION_READY,
        ),
        PlatformModule(
            id = "firebase_auth",
            kind = ModuleKind.FIREBASE_AUTH,
            titleRes = R.string.module_auth_title,
            descriptionRes = R.string.module_auth_desc,
            status = ModulePhaseStatus.FOUNDATION_READY,
        ),
        PlatformModule(
            id = "cloud_firestore",
            kind = ModuleKind.CLOUD_FIRESTORE,
            titleRes = R.string.module_firestore_title,
            descriptionRes = R.string.module_firestore_desc,
            status = ModulePhaseStatus.FOUNDATION_READY,
        ),
        PlatformModule(
            id = "payments",
            kind = ModuleKind.PAYMENTS_DEFERRED,
            titleRes = R.string.module_payments_title,
            descriptionRes = R.string.module_payments_desc,
            status = ModulePhaseStatus.NEXT_PHASE,
        ),
    )
}
