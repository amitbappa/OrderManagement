package com.thinking.orderapplication.ui.review

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.MainDispatcherRule
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.common.ApiErrorKind
import com.thinking.orderapplication.domain.model.ProductReviewSummary
import com.thinking.orderapplication.domain.model.Review
import com.thinking.orderapplication.domain.model.UserProfile
import com.thinking.orderapplication.domain.repository.AuthRepository
import com.thinking.orderapplication.domain.repository.ReviewRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val reviewRepository: ReviewRepository = mockk()
    private val authRepository: AuthRepository = mockk()

    @Test
    fun `initial reviews and ownership profile load`() = runTest {
        stubInitial()
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isLoading)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(summary(), viewModel.uiState.value.summary)
        assertEquals(2L, viewModel.uiState.value.currentUserId)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `empty reviews and load error are represented with retry`() = runTest {
        coEvery { authRepository.getMyProfile() } returns ApiResult.Success(profile())
        coEvery { reviewRepository.getProductReviews(5) } returnsMany listOf(
            ApiResult.Error("Unable to reach the server."),
            ApiResult.Success(summary(emptyList())),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Unable to reach the server.", viewModel.uiState.value.errorMessage)

        viewModel.loadReviews()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.summary?.reviews?.isEmpty() == true)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `unavailable reviews differ from a successful empty list and can recover`() = runTest {
        coEvery { authRepository.getMyProfile() } returns ApiResult.Success(profile())
        coEvery { reviewRepository.getProductReviews(5) } returnsMany listOf(
            ApiResult.Error("Reviews are unavailable on this connection.", 404, kind = ApiErrorKind.FEATURE_UNAVAILABLE),
            ApiResult.Success(summary(emptyList())),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertNull(viewModel.uiState.value.summary)
        viewModel.startCreate()
        assertFalse(viewModel.uiState.value.isEditorVisible)

        viewModel.loadReviews()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.summary?.reviews?.isEmpty() == true)
    }

    @Test
    fun `rating validation prevents submission`() = runTest {
        stubInitial()
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.startCreate()
        viewModel.submitReview()

        assertEquals("Select a rating from 1 to 5.", viewModel.uiState.value.ratingError)
        coVerify(exactly = 0) { reviewRepository.createReview(any(), any(), any()) }
    }

    @Test
    fun `create prevents duplicate taps refreshes summary and reports success`() = runTest {
        coEvery { authRepository.getMyProfile() } returns ApiResult.Success(profile())
        coEvery { reviewRepository.getProductReviews(5) } returnsMany listOf(
            ApiResult.Success(summary()),
            ApiResult.Success(summary(listOf(review(), review(8, 3)))),
        )
        val release = CompletableDeferred<Unit>()
        coEvery { reviewRepository.createReview(5, 5, "Great") } coAnswers {
            release.await()
            ApiResult.Success(review(8, 2))
        }
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.startCreate()
        viewModel.selectRating(5)
        viewModel.updateComment("Great")

        viewModel.submitReview()
        viewModel.submitReview()
        runCurrent()

        assertTrue(viewModel.uiState.value.isSubmitting)
        coVerify(exactly = 1) { reviewRepository.createReview(5, 5, "Great") }
        release.complete(Unit)
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Review submitted.", viewModel.uiState.value.successMessage)
        assertEquals(2, viewModel.uiState.value.summary?.reviews?.size)
    }

    @Test
    fun `delivered-order duplicate and unavailable errors preserve editor input`() = runTest {
        stubInitial()
        coEvery { reviewRepository.createReview(5, 4, "Waiting") } returnsMany listOf(
            ApiResult.Error("You can review only products from delivered orders", 400),
            ApiResult.Error("You have already reviewed this product", 409),
            ApiResult.Error("Reviews are unavailable on this connection.", 404, kind = ApiErrorKind.FEATURE_UNAVAILABLE),
        )
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        viewModel.startCreate()
        viewModel.selectRating(4)
        viewModel.updateComment("Waiting")

        viewModel.submitReview()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(
            "You can review only products from delivered orders",
            viewModel.uiState.value.errorMessage,
        )
        assertEquals("Waiting", viewModel.uiState.value.comment)

        viewModel.submitReview()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(
            "You have already reviewed this product",
            viewModel.uiState.value.errorMessage,
        )

        viewModel.submitReview()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Reviews are unavailable on this connection.", viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.isEditorVisible)
        assertFalse(viewModel.uiState.value.isSubmitting)
        assertEquals("Waiting", viewModel.uiState.value.comment)
        assertEquals(summary(), viewModel.uiState.value.summary)
        assertNull(viewModel.uiState.value.successMessage)
    }

    @Test
    fun `only owned review can enter edit and successful update refreshes`() = runTest {
        coEvery { authRepository.getMyProfile() } returns ApiResult.Success(profile())
        coEvery { reviewRepository.getProductReviews(5) } returnsMany listOf(
            ApiResult.Success(summary()),
            ApiResult.Success(summary()),
        )
        coEvery { reviewRepository.updateReview(7, 4, "Updated") } returns
            ApiResult.Success(review().copy(rating = 4, comment = "Updated"))
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.startEdit(review(userId = 99))
        assertFalse(viewModel.uiState.value.isEditorVisible)

        viewModel.startEdit(review())
        viewModel.selectRating(4)
        viewModel.updateComment("Updated")
        viewModel.submitReview()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Review updated.", viewModel.uiState.value.successMessage)
        coVerify(exactly = 1) { reviewRepository.updateReview(7, 4, "Updated") }
    }

    @Test
    fun `failed update preserves review and editor input without false success`() = runTest {
        stubInitial()
        coEvery { reviewRepository.updateReview(7, 4, "Updated") } returns
            ApiResult.Error("Update rejected", 403)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.startEdit(review())
        viewModel.selectRating(4)
        viewModel.updateComment("Updated")
        viewModel.submitReview()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(review()), viewModel.uiState.value.summary?.reviews)
        assertTrue(viewModel.uiState.value.isEditorVisible)
        assertEquals(7L, viewModel.uiState.value.editingReviewId)
        assertEquals(4, viewModel.uiState.value.rating)
        assertEquals("Updated", viewModel.uiState.value.comment)
        assertEquals("Update rejected", viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.successMessage)
    }

    @Test
    fun `owned delete requires confirmation and refreshes after success`() = runTest {
        coEvery { authRepository.getMyProfile() } returns ApiResult.Success(profile())
        coEvery { reviewRepository.getProductReviews(5) } returnsMany listOf(
            ApiResult.Success(summary()),
            ApiResult.Success(summary(emptyList())),
        )
        coEvery { reviewRepository.deleteReview(7) } returns ApiResult.Success(Unit)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.requestDelete(review())
        assertEquals(7L, viewModel.uiState.value.reviewPendingDelete?.id)
        viewModel.confirmDelete()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals("Review deleted.", viewModel.uiState.value.successMessage)
        assertTrue(viewModel.uiState.value.summary?.reviews?.isEmpty() == true)
    }

    @Test
    fun `failed delete preserves review without false success`() = runTest {
        stubInitial()
        coEvery { reviewRepository.deleteReview(7) } returns
            ApiResult.Error("Delete rejected", 403)
        val viewModel = createViewModel()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        viewModel.requestDelete(review())
        viewModel.confirmDelete()
        mainDispatcherRule.testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf(review()), viewModel.uiState.value.summary?.reviews)
        assertNull(viewModel.uiState.value.deletingReviewId)
        assertEquals("Delete rejected", viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.successMessage)
    }

    private fun stubInitial() {
        coEvery { reviewRepository.getProductReviews(5) } returns ApiResult.Success(summary())
        coEvery { authRepository.getMyProfile() } returns ApiResult.Success(profile())
    }

    private fun createViewModel() = ReviewsViewModel(
        SavedStateHandle(mapOf(ReviewsViewModel.PRODUCT_ID_KEY to 5L)),
        reviewRepository,
        authRepository,
    )

    private fun profile() = UserProfile(
        id = 2,
        name = "Amit",
        phone = "9999999999",
        email = "amit@example.com",
        role = "USER",
        createdAt = "2026-07-30T13:30:00",
        updatedAt = null,
    )

    private fun summary(reviews: List<Review> = listOf(review())) =
        ProductReviewSummary(5, if (reviews.isEmpty()) 0.0 else 5.0, reviews.size.toLong(), reviews)

    private fun review(id: Long = 7, userId: Long = 2) = Review(
        id,
        5,
        userId,
        "Amit",
        5,
        "Excellent",
        "2026-07-30T13:30:00",
        "2026-07-30T13:30:00",
    )
}
