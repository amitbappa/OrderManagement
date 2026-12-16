package com.thinking.orderapplication.ui.payment

import com.thinking.orderapplication.domain.auth.AccountScopedStateRegistry
import com.thinking.orderapplication.domain.auth.SessionGeneration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RazorpayResultRouterTest {
    @Test fun `provider result survives recreation until the restored ViewModel consumes it`() {
        val router = RazorpayResultRouter(AccountScopedStateRegistry())
        router.success(SessionGeneration("fixture"), "pay_demo", "order_demo", "signature")

        val result = router.result.value as RazorpayProviderResult.Success
        assertEquals("order_demo", result.providerOrderId)

        router.consume(result)
        assertNull(router.result.value)
    }

    @Test fun `account reset removes an unconsumed provider callback`() {
        val registry = AccountScopedStateRegistry()
        val router = RazorpayResultRouter(registry)
        router.failure(SessionGeneration("fixture"), 2, "cancelled", "order_demo")

        registry.clearForAccountSwitch()

        assertNull(router.result.value)
    }
}
