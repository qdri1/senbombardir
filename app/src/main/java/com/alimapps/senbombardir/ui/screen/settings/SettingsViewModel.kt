package com.alimapps.senbombardir.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alimapps.senbombardir.data.repository.BillingRepository
import com.alimapps.senbombardir.domain.model.BillingType
import com.alimapps.senbombardir.ui.model.types.SettingsItemType
import com.alimapps.senbombardir.ui.utils.SecretActivation
import com.alimapps.senbombardir.ui.utils.SecretActivationResult
import com.alimapps.senbombardir.ui.utils.debounceEffect
import com.alimapps.senbombardir.utils.analytics.Analytics
import com.alimapps.senbombardir.utils.analytics.AnalyticsEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val billingRepository: BillingRepository,
    private val analytics: Analytics,
    private val secretActivation: SecretActivation,
) : ViewModel() {

    private val _effect = MutableSharedFlow<SettingsEffect>()
    val effect: Flow<SettingsEffect> get() = _effect.debounceEffect()

    private val _isPremium = MutableStateFlow(hasFullVersion())
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    fun action(action: SettingsAction) {
        when (action) {
            is SettingsAction.OnSettingsItemClicked -> onSettingsItemClicked(action.item)
            is SettingsAction.OnActivationCodeSubmitted -> onActivationCodeSubmitted(action.code)
            is SettingsAction.OnActivationCodeDialogOpened -> secretActivation.onDialogOpened()
            is SettingsAction.OnScreenResumed -> refreshBillingState()
        }
    }

    private fun onSettingsItemClicked(item: SettingsItemType) {
        when (item) {
            SettingsItemType.Language -> setEffectSafely(SettingsEffect.ShowSelectLanguage)
            SettingsItemType.Share -> {
                analytics.track(AnalyticsEvent.SHARE_TAPPED)
                setEffectSafely(SettingsEffect.Share)
            }
            SettingsItemType.Evaluate -> {
                analytics.track(AnalyticsEvent.RATE_TAPPED)
                setEffectSafely(SettingsEffect.OpenPlayMarket)
            }
            SettingsItemType.Activation -> setEffectSafely(SettingsEffect.OpenActivationScreen)
        }
    }

    private fun onActivationCodeSubmitted(code: String) {
        when (secretActivation.submit(code)) {
            SecretActivationResult.Activated,
            SecretActivationResult.Deactivated -> {
                refreshBillingState()
                setEffectSafely(SettingsEffect.ActivationSuccess)
            }
            SecretActivationResult.WrongCode -> setEffectSafely(SettingsEffect.ActivationError)
        }
    }

    private fun refreshBillingState() {
        _isPremium.value = hasFullVersion()
    }

    private fun hasFullVersion(): Boolean =
        billingRepository.getCurrentBillingType() != BillingType.Limited

    private fun setEffectSafely(effect: SettingsEffect) {
        viewModelScope.launch {
            _effect.emit(effect)
        }
    }
}