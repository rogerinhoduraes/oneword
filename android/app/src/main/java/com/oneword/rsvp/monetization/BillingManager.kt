package com.oneword.rsvp.monetization

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.oneword.rsvp.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RemoveAdsState(
    /** Preço formatado pela Play Store (com moeda e impostos do país), ou null se ainda não carregou. */
    val price: String? = null,
    val purchased: Boolean = false,
    val pending: Boolean = false,
    val available: Boolean = false,
)

/** Compra única "Remover anúncios" (`com.oneword.removeads`, mesmo ID do iOS). */
class BillingManager(context: Context, private val scope: CoroutineScope, private val settings: SettingsStore) {

    private val _state = MutableStateFlow(RemoveAdsState())
    val state: StateFlow<RemoveAdsState> = _state.asStateFlow()

    private var productDetails: ProductDetails? = null

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases ->
            if (result.responseCode == BillingResponseCode.OK && purchases != null) {
                scope.launch { handle(purchases) }
            }
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        scope.launch {
            if (settings.adsRemovedCache.first()) _state.update { it.copy(purchased = true) }
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingResponseCode.OK) scope.launch { refresh() }
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    /** Confere compras já feitas (também serve como "Restaurar compra") e carrega o preço. */
    suspend fun refresh() {
        val purchases = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        )
        if (purchases.billingResult.responseCode == BillingResponseCode.OK) {
            val owned = purchases.purchasesList.any { PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
            if (!owned) setPurchased(false)
            handle(purchases.purchasesList)
        }

        val details = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder().setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_ID)
                        .setProductType(ProductType.INAPP)
                        .build()
                )
            ).build()
        )
        productDetails = details.productDetailsList?.firstOrNull { it.productId == PRODUCT_ID }
        _state.update {
            it.copy(
                price = productDetails?.oneTimePurchaseOfferDetails?.formattedPrice,
                available = productDetails != null,
            )
        }
    }

    fun purchase(activity: Activity) {
        val details = productDetails ?: return
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build())
        ).build()
        client.launchBillingFlow(activity, params)
    }

    private suspend fun handle(purchases: List<Purchase>) {
        for (p in purchases.filter { PRODUCT_ID in it.products }) {
            when (p.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    if (!p.isAcknowledged) {
                        client.acknowledgePurchase(
                            AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
                        )
                    }
                    setPurchased(true)
                }
                Purchase.PurchaseState.PENDING -> _state.update { it.copy(pending = true) }
                else -> Unit
            }
        }
    }

    private suspend fun setPurchased(value: Boolean) {
        _state.update { it.copy(purchased = value, pending = if (value) false else it.pending) }
        settings.setAdsRemovedCache(value)
    }

    companion object {
        const val PRODUCT_ID = "com.oneword.removeads"
    }
}
