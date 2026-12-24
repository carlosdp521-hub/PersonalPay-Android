package com.personalpay.core.bank

import com.personalpay.BuildConfig

/**
 * Creates a gateway without embedding provider credentials in the APK.
 * The caller must supply a short-lived PersonalPay backend access token.
 */
object BankPaymentGatewayFactory {
    fun create(accessToken: suspend () -> String?): BankPaymentGateway {
        val url = BuildConfig.PERSONALPAY_BACKEND_URL
        return if (url.startsWith("https://")) {
            BackendPsipGateway(url, accessToken)
        } else {
            UnconfiguredPsipGateway()
        }
    }
}
