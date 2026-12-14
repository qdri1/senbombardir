package com.alimapps.senbombardir.di

import com.alimapps.senbombardir.ui.navigation.DefaultNavigationResultManager
import com.alimapps.senbombardir.ui.navigation.NavigationResultManager
import com.alimapps.senbombardir.ui.screen.activation.ActivationViewModel
import com.alimapps.senbombardir.ui.utils.SecretActivation
import com.alimapps.senbombardir.ui.screen.add.game.AddGameViewModel
import com.alimapps.senbombardir.ui.screen.game.GameViewModel
import com.alimapps.senbombardir.ui.screen.home.HomeViewModel
import com.alimapps.senbombardir.ui.screen.onboarding.OnboardingViewModel
import com.alimapps.senbombardir.ui.screen.results.GameResultsViewModel
import com.alimapps.senbombardir.ui.screen.settings.SettingsViewModel
import com.alimapps.senbombardir.ui.screen.soundsettings.SoundSettingsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val uiModule = module {

    single<NavigationResultManager> {
        DefaultNavigationResultManager()
    }

    viewModel {
        HomeViewModel(
            gameRepository = get(),
        )
    }

    viewModel {
        SettingsViewModel(
            billingRepository = get(),
            analytics = get(),
            secretActivation = get(),
        )
    }

    viewModel { (gameId: Long?) ->
        AddGameViewModel(
            gameId = gameId,
            gameRepository = get(),
            liveGameRepository = get(),
            teamRepository = get(),
            teamHistoryRepository = get(),
            playerRepository = get(),
            playerHistoryRepository = get(),
            analytics = get(),
        )
    }

    viewModel { (gameId: Long) ->
        GameViewModel(
            gameId = gameId,
            gameRepository = get(),
            liveGameRepository = get(),
            teamRepository = get(),
            teamHistoryRepository = get(),
            playerRepository = get(),
            playerHistoryRepository = get(),
            gameHistoryRepository = get(),
            languageRepository = get(),
            billingRepository = get(),
            soundSettingsRepository = get(),
            hiddenColumnsStorage = get(),
            analytics = get(),
            context = get(),
        )
    }

    viewModel { (gameId: Long) ->
        GameResultsViewModel(
            gameId = gameId,
            teamHistoryRepository = get(),
            playerHistoryRepository = get(),
            playerRepository = get(),
            billingRepository = get(),
            analytics = get(),
        )
    }

    viewModel {
        SoundSettingsViewModel(
            soundSettingsRepository = get(),
        )
    }

    factory {
        SecretActivation(
            billingRepository = get(),
            analytics = get(),
        )
    }

    viewModel { (source: String, fromLimit: Boolean) ->
        ActivationViewModel(
            source = source,
            fromLimit = fromLimit,
            secretActivation = get(),
            billingRepository = get(),
            analytics = get(),
        )
    }

    viewModel {
        OnboardingViewModel(
            onboardingStorage = get(),
            analytics = get(),
            context = get(),
        )
    }
}