package com.alimapps.senbombardir

import android.app.LocaleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.alimapps.senbombardir.data.repository.BillingRepository
import com.alimapps.senbombardir.data.repository.LanguageRepository
import com.alimapps.senbombardir.data.source.OnboardingStorage
import com.alimapps.senbombardir.domain.model.ActivationPlan
import com.alimapps.senbombardir.domain.model.AppLanguage
import com.alimapps.senbombardir.domain.model.BillingType
import com.alimapps.senbombardir.ui.navigation.AppNavigation
import com.alimapps.senbombardir.ui.screen.onboarding.OnboardingScreen
import com.alimapps.senbombardir.ui.screen.splash.SplashScreen
import com.alimapps.senbombardir.ui.screen.update.AppUpdateDialog
import com.alimapps.senbombardir.ui.screen.update.BillingMessageDialog
import com.alimapps.senbombardir.ui.theme.AppTheme
import com.alimapps.senbombardir.ui.utils.BillingManager
import com.alimapps.senbombardir.ui.utils.ONE_DAY_ACCESS_MILLIS
import com.alimapps.senbombardir.ui.utils.RemoteConfig
import com.revenuecat.purchases.ProductType
import org.koin.android.ext.android.inject
import androidx.lifecycle.lifecycleScope
import com.alimapps.senbombardir.utils.analytics.Analytics
import com.alimapps.senbombardir.utils.analytics.AnalyticsEvent
import com.alimapps.senbombardir.utils.analytics.AnalyticsParam
import com.alimapps.senbombardir.utils.analytics.AnalyticsSource
import com.alimapps.senbombardir.utils.analytics.analyticsValue
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesError
import kotlinx.coroutines.launch
import java.util.Locale

const val GOOGLE_PLAY_URL = "https://play.google.com/store/apps/details?id=com.alimapps.senbombardir"

class MainActivity : ComponentActivity() {

    private val languageRepository: LanguageRepository by inject()
    private val billingRepository: BillingRepository by inject()
    private val onboardingStorage: OnboardingStorage by inject()
    private val analytics: Analytics by inject()

    private var billingManager: BillingManager? = null
    private var selectedActivationPlan: ActivationPlan? = null
    private var keepSystemSplash = true

