package com.thinking.orderapplication.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.thinking.orderapplication.core.ui.R

/** The single presentation of the shared repository-backed Customer cart count. */
@Composable
fun CartTopBarAction(
    itemCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeCount = itemCount.coerceAtLeast(0)
    val description = if (safeCount == 0) {
        stringResource(R.string.cart)
    } else {
        pluralStringResource(R.plurals.cart_item_count, safeCount, safeCount)
    }
    IconButton(onClick = onClick, modifier = modifier) {
        BadgedBox(
            badge = {
                if (safeCount > 0) {
                    Badge { Text(if (safeCount > 99) "99+" else safeCount.toString()) }
                }
            },
        ) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = description)
        }
    }
}
