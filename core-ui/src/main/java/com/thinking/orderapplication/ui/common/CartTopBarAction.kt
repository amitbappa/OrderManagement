package com.thinking.orderapplication.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    inlineBadge: Boolean = false,
) {
    val safeCount = itemCount.coerceAtLeast(0)
    val description = if (safeCount == 0) {
        stringResource(R.string.cart)
    } else {
        pluralStringResource(R.plurals.cart_item_count, safeCount, safeCount)
    }
    // The fixed icon button can clip a scaled badge. Allow a header with
    // horizontal room to keep the count inside the same accessible action.
    if (inlineBadge && safeCount > 0) {
        Row(
            modifier.sizeIn(minWidth = BazaarillaDesign.touchTarget, minHeight = BazaarillaDesign.touchTarget)
                .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (bazaarilla) Icons.Outlined.ShoppingCart else Icons.Filled.ShoppingCart, description)
            Box(
                Modifier.clearAndSetSemantics {}
                    .background(if (bazaarilla) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    cartBadgeText(safeCount),
                    modifier = Modifier.testTag("cart-badge"),
                    color = if (bazaarilla) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError,
                    style = if (bazaarilla) MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr)
                        else MaterialTheme.typography.labelMedium,
                )
            }
        }
    } else if (bazaarilla) {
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
    inlineBadge: Boolean = false,
) {
    val icon = if (outlined) Icons.Outlined.ShoppingCart else Icons.Filled.ShoppingCart
    if (inlineBadge && itemCount > 0) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = contentDescription)
            Box(Modifier.clearAndSetSemantics {}.background(badgeColor, CircleShape).padding(horizontal = 4.dp, vertical = 2.dp)) {
                Text(cartBadgeText(itemCount), Modifier.testTag("cart-badge"),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                    maxLines = 1, softWrap = false)
            }
        }
        return
    }
    BadgedBox(
        badge = {
            if (itemCount > 0) {
                Badge(containerColor = badgeColor) {
                    Text(cartBadgeText(itemCount), Modifier.testTag("cart-badge"),
                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr))
                }
            }
        },
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}

@Composable
fun cartNavigationIconWidth(count: Int): Dp {
    if (!useInlineCartNavigationBadge(count)) return BazaarillaDesign.touchTarget
    val style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr)
    val width = rememberTextMeasurer().measure(cartBadgeText(count), style, softWrap = false).size.width
    return with(LocalDensity.current) { width.toDp() } + 24.dp + 2.dp + 8.dp
}

@Composable
fun useInlineCartNavigationBadge(count: Int): Boolean = count >= 10 || count > 0 && LocalDensity.current.fontScale > 1.15f

private fun cartBadgeText(count: Int) = if (count > 99) "99+" else count.toString()