    private val billingMessage = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val isFirstLaunch = savedInstanceState == null
        keepSystemSplash = isFirstLaunch
        installSplashScreen().setKeepOnScreenCondition { keepSystemSplash }
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)
        RemoteConfig.configureAndActivate()
        val selectedLanguage = languageRepository.getSelectedLanguage()
        selectedLanguage?.let { setLocale(this, it) }
        refreshOneDayAccess()
        checkPurchase()
        setupAnalytics(selectedLanguage)
        // Onboarding (it starts with the language choice) is shown only on a fresh install,
        // or again if it was left halfway (the language is already saved by then).
        val needsOnboarding = !onboardingStorage.isCompleted() &&
            (selectedLanguage == null || onboardingStorage.isStarted())
        setContent {
            AppTheme {
                val isForceUpdate = remember { RemoteConfig.isAppForceUpdateRequired }
                var showUpdateDialog by remember {
                    mutableStateOf(
                        (RemoteConfig.isAppUpdateRequired || isForceUpdate) &&
                            RemoteConfig.appVersionCode > BuildConfig.VERSION_CODE
                    )
                }

                var showSplash by rememberSaveable { mutableStateOf(isFirstLaunch) }
                var showOnboarding by rememberSaveable { mutableStateOf(needsOnboarding) }

                billingMessage.value?.let { message ->
                    BillingMessageDialog(
                        message = message,
                        onDismiss = { billingMessage.value = null },
                    )
                }

                if (showUpdateDialog && !showOnboarding && !showSplash) {
                    AppUpdateDialog(
                        isForceUpdate = isForceUpdate,
                        onSkip = { showUpdateDialog = false },
                        onUpdate = {
                            if (!isForceUpdate) showUpdateDialog = false
                            openGooglePlay()
                        },
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Either the onboarding or the app — never both, so taps can't reach the app underneath.
                    if (showOnboarding) {
                        OnboardingScreen(
                            onLanguageSelected = { appLanguage ->
                                languageRepository.saveLanguage(appLanguage)
                                trackLanguageSelected(appLanguage, AnalyticsSource.ONBOARDING)
                                setLocale(this@MainActivity, appLanguage)
                                // Android 13+ recreates the activity by itself after the locale change;
                                // older versions need it so the rest of the onboarding is in the new language.
                                // The onboarding state survives in its ViewModel.
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    recreate()
                                }
                            },
                            onFinished = { showOnboarding = false },
                        )
                    } else {
                        AppNavigation(
                            selectedLanguage = selectedLanguage,
                            onLanguageSelected = { appLanguage ->
                                languageRepository.saveLanguage(appLanguage)
                                trackLanguageSelected(appLanguage, AnalyticsSource.SETTINGS)
                                setLocale(this@MainActivity, appLanguage)
                            },
                            onActivationPlanSelected = { activationPlan ->
                                selectedActivationPlan = activationPlan
                                startPurchase(activationPlan)
                            },
                            onRestorePurchasesClicked = { restorePurchases() },
                        )
                    }

                    AnimatedVisibility(
                        visible = showSplash,
                        enter = EnterTransition.None,
                        exit = fadeOut(tween(300)),
                    ) {
                        SplashScreen(
                            onReady = { keepSystemSplash = false },
                            onFinished = { showSplash = false },
                        )
                    }
                }
            }
        }
    }

    private fun startPurchase(activationPlan: ActivationPlan) {
        initBillingManager()
        billingRepository.setPurchaseInProgress(true)
        val productType = when (activationPlan) {
            ActivationPlan.Monthly,
            ActivationPlan.Yearly -> ProductType.SUBS
            ActivationPlan.Unlimited,
            ActivationPlan.OneDay -> ProductType.INAPP
        }
        billingManager?.queryProducts(
            productIds = listOf(activationPlan.productId),
            type = productType,
            onError = { error ->
                billingRepository.setPurchaseInProgress(false)
                billingMessage.value = R.string.purchase_failed
                trackPurchaseResult(AnalyticsEvent.PURCHASE_FAILED, reason = "products_error", error = error)
            },
            onResult = { products ->
                if (products.isNotEmpty()) {
                    billingManager?.launchPurchase(this, products.first())
                } else {
                    billingRepository.setPurchaseInProgress(false)
                    billingMessage.value = R.string.purchase_failed
                    trackPurchaseResult(AnalyticsEvent.PURCHASE_FAILED, reason = "product_not_found")
                }
            }
        )
    }

    private fun restorePurchases() {
        initBillingManager()
        billingRepository.setPurchaseInProgress(true)
        billingManager?.restorePurchases(
            subscriptionIds = listOf(ActivationPlan.Monthly.productId, ActivationPlan.Yearly.productId),
            lifetimeIds = listOf(ActivationPlan.Unlimited.productId),
            oneDayId = ActivationPlan.OneDay.productId,
            onResult = { success, error ->
                billingRepository.setPurchaseInProgress(false)
                val hasAccess = billingRepository.getCurrentBillingType() != BillingType.Limited
                analytics.track(
                    AnalyticsEvent.RESTORE_PURCHASES_TAPPED,
                    AnalyticsParam.RESULT to when {
                        !success -> "error"
                        hasAccess -> "restored"
                        else -> "nothing"
                    },
                    *errorParams(error),
                )
                when {
                    !success -> billingMessage.value = R.string.restore_error
                    hasAccess -> {
                        Toast.makeText(this, getString(R.string.restore_success), Toast.LENGTH_LONG).show()
                    }
                    else -> billingMessage.value = R.string.restore_nothing
                }
            },
        )
    }

    private fun checkPurchase() {
        initBillingManager()
        val billingType = billingRepository.getCurrentBillingType()

        if (billingType == BillingType.Lifetime || billingType == BillingType.Limited) {
            billingManager?.queryProducts(
                productIds = listOf(ActivationPlan.Unlimited.productId, ActivationPlan.OneDay.productId),
                type = ProductType.INAPP,
                onResult = { products ->
                    val unlimitedPrice = products.find { it.purchasingData.productId == ActivationPlan.Unlimited.productId }?.price?.formatted
                    val oneDayPrice = products.find { it.purchasingData.productId == ActivationPlan.OneDay.productId }?.price?.formatted

                    billingRepository.setUnlimitedPrice(unlimitedPrice)
                    billingRepository.setOnedayPrice(oneDayPrice)

                    billingManager?.checkPurchase(
                        productIds = listOf(ActivationPlan.Unlimited.productId),
                        type = ProductType.INAPP,
                    )
                }
            )
        }

        if (billingType == BillingType.Subscribe || billingType == BillingType.Limited) {
            billingManager?.queryProducts(
                productIds = listOf(ActivationPlan.Monthly.productId, ActivationPlan.Yearly.productId),
                type = ProductType.SUBS,
                onResult = { products ->
                    val monthlyPrice = products.find { it.purchasingData.productId == ActivationPlan.Monthly.productId }?.price?.formatted
                    val yearlyPrice = products.find { it.purchasingData.productId == ActivationPlan.Yearly.productId }?.price?.formatted

                    billingRepository.setMonthlyPrice(monthlyPrice)
                    billingRepository.setYearlyPrice(yearlyPrice)

                    billingManager?.checkPurchase(
                        productIds = listOf(ActivationPlan.Monthly.productId, ActivationPlan.Yearly.productId),
                        type = ProductType.SUBS,
                    )
                }
            )
        }
    }

    private fun setupAnalytics(selectedLanguage: AppLanguage?) {
        // RevenueCat is configured in initBillingManager() (called by checkPurchase() above).
        if (Purchases.isConfigured) {
            analytics.setUserId(Purchases.sharedInstance.appUserID)
        }
        selectedLanguage?.let { analytics.setLanguage(it.code) }
        analytics.setOnboardingCompleted(onboardingStorage.isCompleted())
        // Also marks users who entered the secret code before analytics existed.
        analytics.setSecretActivated(billingRepository.isSecretActivated())
        lifecycleScope.launch {
            billingRepository.billingTypeFlow.collect { analytics.setBillingType(it) }
        }
    }

    private fun trackLanguageSelected(language: AppLanguage, source: String) {
        analytics.setLanguage(language.code)
        analytics.track(
            AnalyticsEvent.LANGUAGE_SELECTED,
            AnalyticsParam.LANGUAGE to language.code,
            AnalyticsParam.SOURCE to source,
        )
    }

    private fun trackPurchaseResult(event: String, reason: String? = null, error: PurchasesError? = null) {
        analytics.track(
            event,
            AnalyticsParam.PLAN to selectedActivationPlan?.analyticsValue,
            AnalyticsParam.REASON to reason,
            *errorParams(error),
        )
    }

    /** RevenueCat error code (e.g. StoreProblemError) and the underlying Google Play message, to find why it failed. */
    private fun errorParams(error: PurchasesError?): Array<Pair<String, Any?>> {
        if (error == null) return emptyArray()
        val message = (error.underlyingErrorMessage ?: error.message).take(200)
        return arrayOf(
            AnalyticsParam.ERROR_CODE to error.code.name,
            AnalyticsParam.ERROR_MESSAGE to message,
        )
    }

    private fun initBillingManager() {
        if (billingManager == null) {
            billingManager = BillingManager(this, object : BillingManager.BillingUpdatesListener {
                override fun onPurchaseSuccess(purchaseTime: Long) {
                    billingRepository.setPurchaseInProgress(false)
                    when (selectedActivationPlan) {
                        ActivationPlan.Monthly,
                        ActivationPlan.Yearly -> billingRepository.setCurrentBillingType(BillingType.Subscribe)
                        ActivationPlan.Unlimited -> billingRepository.setCurrentBillingType(BillingType.Lifetime)
                        ActivationPlan.OneDay -> {
                            val purchasedAt = if (purchaseTime > 0L) purchaseTime else System.currentTimeMillis()
                            billingRepository.setOnedayExpirationDate(purchasedAt + ONE_DAY_ACCESS_MILLIS)
                            billingRepository.setCurrentBillingType(BillingType.OneDay)
                        }
                        null -> Unit
                    }
                    Toast.makeText(this@MainActivity, getString(R.string.purchase_success), Toast.LENGTH_LONG).show()
                    trackPurchaseResult(AnalyticsEvent.PURCHASE_COMPLETED)
                }

                override fun onPurchasePending() {
                    billingRepository.setPurchaseInProgress(false)
                    billingMessage.value = R.string.purchase_pending
                    trackPurchaseResult(AnalyticsEvent.PURCHASE_PENDING)
                }

                override fun onPurchaseCancelled() {
                    billingRepository.setPurchaseInProgress(false)
                    trackPurchaseResult(AnalyticsEvent.PURCHASE_CANCELLED)
                }

                override fun onPurchaseFailed(error: PurchasesError) {
                    billingRepository.setPurchaseInProgress(false)
                    billingMessage.value = R.string.purchase_failed
                    trackPurchaseResult(AnalyticsEvent.PURCHASE_FAILED, reason = "billing_error", error = error)
                }

                override fun onOneDayPurchaseCheckSuccess(purchaseTime: Long) {
                    val billingType = billingRepository.getCurrentBillingType()
                    if (billingType == BillingType.Limited || billingType == BillingType.OneDay) {
                        billingRepository.setOnedayExpirationDate(purchaseTime + ONE_DAY_ACCESS_MILLIS)
                        billingRepository.setCurrentBillingType(BillingType.OneDay)
                    }
                }

                override fun onPurchaseCheckSuccess(productType: ProductType) {
                    when (productType) {
                        ProductType.INAPP -> billingRepository.setCurrentBillingType(BillingType.Lifetime)
                        ProductType.SUBS -> billingRepository.setCurrentBillingType(BillingType.Subscribe)
                        ProductType.UNKNOWN -> Unit
                    }
                }

                override fun onPurchaseCheckNoPurchase(productType: ProductType) {
                    when (productType) {
                        ProductType.INAPP -> {
                            val billingType = billingRepository.getCurrentBillingType()
                            val isSecretActivated = billingRepository.isSecretActivated()
                            if (billingType == BillingType.Lifetime && isSecretActivated.not()) {
                                billingRepository.setCurrentBillingType(BillingType.Limited)
                            }
                        }
                        ProductType.SUBS -> {
                            val billingType = billingRepository.getCurrentBillingType()
                            if (billingType == BillingType.Subscribe) {
                                billingRepository.setCurrentBillingType(BillingType.Limited)
                            }
                        }
                        ProductType.UNKNOWN -> Unit
                    }
                }
            })
        }
    }

    private fun openGooglePlay() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, GOOGLE_PLAY_URL.toUri()))
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
        }
    }

    private fun setLocale(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            localeManager.applicationLocales = LocaleList.forLanguageTags(language.code)
        } else {
            setLocaleLegacy(context, language)
        }
    }

    @Suppress("DEPRECATION")
    private fun setLocaleLegacy(context: Context, language: AppLanguage) {
        val locale = Locale(language.code)
        Locale.setDefault(locale)

        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)

        context.resources.updateConfiguration(
            config,
            context.resources.displayMetrics
        )
    }

    private fun restartApp() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
    }

    override fun onResume() {
        super.onResume()
        if (refreshOneDayAccess()) {
            restartApp()
        }
    }

    private fun refreshOneDayAccess(): Boolean {
        val expired = billingRepository.checkAndUpdateOnedayExpiration()
        val billingType = billingRepository.getCurrentBillingType()
        if (billingType == BillingType.Limited || billingType == BillingType.OneDay) {
            initBillingManager()
            billingManager?.checkOneDayPurchase(productId = ActivationPlan.OneDay.productId)
        }
        return expired
    }

    override fun onDestroy() {
        billingManager = null
        super.onDestroy()
    }
}