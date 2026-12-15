package com.thinking.orderapplication.ui.product.details

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.Product
import com.thinking.orderapplication.domain.model.ProductVariant
import com.thinking.orderapplication.domain.model.UnitType
import com.thinking.orderapplication.domain.repository.ProductRepository
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Before
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class ProductDetailsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: ProductRepository = mockk()
    private val cartRepository: CartRepository = mockk()

    @Before fun stubDisclosures() {
        coEvery { repository.verifiedDisclosures(10, any()) } returns ApiResult.Success(mapOf("kind" to "fixture"))
        coEvery { repository.verifiedDisclosures(10, null) } returns ApiResult.Success(emptyMap())
    }

    @Test
    fun `initial state is loading and product ID comes from saved state`() = runTest {
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(product())

        val viewModel = createViewModel()

        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    @Test
    fun `successful load exposes product`() = runTest {
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(product())
        val viewModel = createViewModel()

        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(product(), viewModel.uiState.value.product)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `product not found exposes error`() = runTest {
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns
            ApiResult.Error("Product not found", 404)
        val viewModel = createViewModel()

        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.product)
        assertEquals("Product not found", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `retry reloads same product ID`() = runTest {
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Error("Something went wrong", 500),
            ApiResult.Success(product()),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.loadProduct()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(product(), viewModel.uiState.value.product)
        assertNull(viewModel.uiState.value.errorMessage)
        coVerify(exactly = 2) { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    @Test
    fun `add to cart uses selected product and quantity`() = runTest {
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(product())
        coEvery { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 2, null) } returns ApiResult.Success(
            com.thinking.orderapplication.domain.model.Cart(
                id = 2,
                items = emptyList(),
                totalAmount = BigDecimal.ZERO,
            ),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.increaseQuantity()

        viewModel.addToCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Added to cart.", viewModel.uiState.value.addToCartMessage)
        assertFalse(viewModel.uiState.value.isAddingToCart)
        coVerify(exactly = 1) { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 2, null) }
    }

    @Test
    fun `add to cart backend error is shown`() = runTest {
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(product())
        coEvery { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 1, null) } returns
            ApiResult.Error("Not enough stock for Keyboard", 409)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(
            "Not enough stock for Keyboard",
            viewModel.uiState.value.addToCartError,
        )
        assertFalse(viewModel.uiState.value.isAddingToCart)
    }

    @Test
    fun `default variant is selected and manual selection controls cart request`() = runTest {
        val product = product().copy(
            defaultVariantId = 20,
            variants = listOf(variant(20, "Small", "5.00", 4, true), variant(21, "Large", "8.00", 2, false)),
        )
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(product)
        coEvery { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 1, 21) } returns ApiResult.Success(
            com.thinking.orderapplication.domain.model.Cart(1, emptyList(), BigDecimal.ZERO),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(20L, viewModel.uiState.value.selectedVariantId)

        viewModel.selectVariant(21)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.addToCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(21L, viewModel.uiState.value.selectedVariantId)
        coVerify(exactly = 1) { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 1, 21) }
    }

    @Test
    fun `wishlist navigation initial variant selects exact Large variant`() = runTest {
        val pizza = product().copy(
            defaultVariantId = 20,
            variants = listOf(
                variant(20, "Medium", "249.00", 50, true),
                variant(21, "Large", "349.00", 35, false),
            ),
        )
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(pizza)

        val viewModel = createViewModel(initialVariantId = 21)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(21L, viewModel.uiState.value.selectedVariantId)
    }

    @Test
    fun `no variant sentinel resolves to default variant`() = runTest {
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(
            product().copy(
                defaultVariantId = 20,
                variants = listOf(
                    variant(20, "Medium", "249.00", 50, true),
                    variant(21, "Large", "349.00", 35, false),
                ),
            ),
        )
        val viewModel = createViewModel(initialVariantId = -1L)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(20L, viewModel.uiState.value.selectedVariantId)
    }

    @Test
    fun `selected variant stock limits quantity and mixed store conflict offers cart`() = runTest {
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(
            product().copy(defaultVariantId = 20, variants = listOf(variant(20, "Pack", "5.00", 1, true))),
        )
        coEvery { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, 10, 1, 20) } returns ApiResult.Error("Cart contains products from another store", 409)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.increaseQuantity()
        assertEquals(1, viewModel.uiState.value.quantity)

        viewModel.addToCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.showCartForConflict)
        assertEquals("Cart contains products from another store", viewModel.uiState.value.addToCartError)
    }

    @Test
    fun `active unavailable variant can be viewed but never reaches Cart`() = runTest {
        val pizza = product().copy(
            defaultVariantId = 20,
            variants = listOf(
                variant(20, "Medium", "249.00", 50, true),
                variant(21, "Large", "349.00", 35, false),
                variant(22, "Extra Large", "449.00", 0, false, available = false),
            ),
        )
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(pizza)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.selectVariant(22)

        assertEquals(22L, viewModel.uiState.value.selectedVariantId)
        val presentation = pizza.variantPresentation(viewModel.uiState.value.selectedVariantId)
        assertEquals(BigDecimal("449.00"), presentation.price)
        assertEquals(0, presentation.stock)
        assertFalse(presentation.canOrder)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.addToCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("This variant is unavailable.", viewModel.uiState.value.addToCartError)
        coVerify(exactly = 0) { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), any()) }
    }

    @Test
    fun `inactive variant is hidden and all unavailable variants have safe empty selection`() = runTest {
        val unavailable = product().copy(
            defaultVariantId = 20,
            variants = listOf(
                variant(20, "Unavailable", "30.00", 0, true, available = false),
                variant(21, "Retired", "40.00", 0, false, active = false, available = false),
            ),
        )
        coEvery { repository.getProduct(10, com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(unavailable)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(20L), unavailable.selectableVariants.map { it.id })
        assertTrue(unavailable.orderableVariants.isEmpty())
        assertNull(viewModel.uiState.value.selectedVariantId)
        viewModel.selectVariant(21)
        assertNull(viewModel.uiState.value.selectedVariantId)
        viewModel.addToCart()
        coVerify(exactly = 0) { cartRepository.addToCart(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), any()) }
    }

    @Test fun `required disclosures block during loading and after failure until successful retry`() = runTest {
        val response = CompletableDeferred<ApiResult<Map<String, String>>>()
        val fields = mapOf("ingredients" to "Rice")
        coEvery { repository.getProduct(10, any()) } returns ApiResult.Success(
            product().copy(defaultVariantId = 20, variants = listOf(variant(20, "Pack", "5.00", 4, true))),
        )
        coEvery { repository.verifiedDisclosures(10, 20) } coAnswers { response.await() }
        val viewModel = createViewModel()
        val scheduler = mainDispatcherRule.testDispatcher.scheduler
        scheduler.runCurrent()
        assertEquals(ProductDisclosureState.Loading, viewModel.uiState.value.disclosures)
        viewModel.addToCart()

        response.complete(ApiResult.Error("Unavailable", 503))
        scheduler.runCurrent()
        assertEquals(ProductDisclosureState.Failed, viewModel.uiState.value.disclosures)
        viewModel.addToCart()
        coVerify(exactly = 0) { cartRepository.addToCart(any(), any(), any(), any()) }

        coEvery { repository.verifiedDisclosures(10, 20) } returns ApiResult.Success(fields)
        coEvery { cartRepository.addToCart(any(), 10, 1, 20) } returns
            ApiResult.Success(com.thinking.orderapplication.domain.model.Cart(1, emptyList(), BigDecimal.ZERO))
        viewModel.retryDisclosures()
        assertEquals(ProductDisclosureState.Loading, viewModel.uiState.value.disclosures)
        scheduler.advanceUntilIdle()
        assertEquals(ProductDisclosureState.Verified(fields), viewModel.uiState.value.disclosures)
        viewModel.addToCart()
        scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { cartRepository.addToCart(any(), 10, 1, 20) }
    }

    @Test fun `empty variant result is missing and legacy no variant response is non applicable`() = runTest {
        coEvery { repository.getProduct(10, any()) } returnsMany listOf(
            ApiResult.Success(product().copy(defaultVariantId = 20, variants = listOf(variant(20, "Pack", "5.00", 4, true)))),
            ApiResult.Success(product()),
        )
        coEvery { repository.verifiedDisclosures(10, 20) } returns ApiResult.Success(emptyMap())
        val viewModel = createViewModel()
        val scheduler = mainDispatcherRule.testDispatcher.scheduler
        scheduler.advanceUntilIdle()
        assertEquals(ProductDisclosureState.Missing, viewModel.uiState.value.disclosures)
        viewModel.addToCart()
        coVerify(exactly = 0) { cartRepository.addToCart(any(), any(), any(), any()) }

        viewModel.loadProduct()
        scheduler.advanceUntilIdle()
        assertEquals(ProductDisclosureState.NotApplicable, viewModel.uiState.value.disclosures)
        assertTrue(viewModel.uiState.value.disclosures.permitsPurchase)
    }

    @Test fun `failed lookup after changing variant cannot inherit a previous verification`() = runTest {
        coEvery { repository.getProduct(10, any()) } returns ApiResult.Success(
            product().copy(defaultVariantId = 20, variants = listOf(
                variant(20, "Small", "5.00", 4, true), variant(21, "Large", "8.00", 2, false),
            )),
        )
        coEvery { repository.verifiedDisclosures(10, 21) } returns ApiResult.Error("Unable to reach the server.")
        val viewModel = createViewModel()
        val scheduler = mainDispatcherRule.testDispatcher.scheduler
        scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.disclosures.permitsPurchase)
        viewModel.selectVariant(21)
        assertEquals(ProductDisclosureState.Loading, viewModel.uiState.value.disclosures)
        scheduler.advanceUntilIdle()
        assertEquals(ProductDisclosureState.Failed, viewModel.uiState.value.disclosures)
        viewModel.addToCart()
        coVerify(exactly = 0) { cartRepository.addToCart(any(), any(), any(), any()) }
    }

    private fun createViewModel(initialVariantId: Long? = null) = ProductDetailsViewModel(
        savedStateHandle = SavedStateHandle(
            mapOf(
                ProductDetailsViewModel.PRODUCT_ID_KEY to 10L,
                ProductDetailsViewModel.INITIAL_VARIANT_ID_KEY to initialVariantId,
            ),
        ),
        productRepository = repository,
        cartRepository = cartRepository,
    )

    private fun product() = Product(
        id = 10,
        name = "Keyboard",
        description = "Wireless mechanical keyboard",
        price = BigDecimal("4999.00"),
        stock = 20,
        createdAt = "2026-07-30T20:30:00",
        updatedAt = "2026-07-30T20:30:00",
        active = true,
    )

    private fun variant(
        id: Long,
        name: String,
        price: String,
        stock: Int,
        isDefault: Boolean,
        active: Boolean = true,
        available: Boolean = true,
    ) = ProductVariant(
        id, 10, name, "SKU-$id", BigDecimal.ONE, UnitType.PIECE, "PIECE", BigDecimal(price),
        stock, isDefault, active, available, null, null,
    )
}
