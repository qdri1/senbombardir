package com.alimapps.senbombardir.ui.utils

import com.alimapps.senbombardir.BuildConfig
import com.alimapps.senbombardir.data.repository.BillingRepository
import com.alimapps.senbombardir.domain.model.BillingType
import com.alimapps.senbombardir.utils.analytics.Analytics
import com.alimapps.senbombardir.utils.analytics.AnalyticsEvent
import com.alimapps.senbombardir.utils.analytics.AnalyticsParam

val ACTIVATION_CODE_TAP_COUNT = if (BuildConfig.DEBUG) 1 else 7

enum class SecretActivationResult { Activated, Deactivated, WrongCode }

class SecretActivation(
    private val billingRepository: BillingRepository,
    private val analytics: Analytics,
) {

    fun onDialogOpened() {
        analytics.track(AnalyticsEvent.ACTIVATION_CODE_DIALOG_OPENED)
    }

    fun submit(code: String): SecretActivationResult {
        if (code.trim() != RemoteConfig.activationCode) {
            analytics.track(AnalyticsEvent.ACTIVATION_CODE_SUBMITTED, AnalyticsParam.RESULT to "wrong_code")
            return SecretActivationResult.WrongCode
        }
        return if (billingRepository.getCurrentBillingType() == BillingType.Lifetime && billingRepository.isSecretActivated()) {
            billingRepository.setCurrentBillingType(BillingType.Limited)
            billingRepository.setSecretActivated(false)
            track(result = "deactivated", secretActivated = false)
            SecretActivationResult.Deactivated
        } else {
            billingRepository.setCurrentBillingType(BillingType.Lifetime)
            billingRepository.setSecretActivated(true)
            track(result = "activated", secretActivated = true)
            SecretActivationResult.Activated
        }
    }

    private fun track(result: String, secretActivated: Boolean) {
        analytics.track(AnalyticsEvent.ACTIVATION_CODE_SUBMITTED, AnalyticsParam.RESULT to result)
        analytics.setSecretActivated(secretActivated)
    }
}
