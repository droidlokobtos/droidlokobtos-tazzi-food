package com.tazzifood.app.di

import android.content.Context
import com.tazzifood.app.data.firebase.FirebaseAuthRepository
import com.tazzifood.app.data.repository.LocalPlatformOverviewRepository
import com.tazzifood.app.data.repository.ShowcaseMarketplaceRepository
import com.tazzifood.app.domain.repository.AuthRepository
import com.tazzifood.app.domain.repository.MarketplaceRepository
import com.tazzifood.app.domain.repository.PlatformOverviewRepository

/**
 * Contêiner leve de injeção de dependências por construtor.
 * Conecta o aplicativo ao FirebaseAuthRepository oficial (projeto tazzi-food).
 */
class AppContainer(
    private val applicationContext: Context,
) {
    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository(applicationContext)
    }

    val platformOverviewRepository: PlatformOverviewRepository by lazy {
        LocalPlatformOverviewRepository()
    }

    val marketplaceRepository: MarketplaceRepository by lazy {
        ShowcaseMarketplaceRepository()
    }
}
