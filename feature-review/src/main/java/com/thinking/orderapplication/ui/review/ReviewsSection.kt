package com.thinking.orderapplication.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.ErrorContent
import com.thinking.orderapplication.ui.common.BazaarillaSecondaryButton
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
fun ReviewsSectionRoute(
    viewModel: ReviewsViewModel = hiltViewModel(),
    bazaarilla: Boolean = false,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReviewsSection(
        state = state,
        onRetry = { viewModel.loadReviews() },
        onRefresh = { viewModel.loadReviews(refresh = true) },
        onStartCreate = viewModel::startCreate,
        onStartEdit = viewModel::startEdit,
        onRatingSelected = viewModel::selectRating,
        onCommentChanged = viewModel::updateComment,
        onSubmit = viewModel::submitReview,
        onCancelEditor = viewModel::cancelEditor,
        onRequestDelete = viewModel::requestDelete,
        onDismissDelete = viewModel::dismissDelete,
        onConfirmDelete = viewModel::confirmDelete,
        bazaarilla = bazaarilla,
    )
}

@Composable
fun ReviewsSection(
    state: ReviewsUiState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onStartCreate: () -> Unit,
    onStartEdit: (com.thinking.orderapplication.domain.model.Review) -> Unit,
    onRatingSelected: (Int) -> Unit,
    onCommentChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancelEditor: () -> Unit,
    onRequestDelete: (com.thinking.orderapplication.domain.model.Review) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    bazaarilla: Boolean = false,
) {
    HorizontalDivider(Modifier.padding(vertical = 20.dp))
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Reviews", style = MaterialTheme.typography.titleLarge)
        if (state.isUnavailable) {
            state.errorMessage?.let { ErrorContent(it) }
            TextButton(onClick = onRetry, enabled = !state.isLoading && !state.isRefreshing) {
                Text("Retry reviews")
            }
            return@Column
        }
        state.summary?.let {
            Text("Average rating: ${it.averageRating} / 5")
            Text("Reviews: ${it.reviewCount}")
        }
        state.successMessage?.let {
            Text(it, color = if (bazaarilla) BazaarillaDesign.statusSuccess else MaterialTheme.colorScheme.primary)
        }
        state.errorMessage?.let { ErrorContent(it) }

        when {
            state.isLoading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            state.summary == null -> if (bazaarilla) BazaarillaSecondaryButton(onClick = onRetry) { Text("Retry reviews") }
                else Button(onClick = onRetry) { Text("Retry reviews") }
            state.summary.reviews.isEmpty() -> Text("No reviews yet.")
        }

        if (state.isEditorVisible) {
            ReviewForm(
                state,
                onRatingSelected,
                onCommentChanged,
                onSubmit,
                onCancelEditor,
            )
        } else if (state.summary != null) {
            val enabled = !state.isRefreshing && state.deletingReviewId == null
            if (bazaarilla) BazaarillaSecondaryButton(onStartCreate, Modifier.fillMaxWidth(), enabled) { Text("Write a review") }
            else Button(
                onClick = onStartCreate,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Write a review")
            }
        }

        state.summary?.reviews?.forEach { review ->
            ReviewCard(
                review = review,
                isOwned = review.userId == state.currentUserId,
                isDeleting = review.id == state.deletingReviewId,
                onEdit = { onStartEdit(review) },
                onDelete = { onRequestDelete(review) },
            )
        }
        if (state.summary != null) {
            TextButton(
                onClick = onRefresh,
                enabled = !state.isLoading && !state.isRefreshing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.isRefreshing) "Refreshing…" else "Refresh reviews")
            }
        }
    }

    state.reviewPendingDelete?.takeUnless { state.isUnavailable }?.let {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Delete review?") },
            text = { Text("This review will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) { Text("Cancel") }
            },
        )
    }
}
