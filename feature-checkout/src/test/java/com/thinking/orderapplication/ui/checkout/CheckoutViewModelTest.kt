package com.thinking.orderapplication.ui.checkout

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.domain.auth.AccountSession
import com.thinking.orderapplication.domain.auth.SessionGeneration
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.model.CartItem
import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderItem
import com.thinking.orderapplication.domain.repository.CartRepository
import com.thinking.orderapplication.domain.repository.OrderRepository
import com.thinking.orderapplication.domain.repository.AddressRepository
import com.thinking.orderapplication.domain.model.Address
import kotlinx.coroutines.flow.MutableStateFlow
import io.mockk.every
import com.thinking.orderapplication.domain.common.ApiResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import com.thinking.orderapplication.domain.model.CheckoutPreview
import com.thinking.orderapplication.domain.model.OrderPriceBreakdown
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.AppliedPromotion
import com.thinking.orderapplication.config.FixedAppConfiguration
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.auth.MarketCheckoutSession
import com.thinking.orderapplication.domain.model.MarketCartGroup
import com.thinking.orderapplication.domain.model.MarketCheckoutScope

@OptIn(ExperimentalCoroutinesApi::class)
class CheckoutViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val cartRepository: CartRepository = mockk()
    private val orderRepository: OrderRepository = mockk()
    private val addressRepository: AddressRepository = mockk()
    private val session = SessionGeneration("checkout-session")
    private var activeSession: SessionGeneration? = session
    private val accountSession = object : AccountSession {
        override suspend fun currentGeneration() = activeSession
        override suspend fun publishIfCurrent(generation: SessionGeneration, update: () -> Unit): Boolean {
            if (generation != activeSession) return false
            update()
            return true
        }
    }
    private val addressFlow = MutableStateFlow(listOf(address()))

    @Test
    fun `a lost Market placement response recovers only the selected store order`() = runTest {
        val scope = MarketCheckoutScope(7, 71)
        val otherScope = MarketCheckoutScope(8, 81)
        val selected = cart().copy(id = scope.cartId)
        val other = cart().copy(id = otherScope.cartId)
        val remaining = Cart(null, other.items, BigDecimal.ZERO,
            listOf(MarketCartGroup(otherScope, "Pantry", "INR", other)))
        val grouped = remaining.copy(marketGroups = listOf(MarketCartGroup(scope, "Fresh", "INR", selected)) +
            requireNotNull(remaining.marketGroups))
        val checkoutSession = mockk<MarketCheckoutSession>(relaxed = true)
        coEvery { checkoutSession.marketCheckout(session) } returnsMany listOf(null, null, scope)
        coEvery { checkoutSession.beginMarketCheckout(session, scope) } returns true
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(addressFlow.value)
        coEvery { cartRepository.getCart(OrderChannel.MARKET) } returnsMany
            listOf(ApiResult.Success(grouped), ApiResult.Success(remaining))
        coEvery { orderRepository.previewMarket(scope, 3L, "", null, PaymentMethod.SANDBOX) } returns
            ApiResult.Success(preview().copy(availablePaymentMethods = listOf("SANDBOX"), quoteVersion = "scope-quote"))
        coEvery { orderRepository.checkoutMarket(scope, 3L, null, BigDecimal("40.00"),
            PaymentMethod.SANDBOX, null, "scope-quote") } returns ApiResult.Error("Response lost")
        coEvery { orderRepository.marketCheckoutReceipt(scope) } returns
            ApiResult.Success(order().copy(storeId = 7, orderChannel = OrderChannel.MARKET, paymentMethod = PaymentMethod.SANDBOX))
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession,
            SavedStateHandle(mapOf(MarketCheckoutScope.STORE_ARGUMENT to 7L, MarketCheckoutScope.CART_ARGUMENT to 71L,
                MarketCheckoutScope.SESSION_ARGUMENT to session.id)),
            configuration = FixedAppConfiguration("Fixture", marketBasketEnabled = true, marketBasketSandbox = true),
            checkoutSession = checkoutSession)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(selected, viewModel.uiState.value.cart)
        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(7L, viewModel.uiState.value.existingOrderId)
        assertNull(viewModel.uiState.value.cart)
        assertNull(viewModel.navigationEvent.value)
        coVerify(exactly = 1) { orderRepository.marketCheckoutReceipt(scope) }
        coVerify(exactly = 0) { orderRepository.marketCheckoutReceipt(otherScope) }
        coVerify(exactly = 1) { checkoutSession.bindMarketOrder(session, scope, 7L) }
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun `a Market checkout route owned by another session performs no requests`() = runTest {
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession,
            SavedStateHandle(mapOf(MarketCheckoutScope.STORE_ARGUMENT to 7L, MarketCheckoutScope.CART_ARGUMENT to 71L,
                MarketCheckoutScope.SESSION_ARGUMENT to "earlier-session")),
            configuration = FixedAppConfiguration("Fixture", marketBasketEnabled = true))
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
        coVerify(exactly = 0) { cartRepository.getCart(any()) }
        coVerify(exactly = 0) { orderRepository.marketCheckoutReceipt(any()) }
    }

    @Test
    fun `initial state loads latest backend cart`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(cart(), viewModel.uiState.value.cart)
        coVerify(exactly = 1) { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    @Test
    fun `addresses load default selection and backend preview`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(3L, viewModel.uiState.value.selectedAddressId)
        assertEquals(preview(), viewModel.uiState.value.preview)
        assertNull(viewModel.uiState.value.addressError)
        coVerify(atLeast = 1) { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, "") }
    }

    @Test
    fun `selecting another address refreshes preview with its id`() = runTest {
        val alternate = address(id = 4, isDefault = false)
        addressFlow.value = listOf(address(), alternate)
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(addressFlow.value)
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any()) } returns ApiResult.Success(preview())
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.selectAddress(4)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(4L, viewModel.uiState.value.selectedAddressId)
        coVerify(atLeast = 1) { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, 4, "") }
    }

    @Test
    fun `preview failure is safe and retryable`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } answers { ApiResult.Success(addressFlow.value) }
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any()) } returns
            ApiResult.Error("Summary unavailable", 409)
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.preview)
        assertEquals("Summary unavailable", viewModel.uiState.value.previewError)

        viewModel.loadPreview()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify(atLeast = 2) { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, "") }
    }

    @Test
    fun `authoritative closed Store keeps cart and prevents checkout`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(listOf(address()))
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any()) } returns
            ApiResult.Error(
                "Store is closed; next opening is tomorrow at 9:00 AM",
                409,
                "STORE_OUTSIDE_BUSINESS_HOURS",
            )
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.storeUnavailable)
        assertEquals(cart(), viewModel.uiState.value.cart)
        viewModel.placeOrder()

        assertEquals(
            "Store is closed; next opening is tomorrow at 9:00 AM",
            viewModel.uiState.value.submissionError,
        )
        coVerify(exactly = 0) {
            orderRepository.checkout(
                com.thinking.orderapplication.config.OrderChannel.MARKET,
                any(), any(), any(), any(), any(),
            )
        }
    }

    @Test
    fun `empty cart prevents checkout`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(emptyCart())
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()

        assertEquals("Your cart is empty.", viewModel.uiState.value.submissionError)
        coVerify(exactly = 0) { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), any()) }
    }

    @Test
    fun `missing address prevents checkout`() = runTest {
        val emptyAddressFlow = MutableStateFlow(emptyList<Address>())
        every { addressRepository.addresses } returns emptyAddressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(emptyList())
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()

        assertEquals(
            "Select or create a shipping address.",
            viewModel.uiState.value.submissionError,
        )
        assertNull(viewModel.uiState.value.createdOrder)
        coVerify(exactly = 0) { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), any()) }
    }

    @Test
    fun `a delayed quote cannot replace the quote for the next account address`() = runTest {
        val oldQuote = CompletableDeferred<CheckoutPreview>()
        val currentQuote = preview().copy(storeName = "Replacement account fixture")
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } answers { ApiResult.Success(addressFlow.value) }
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, "") } coAnswers {
            ApiResult.Success(oldQuote.await())
        }
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, 4, "") } returns
            ApiResult.Success(currentQuote)
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession)
        runCurrent()
        assertTrue(viewModel.uiState.value.isPreviewLoading)

        addressFlow.value = emptyList()
        runCurrent()
        assertNull(viewModel.uiState.value.preview)
        assertNull(viewModel.uiState.value.selectedAddressId)
        addressFlow.value = listOf(address(id = 4))
        runCurrent()
        oldQuote.complete(preview())
        runCurrent()

        assertEquals(4L, viewModel.uiState.value.selectedAddressId)
        assertEquals(currentQuote, viewModel.uiState.value.preview)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun `closing the checkout scope discards a delayed submission response`() = runTest {
        val response = CompletableDeferred<Order>()
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        coEvery { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), any()) } coAnswers {
            ApiResult.Success(response.await())
        }
        val viewModel = createViewModel()
        runCurrent()
        viewModel.placeOrder()
        runCurrent()
        assertTrue(viewModel.uiState.value.isPlacingOrder)

        addressFlow.value = emptyList()
        viewModel.viewModelScope.cancel()
        response.complete(order())
        runCurrent()

        assertNull(viewModel.uiState.value.existingOrderId)
        assertNull(viewModel.navigationEvent.value)
        coVerify(exactly = 1) { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    @Test
    fun `preview response for a replaced account is rejected even with the same saved address`() = runTest {
        val channel = com.thinking.orderapplication.config.OrderChannel.MARKET
        coEvery { cartRepository.getCart(channel) } returns ApiResult.Success(cart())
        val old = createViewModel()
        runCurrent()
        val formerQuote = old.uiState.value.preview
        val delayedQuote = CompletableDeferred<CheckoutPreview>()
        coEvery { orderRepository.preview(channel, 3, any()) } coAnswers {
            ApiResult.Success(delayedQuote.await())
        }
        old.loadPreview()
        runCurrent()

        activeSession = SessionGeneration("replacement")
        val new = createViewModel()
        runCurrent()
        delayedQuote.complete(preview().copy(quoteVersion = "obsolete"))
        runCurrent()

        assertEquals(formerQuote, old.uiState.value.preview)
        assertEquals(preview(), new.uiState.value.preview)
        old.viewModelScope.cancel()
        new.viewModelScope.cancel()
    }

    @Test
    fun `submission response after logout cannot save an order refresh cart or emit navigation`() = runTest {
        val channel = com.thinking.orderapplication.config.OrderChannel.MARKET
        val delayedOrder = CompletableDeferred<Order>()
        val saved = SavedStateHandle()
        coEvery { cartRepository.getCart(channel) } returns ApiResult.Success(cart())
        coEvery { orderRepository.checkout(channel, 3, any(), any()) } coAnswers {
            ApiResult.Success(delayedOrder.await())
        }
        val old = createViewModel(saved)
        runCurrent()
        old.placeOrder()
        runCurrent()
        activeSession = null
        delayedOrder.complete(order())
        runCurrent()

        assertNull(saved.get<Long>("checkoutExistingOrderId"))
        assertNull(old.uiState.value.createdOrder)
        assertNull(old.navigationEvent.value)
        coVerify(exactly = 1) { cartRepository.getCart(channel) }
        old.viewModelScope.cancel()
    }

    @Test
    fun `publication before replacement cannot navigate after replacement or restore into that account`() = runTest {
        val channel = com.thinking.orderapplication.config.OrderChannel.MARKET
        val saved = SavedStateHandle()
        coEvery { cartRepository.getCart(channel) } returns ApiResult.Success(cart())
        coEvery { orderRepository.checkout(channel, 3, any(), any()) } returns ApiResult.Success(order())
        val old = createViewModel(saved)
        runCurrent()
        old.placeOrder()
        runCurrent()
        val event = requireNotNull(old.navigationEvent.value)
        assertEquals(event.orderId, saved.get<Long>("checkoutExistingOrderId"))

        activeSession = SessionGeneration("replacement")
        old.navigateToCreatedOrder(event) { error("Navigated from the former session") }
        old.resumePayment(event.orderId) { error("Resumed from the former session") }
        val restored = createViewModel(saved)
        runCurrent()
        assertNull(restored.navigationEvent.value)
        assertNull(restored.uiState.value.existingOrderId)
        old.viewModelScope.cancel()
        restored.viewModelScope.cancel()
    }

    @Test
    fun `submission exposes loading and prevents duplicate taps`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(emptyCart()),
        )
        val releaseCheckout = CompletableDeferred<Unit>()
        coEvery { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), any()) } coAnswers {
            releaseCheckout.await()
            ApiResult.Success(order())
        }
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        viewModel.placeOrder()
        runCurrent()

        assertTrue(viewModel.uiState.value.isPlacingOrder)
        coVerify(exactly = 1) { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), any()) }
        releaseCheckout.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
    }

    @Test
    fun `successful order stores response and refreshes cart`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(emptyCart()),
        )
        coEvery { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), any()) } returns ApiResult.Success(order())
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(order(), viewModel.uiState.value.createdOrder)
        assertTrue(viewModel.uiState.value.cart?.items?.isEmpty() == true)
        assertFalse(viewModel.uiState.value.isPlacingOrder)
        coVerify(exactly = 1) {
            orderRepository.checkout(
                com.thinking.orderapplication.config.OrderChannel.MARKET,
                3,
                null,
                BigDecimal("40.00"),
            )
        }
        coVerify(exactly = 2) { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    @Test
    fun `completed order navigation event is consumed and cannot fire again after recreation`() = runTest {
        val savedState = SavedStateHandle()
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(emptyCart()),
            ApiResult.Success(emptyCart()),
        )
        coEvery {
            orderRepository.checkout(
                com.thinking.orderapplication.config.OrderChannel.MARKET,
                3,
                any(),
                any(),
            )
        } returns ApiResult.Success(order())
        val first = createViewModel(savedState)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        first.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        val event = requireNotNull(first.navigationEvent.value)
        assertTrue(event.newOrderCreatedInProcess)
        val restoredBeforeNavigation = createViewModel(savedState)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        val restoredEvent = requireNotNull(restoredBeforeNavigation.navigationEvent.value)
        assertEquals(event.orderId, restoredEvent.orderId)
        assertFalse(restoredEvent.newOrderCreatedInProcess)
        var navigations = 0
        first.navigateToCreatedOrder(event) { navigations++ }
        first.navigateToCreatedOrder(event) { navigations++ }
        assertEquals(1, navigations)

        val restored = createViewModel(savedState)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertNull(restored.navigationEvent.value)
        assertEquals(7L, restored.uiState.value.existingOrderId)
        restored.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) {
            orderRepository.checkout(
                com.thinking.orderapplication.config.OrderChannel.MARKET,
                3,
                any(),
                any(),
            )
        }
    }

    @Test
    fun `checkout address promo instructions and payment method survive recreation`() = runTest {
        val savedState = SavedStateHandle()
        val alternate = address(id = 4, isDefault = false)
        addressFlow.value = listOf(address(), alternate)
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), any(), any()) } returns ApiResult.Success(preview())
        val first = createViewModel(savedState)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        first.selectAddress(4)
        first.updateDeliveryInstructions("Leave at reception")
        first.updateCouponInput(" demo10 ")
        first.applyCoupon()
        first.selectPaymentMethod(PaymentMethod.CASH_ON_DELIVERY)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        val restored = createViewModel(savedState)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(4L, restored.uiState.value.selectedAddressId)
        assertEquals("Leave at reception", restored.uiState.value.deliveryInstructions)
        assertEquals("DEMO10", restored.uiState.value.activeCouponCode)
        assertEquals(PaymentMethod.CASH_ON_DELIVERY, restored.uiState.value.selectedPaymentMethod)
    }

    @Test
    fun `cash on delivery selection is sent authoritatively to checkout`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(emptyCart()),
        )
        coEvery {
            orderRepository.checkout(
                com.thinking.orderapplication.config.OrderChannel.MARKET,
                3,
                any(),
                any(),
                PaymentMethod.CASH_ON_DELIVERY,
                null,
                "cod-quote",
            )
        } returns ApiResult.Success(order().copy(
            status = "CONFIRMED",
            paymentMethod = PaymentMethod.CASH_ON_DELIVERY,
        ))
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        val codPreview = preview().copy(
            quotedPaymentMethod = PaymentMethod.CASH_ON_DELIVERY.name,
            quoteVersion = "cod-quote",
            priceBreakdown = preview().priceBreakdown.copy(
                deliveryFee = BigDecimal("7.00"), payableAmount = BigDecimal("47.00"),
            ),
        )
        coEvery {
            orderRepository.preview(
                com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), null,
                PaymentMethod.CASH_ON_DELIVERY,
            )
        } returns ApiResult.Success(codPreview)
        viewModel.selectPaymentMethod(PaymentMethod.CASH_ON_DELIVERY)
        viewModel.placeOrder()
        assertNull(viewModel.uiState.value.createdOrder)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(BigDecimal("47.00"), viewModel.uiState.value.preview?.priceBreakdown?.payableAmount)
        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(PaymentMethod.CASH_ON_DELIVERY, viewModel.uiState.value.createdOrder?.paymentMethod)
        coVerify(exactly = 1) {
            orderRepository.checkout(
                com.thinking.orderapplication.config.OrderChannel.MARKET,
                3,
                null,
                BigDecimal("47.00"),
                PaymentMethod.CASH_ON_DELIVERY,
                null,
                "cod-quote",
            )
        }
    }

    @Test
    fun `coupon apply uses backend preview and checkout forwards normalized code`() = runTest {
        val discounted = preview().copy(
            priceBreakdown = preview().priceBreakdown.copy(
                discount = BigDecimal("4.00"), payableAmount = BigDecimal("36.00"),
            ),
            appliedPromotion = AppliedPromotion("FOOD10", "Food ten", "PERCENTAGE",
                BigDecimal("10"), null, BigDecimal("4.00"), "INR"),
        )
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(cart()), ApiResult.Success(emptyCart()),
        )
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(listOf(address()))
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), null) } returns ApiResult.Success(preview())
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), "FOOD10") } returns ApiResult.Success(discounted)
        coEvery { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), BigDecimal("36.00"), any(), "FOOD10") } returns ApiResult.Success(order())
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updateCouponInput(" food10 ")
        viewModel.applyCoupon()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("FOOD10", viewModel.uiState.value.preview?.appliedPromotion?.code)
        assertEquals(BigDecimal("36.00"), viewModel.uiState.value.preview?.priceBreakdown?.payableAmount)

        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, null, BigDecimal("36.00"), PaymentMethod.RAZORPAY, "FOOD10") }
    }

    @Test
    fun `stale coupon error removes it and refreshes undiscounted preview`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(listOf(address()))
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), null) } returns ApiResult.Success(preview())
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), "EXPIRED") } returns ApiResult.Error("Coupon expired", 400)
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.updateCouponInput("expired"); viewModel.applyCoupon()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.uiState.value.activeCouponCode)
        assertEquals("Coupon expired", viewModel.uiState.value.couponError)
        assertEquals(BigDecimal("40.00"), viewModel.uiState.value.preview?.priceBreakdown?.payableAmount)
    }

    @Test
    fun `minimum order failure keeps coupon retryable after cart changes`() = runTest {
        val discounted = preview().copy(
            priceBreakdown = preview().priceBreakdown.copy(
                discount = BigDecimal("4.00"), payableAmount = BigDecimal("36.00"),
            ),
            appliedPromotion = AppliedPromotion(
                "FOOD10", "Food ten", "PERCENTAGE",
                BigDecimal("10"), null, BigDecimal("4.00"), "INR",
            ),
        )
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(cart(quantity = 2, total = "498.00")),
            ApiResult.Success(cart(quantity = 3, total = "747.00")),
        )
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(listOf(address()))
        coEvery {
            orderRepository.preview(
                com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), null,
            )
        } returns ApiResult.Success(preview())
        coEvery {
            orderRepository.preview(
                com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), "FOOD10",
            )
        } returnsMany listOf(
            ApiResult.Error("Minimum order 500.00 INR required.", 400),
            ApiResult.Success(discounted),
        )
        val viewModel = CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updateCouponInput("food10")
        viewModel.applyCoupon()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertNull(viewModel.uiState.value.activeCouponCode)
        assertEquals("FOOD10", viewModel.uiState.value.couponInput)
        assertEquals("Minimum order 500.00 INR required.", viewModel.uiState.value.couponError)

        viewModel.loadLatestCart()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.applyCoupon()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("FOOD10", viewModel.uiState.value.activeCouponCode)
        assertNull(viewModel.uiState.value.couponError)
        assertEquals("FOOD10", viewModel.uiState.value.preview?.appliedPromotion?.code)
        coVerify(exactly = 2) {
            orderRepository.preview(
                com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), "FOOD10",
            )
        }
    }

    @Test
    fun `checkout freezes its explicit channel for preview and submission`() = runTest {
        var selected = com.thinking.orderapplication.config.OrderChannel.FOOD
        val resolver = object : com.thinking.orderapplication.domain.channel.ScreenOrderChannelResolver {
            override fun resolve(routeValue: String?) = selected
        }
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } returns ApiResult.Success(listOf(address()))
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.FOOD) } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(emptyCart()),
        )
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.FOOD, any(), any()) } returns ApiResult.Success(preview())
        coEvery { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.FOOD, 3, any(), any()) } returns ApiResult.Success(order())

        val viewModel = CheckoutViewModel(
            cartRepository,
            orderRepository,
            addressRepository,
            accountSession,
            androidx.lifecycle.SavedStateHandle(),
            resolver,
        )
        selected = com.thinking.orderapplication.config.OrderChannel.MARKET
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        coVerify(atLeast = 1) { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.FOOD, 3, "") }
        coVerify(exactly = 1) { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.FOOD, 3, any(), any()) }
        coVerify(exactly = 0) { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any(), any()) }
    }

    @Test
    fun `stock conflict refreshes cart and shows error`() = runTest {
        val updatedCart = cart(quantity = 1, total = "20.00")
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(updatedCart),
        )
        coEvery { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), any()) } returns
            ApiResult.Error("Not enough stock for Keyboard", 409)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(updatedCart, viewModel.uiState.value.cart)
        assertEquals(
            "Not enough stock for Keyboard",
            viewModel.uiState.value.submissionError,
        )
        assertNull(viewModel.uiState.value.createdOrder)
        coVerify(atLeast = 2) {
            orderRepository.preview(
                com.thinking.orderapplication.config.OrderChannel.MARKET,
                3,
                "",
            )
        }
    }

    @Test
    fun `network checkout error keeps reviewed cart`() = runTest {
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returns ApiResult.Success(cart())
        coEvery { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), any()) } returns
            ApiResult.Error("Unable to reach the server.", null)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(cart(), viewModel.uiState.value.cart)
        assertEquals("Unable to reach the server.", viewModel.uiState.value.submissionError)
        assertNull(viewModel.uiState.value.createdOrder)
        coVerify(exactly = 1) { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) }
    }

    @Test
    fun `backend validation failure refreshes cart and never creates success`() = runTest {
        val refreshedCart = cart(quantity = 1, total = "20.00")
        coEvery { cartRepository.getCart(com.thinking.orderapplication.config.OrderChannel.MARKET) } returnsMany listOf(
            ApiResult.Success(cart()),
            ApiResult.Success(refreshedCart),
        )
        coEvery { orderRepository.checkout(com.thinking.orderapplication.config.OrderChannel.MARKET, 3, any(), any()) } returns
            ApiResult.Error("Store is not accepting orders", 400)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(refreshedCart, viewModel.uiState.value.cart)
        assertEquals("Store is not accepting orders", viewModel.uiState.value.submissionError)
        assertNull(viewModel.uiState.value.createdOrder)
    }

    @Test
    fun `checkout cannot use a cleared address or a delayed address success`() = runTest {
        val channel = com.thinking.orderapplication.config.OrderChannel.MARKET
        coEvery { cartRepository.getCart(channel) } returns ApiResult.Success(cart())
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(3L, viewModel.uiState.value.selectedAddressId)
        assertEquals(preview(), viewModel.uiState.value.preview)

        val delayed = CompletableDeferred<ApiResult<List<Address>>>()
        coEvery { addressRepository.getAddresses() } coAnswers { delayed.await() }
        viewModel.loadAddresses()
        runCurrent()

        addressFlow.value = emptyList()
        viewModel.placeOrder()
        delayed.complete(ApiResult.Success(listOf(address())))
        runCurrent()

        assertNull(viewModel.uiState.value.selectedAddressId)
        assertNull(viewModel.uiState.value.preview)
        assertTrue(viewModel.uiState.value.addresses.isEmpty())
        coVerify(exactly = 0) {
            orderRepository.checkout(channel, any(), any(), any(), any(), any(), any())
        }

        addressFlow.value = listOf(address(id = 7))
        runCurrent()
        assertEquals(7L, viewModel.uiState.value.selectedAddressId)
        assertEquals(preview(), viewModel.uiState.value.preview)
    }

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()): CheckoutViewModel {
        every { addressRepository.addresses } returns addressFlow
        coEvery { addressRepository.getAddresses() } answers { ApiResult.Success(addressFlow.value) }
        coEvery { orderRepository.preview(com.thinking.orderapplication.config.OrderChannel.MARKET, any(), any()) } returns ApiResult.Success(preview())
        return CheckoutViewModel(cartRepository, orderRepository, addressRepository, accountSession, savedStateHandle)
    }

    @Test
    fun `stale COD refresh preserves cart and requires explicit online selection`() = runTest {
        val channel = com.thinking.orderapplication.config.OrderChannel.MARKET
        coEvery { cartRepository.getCart(channel) } returns ApiResult.Success(cart())
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        coEvery { orderRepository.preview(channel, 3, any(), null, PaymentMethod.CASH_ON_DELIVERY) } returnsMany listOf(
            ApiResult.Success(preview().copy(quotedPaymentMethod = "CASH_ON_DELIVERY", quoteVersion = "cash")),
            ApiResult.Success(preview().copy(availablePaymentMethods = listOf("RAZORPAY"),
                quotedPaymentMethod = "RAZORPAY", quoteVersion = "online", codAvailabilityReason = "GLOBAL_DISABLED")),
        )
        coEvery { orderRepository.checkout(channel, 3, null, BigDecimal("40.00"),
            PaymentMethod.CASH_ON_DELIVERY, null, "cash") } returns ApiResult.Error("COD disabled", 409, "GLOBAL_DISABLED")
        viewModel.selectPaymentMethod(PaymentMethod.CASH_ON_DELIVERY)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.placeOrder()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(cart(), viewModel.uiState.value.cart)
        assertEquals(PaymentMethod.CASH_ON_DELIVERY, viewModel.uiState.value.selectedPaymentMethod)
        assertEquals(listOf("RAZORPAY"), viewModel.uiState.value.preview?.availablePaymentMethods)
        viewModel.placeOrder()
        coVerify(exactly = 0) { orderRepository.checkout(channel, any(), any(), any(), PaymentMethod.RAZORPAY, any(), any()) }
    }

    private fun preview() = CheckoutPreview(
        "Store", StoreType.MARKET, emptyList(), null,
        OrderPriceBreakdown(BigDecimal("40.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal("40.00")),
        20, listOf("RAZORPAY", "CASH_ON_DELIVERY"),
    )

    private fun address(id: Long = 3, isDefault: Boolean = true) = Address(
        id,
        "Amit",
        "9999999999",
        "Street",
        null,
        "Pune",
        "MH",
        "411001",
        "India",
        "HOME",
        isDefault,
        null,
        null,
    )

    private fun cart(quantity: Int = 2, total: String = "40.00") = Cart(
        id = 2,
        items = listOf(
            CartItem(
                id = 4,
                productId = 10,
                productName = "Keyboard",
                price = BigDecimal("20.00"),
                quantity = quantity,
                total = BigDecimal(total),
            ),
        ),
        totalAmount = BigDecimal(total),
    )

    private fun emptyCart() = Cart(null, emptyList(), BigDecimal.ZERO)

    private fun order() = Order(
        id = 7,
        orderNumber = "ORD-123",
        status = "CREATED",
        totalAmount = BigDecimal("40.00"),
        createdAt = "2026-07-30T20:30:00",
        items = listOf(OrderItem("Keyboard", 2, BigDecimal("20.00"))),
    )
}
