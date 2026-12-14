package com.king.hotelmanagement.data

enum class PaymentProvider(val displayName: String) {
    SAFARICOM_MPESA(PaymentMethod.MPESA),
    AIRTEL_MONEY(PaymentMethod.AIRTEL_MONEY)
}

data class PaymentGatewayRequest(
    val invoiceNumber: String,
    val customerPhone: String,
    val amountKes: Long
)

data class PaymentGatewayResult(
    val providerReference: String,
    val customerActionUrl: String? = null
)

/**
 * Live mobile-money requests must go through a trusted merchant backend. Never put
 * provider consumer secrets or signing keys in an Android app.
 */
interface PaymentGateway {
    val provider: PaymentProvider

    suspend fun requestPayment(
        request: PaymentGatewayRequest
    ): PaymentGatewayResult
}
