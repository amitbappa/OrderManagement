package com.thinking.orderapplication.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.thinking.orderapplication.core.ui.R
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

/** The single presentation of the shared repository-backed Customer cart count. */
@Composable
fun CartTopBarAction(
    itemCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bazaarilla: Boolean = false,
) {
    val safeCount = itemCount.coerceAtLeast(0)
    val description = if (safeCount == 0) {
        stringResource(R.string.cart)
    } else {
        pluralStringResource(R.plurals.cart_item_count, safeCount, safeCount)
    }
    if (bazaarilla) {
        BazaarillaOutlinedAction(onClick, modifier.size(BazaarillaDesign.touchTarget)) {
            Box(contentAlignment = Alignment.Center) {
                CartBadgeIcon(safeCount, description, MaterialTheme.colorScheme.primary, outlined = true)
            }
        }
    } else {
        IconButton(onClick = onClick, modifier = modifier) {
            CartBadgeIcon(safeCount, description)
        }
    }
}

@Composable
fun CartBadgeIcon(
    itemCount: Int,
    contentDescription: String?,
    badgeColor: Color = MaterialTheme.colorScheme.error,
    outlined: Boolean = false,
) {
    BadgedBox(
        badge = {
            if (itemCount > 0) {
                Badge(containerColor = badgeColor) { Text(if (itemCount > 99) "99+" else itemCount.toString()) }
            }
        },
    ) {
        Icon(if (outlined) Icons.Outlined.ShoppingCart else Icons.Filled.ShoppingCart, contentDescription = contentDescription)
    }
}
