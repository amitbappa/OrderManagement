package com.thinking.orderapplication.ui.review

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.domain.model.Review

@Composable
fun ReviewCard(
    review: Review,
    isOwned: Boolean,
    isDeleting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(review.userName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "★".repeat(review.rating) + "☆".repeat(5 - review.rating),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
            review.comment?.takeIf(String::isNotBlank)?.let {
                Text(it, modifier = Modifier.padding(top = 8.dp))
            }
            formatReviewDate(review.createdAt)?.let {
                Text(it, modifier = Modifier.padding(top = 8.dp))
            }
            if (review.createdAt != review.updatedAt && review.updatedAt != null) {
                Text("Edited", style = MaterialTheme.typography.labelSmall)
            }
            if (isOwned) {
                Row {
                    TextButton(onClick = onEdit, enabled = !isDeleting) {
                        Text("Edit")
                    }
                    TextButton(onClick = onDelete, enabled = !isDeleting) {
                        Text(if (isDeleting) "Deleting…" else "Delete")
                    }
                }
            }
        }
    }
}
