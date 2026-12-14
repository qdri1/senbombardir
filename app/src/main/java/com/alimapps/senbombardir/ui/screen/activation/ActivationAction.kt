package com.alimapps.senbombardir.ui.screen.activation

import com.alimapps.senbombardir.domain.model.ActivationPlan

sealed interface ActivationAction {
    data object OnBackClicked : ActivationAction
    data object BuyButtonClicked : ActivationAction
    data object ManageSubscriptionsButtonClicked : ActivationAction
    data object RestorePurchasesClicked : ActivationAction
    class OnActivationPlanItemClicked(val plan: ActivationPlan) : ActivationAction
    data object OnLogoClicked : ActivationAction
    class OnActivationCodeSubmitted(val code: String) : ActivationAction
}