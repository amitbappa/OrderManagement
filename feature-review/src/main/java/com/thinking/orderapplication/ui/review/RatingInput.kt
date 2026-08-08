package com.thinking.orderapplication.ui.review

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@Composable
fun RatingInput(
    rating: Int,
    enabled: Boolean,
    onRatingSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier) {
        (ReviewsViewModel.MIN_RATING..ReviewsViewModel.MAX_RATING).forEach { value ->
            TextButton(
                onClick = { onRatingSelected(value) },
                enabled = enabled,
                modifier = Modifier.semantics {
                    contentDescription = "Rate $value out of 5"
                },
            ) {
                Text(if (value <= rating) "★" else "☆")
            }
        }
    }
}
