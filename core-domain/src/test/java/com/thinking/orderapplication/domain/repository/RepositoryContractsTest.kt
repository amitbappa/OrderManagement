package com.thinking.orderapplication.domain.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryContractsTest {

    @Test
    fun `core-domain owns the full set of repository contracts`() {
        val expected = setOf(
            "AddressRepository",
            "AuthRepository",
            "CartRepository",
            "OrderRepository",
            "PaymentRepository",
            "ProductRepository",
            "ProfileRepository",
            "ReviewRepository",
            "StoreRepository",
            "WishlistRepository",
        )
        val actual = expected.map { Class.forName("$PACKAGE.$it") }
        assertEquals(expected, actual.map { it.simpleName }.toSet())
        actual.forEach { assertTrue("$it must be an interface", it.isInterface) }
    }

    companion object {
        private const val PACKAGE = "com.thinking.orderapplication.domain.repository"
    }
}
