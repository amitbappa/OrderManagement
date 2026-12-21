package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.feature.home.R
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

class HomeMenuActions(val onProfile: () -> Unit, val onWishlist: () -> Unit)

@Composable
internal fun HomeMasthead(
    selectedChannel: OrderChannel,
    onSelectChannel: (OrderChannel) -> Unit,
    onAddress: () -> Unit,
    menuActions: HomeMenuActions?,
) {
    var menuOpen by remember(selectedChannel, menuActions != null) { mutableStateOf(false) }
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (menuActions != null) {
                IconButton(onClick = { menuOpen = true }, Modifier.size(BazaarillaDesign.touchTarget)) {
                    Icon(Icons.Outlined.Menu, contentDescription = stringResource(R.string.home_open_menu))
                }
            }
            Text(stringResource(R.string.home_brand_name), style = MaterialTheme.typography.headlineSmall)
        }
        HomeChannelSwitch(selectedChannel, onSelectChannel)
    }
    if (menuOpen && menuActions != null) {
        HomeMenu(
            onClose = { menuOpen = false },
            onProfile = menuActions.onProfile,
            onAddresses = onAddress,
            onWishlist = menuActions.onWishlist,
        )
    }
}

@Composable
internal fun HomeChannelSwitch(selectedChannel: OrderChannel, onSelect: (OrderChannel) -> Unit) {
    Surface(
        shape = BazaarillaDesign.cardShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
    ) {
        val controls: @Composable () -> Unit = {
            listOf(OrderChannel.FOOD, OrderChannel.MARKET).forEach { channel ->
                val selected = selectedChannel == channel
                val spokenLabel = stringResource(if (channel == OrderChannel.FOOD) R.string.home_food else R.string.home_market)
                val description = stringResource(R.string.home_mode_description, spokenLabel)
                val label = stringResource(if (channel == OrderChannel.FOOD) R.string.home_food_uppercase else R.string.home_market_uppercase)
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = BazaarillaDesign.controlShape,
                    modifier = Modifier.clip(BazaarillaDesign.controlShape)
                        .selectable(selected = selected, onClick = { onSelect(channel) }, role = Role.RadioButton)
                        .semantics { contentDescription = description },
                ) {
                    Row(
                        Modifier.heightIn(min = BazaarillaDesign.touchTarget).padding(horizontal = BazaarillaDesign.spacingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CustomerChannelIcon(
                            channel, contentDescription = null, Modifier.size(BazaarillaDesign.compactIconSize),
                        )
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        val group = Modifier.selectableGroup().padding(horizontal = BazaarillaDesign.spacingExtraSmall)
        val gap = Arrangement.spacedBy(BazaarillaDesign.spacingExtraSmall)
        FlowRow(group, horizontalArrangement = gap) { controls() }
    }
}

@Composable
private fun HomeMenu(onClose: () -> Unit, onProfile: () -> Unit, onAddresses: () -> Unit, onWishlist: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        Surface(shape = BazaarillaDesign.cardShape, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.home_navigation), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onClose, modifier = Modifier.size(BazaarillaDesign.touchTarget)) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.home_close_menu))
                    }
                }
                val destinations = listOf(
                    Triple(R.string.home_menu_profile, Icons.Filled.Person, onProfile),
                    Triple(R.string.home_menu_addresses, Icons.Filled.LocationOn, onAddresses),
                    Triple(R.string.home_menu_wishlist, Icons.Filled.FavoriteBorder, onWishlist),
                )
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    destinations.forEach { (title, icon, navigate) ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Surface(onClick = { onClose(); navigate() }, color = MaterialTheme.colorScheme.surface) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = BazaarillaDesign.touchTarget).padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(icon, contentDescription = null)
                                Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}
