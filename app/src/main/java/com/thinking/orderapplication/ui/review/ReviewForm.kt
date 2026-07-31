package com.thinking.orderapplication.ui.review

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.ui.common.ErrorContent

@Composable
fun ReviewForm(
    state: ReviewsUiState,
    onRatingSelected: (Int) -> Unit,
    onCommentChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(if (state.editingReviewId == null) "Add review" else "Edit review")
        RatingInput(
            rating = state.rating,
            enabled = !state.isSubmitting,
            onRatingSelected = onRatingSelected,
        )
        state.ratingError?.let { ErrorContent(it) }
        OutlinedTextField(
            value = state.comment,
            onValueChange = onCommentChanged,
            enabled = !state.isSubmitting,
            label = { Text("Comment (optional)") },
            supportingText = {
                Text("${state.comment.length}/${ReviewsViewModel.MAX_COMMENT_LENGTH}")
            },
            minLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )
        state.commentError?.let { ErrorContent(it) }
        Button(
            onClick = onSubmit,
            enabled = !state.isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator()
            } else {
                Text(if (state.editingReviewId == null) "Submit review" else "Save review")
            }
        }
        TextButton(
            onClick = onCancel,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Cancel")
        }
    }
}
