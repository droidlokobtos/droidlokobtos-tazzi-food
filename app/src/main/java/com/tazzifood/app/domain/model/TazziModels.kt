package com.tazzifood.app.domain.model

import androidx.annotation.StringRes

enum class PillarType {
    CURATION,
    LOGISTICS,
    EXPERIENCE,
}

data class ServicePillar(
    val id: String,
    val type: PillarType,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
)

data class ServiceStep(
    @param:StringRes val numberRes: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
)

enum class ModulePhaseStatus {
    FOUNDATION_READY,
    NEXT_PHASE,
}

enum class ModuleKind {
    DESIGN_SYSTEM,
    FIREBASE_AUTH,
    CLOUD_FIRESTORE,
    PAYMENTS_DEFERRED,
}

data class PlatformModule(
    val id: String,
    val kind: ModuleKind,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descriptionRes: Int,
    val status: ModulePhaseStatus,
)

sealed interface UserSessionState {
    data object Unauthenticated : UserSessionState

    data class Authenticated(
        val uid: String,
        val displayName: String,
        val email: String,
        val isAdmin: Boolean = false,
        val adminLevel: String? = null,
        val adminRank: Int? = null,
        val adminPermissions: Set<String> = emptySet(),
    ) : UserSessionState
}
