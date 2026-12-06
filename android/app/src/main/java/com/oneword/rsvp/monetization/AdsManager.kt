package com.oneword.rsvp.monetization

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Consentimento antes de qualquer anúncio (UMP), na mesma ordem do `AdConsentManager.swift`:
 * 1. pede/atualiza o consentimento; 2. só inicializa o AdMob se `canRequestAds()`.
 */
class AdsManager(context: Context) {
    private val consentInfo: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)
    private val initialized = AtomicBoolean(false)

    private val _canShowAds = MutableStateFlow(false)
    /** true quando o consentimento permite pedir anúncios e o SDK já foi inicializado. */
    val canShowAds: StateFlow<Boolean> = _canShowAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** Mostra o item "Opções de privacidade" nos Ajustes quando a região exige (ex.: UE). */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    fun gatherConsent(activity: Activity) {
        val params = ConsentRequestParameters.Builder().build()
        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                    refresh(activity)
                }
            },
            { _ -> refresh(activity) },
        )
        // Consentimento de uma sessão anterior já vale enquanto a atualização roda.
        refresh(activity)
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ -> refresh(activity) }
    }

    private fun refresh(context: Context) {
        _privacyOptionsRequired.value =
            consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (!consentInfo.canRequestAds()) {
            _canShowAds.value = false
            return
        }
        if (initialized.compareAndSet(false, true)) {
            MobileAds.initialize(context.applicationContext) { _canShowAds.value = true }
        } else {
            _canShowAds.value = true
        }
    }
}
