package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.ui.common.CartTopBarAction
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerHomeRoute(
    applicationName: String,
    deliveryAddress: String,
    onDeliveryAddress: () -> Unit,
    onBrowse: (OrderChannel) -> Unit,
    onSearch: (OrderChannel) -> Unit,
    cartItemCount: Int,
    onCart: () -> Unit,
    onBottomBarVisibilityChange: (Boolean) -> Unit = {},
) {
    var selectedChannel by rememberSaveable { mutableStateOf(OrderChannel.FOOD) }
    val listState = rememberLazyListState()

    LaunchedEffect(listState) {
        var previousIndex = 0
        var previousOffset = 0
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                listState.isScrollInProgress,
            )
        }
            .distinctUntilChanged()
            .collect { (index, offset, isScrollInProgress) ->
                val nearTop = index == 0 && offset < 32
                val scrollingDown = index > previousIndex || index == previousIndex && offset > previousOffset
                when {
                    nearTop -> onBottomBarVisibilityChange(true)
                    isScrollInProgress -> onBottomBarVisibilityChange(!scrollingDown)
                }
                previousIndex = index
                previousOffset = offset
            }
    }
    DisposableEffect(Unit) {
        onDispose { onBottomBarVisibilityChange(true) }
    }

    val content = remember(selectedChannel) { commerceContent(selectedChannel) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(applicationName) },
                actions = { CartTopBarAction(cartItemCount, onCart) },
            )
        },
    ) { scaffoldPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(scaffoldPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                DeliveryHeader(
                    address = deliveryAddress,
                    onClick = onDeliveryAddress,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item {
                CommerceModeSelector(
                    selected = selectedChannel,
                    onSelect = { selectedChannel = it },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item {
                ScopedSearchBar(
                    channel = selectedChannel,
                    onClick = { onSearch(selectedChannel) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item(key = "categories-${selectedChannel.name}") {
                CategoryRow(content.categories) { onBrowse(selectedChannel) }
            }
            item { SponsoredSection(content.sponsored) { onBrowse(selectedChannel) } }
            item { OfferSection(content.offers) { onBrowse(selectedChannel) } }
            item { PopularSection(content.popular) { onBrowse(selectedChannel) } }
            item {
                OrderAgainSection(
                    message = content.orderAgain,
                    onBrowse = { onBrowse(selectedChannel) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun DeliveryHeader(address: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = "Delivery address" },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Deliver to", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun CommerceModeSelector(selected: OrderChannel, onSelect: (OrderChannel) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(OrderChannel.FOOD to "Food", OrderChannel.MARKET to "Market").forEach { (channel, label) ->
            FilterChip(
                selected = selected == channel,
                onClick = { onSelect(channel) },
                label = { Text(label) },
                leadingIcon = {
                    CustomerChannelIcon(channel, null, Modifier.size(20.dp))
                },
                modifier = Modifier.weight(1f).semantics { contentDescription = "$label mode" },
            )
        }
    }
}

@Composable
private fun ScopedSearchBar(channel: OrderChannel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val placeholder = if (channel == OrderChannel.FOOD) {
        "Search restaurants or dishes"
    } else {
        "Search groceries or products"
    }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CategoryRow(categories: List<String>, onCategory: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Browse categories", modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(categories, key = { it }) { category ->
                Column(
                    modifier = Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable { onCategory(category) }
                        .padding(vertical = 6.dp).semantics { role = Role.Button },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.size(52.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            category.take(1),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Text(category, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SponsoredSection(items: List<PromoItem>, onView: (PromoItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Sponsored near you", modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.title }) { item ->
                Card(
                    modifier = Modifier.width(250.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CustomerChannelIcon(item.channel, null, Modifier.size(24.dp), MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                Text("Sponsored", Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { onView(item) }, contentPadding = PaddingValues(0.dp)) { Text("View") }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferSection(items: List<PromoItem>, onViewAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Offers for you", Modifier.padding(horizontal = 16.dp), "View all", onViewAll)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.title }) { item ->
                Surface(
                    modifier = Modifier.width(190.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun PopularSection(items: List<PromoItem>, onView: (PromoItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Popular near you", modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.title }) { item ->
                Card(onClick = { onView(item) }, modifier = Modifier.width(210.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.fillMaxWidth().height(76.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CustomerChannelIcon(item.channel, null, Modifier.size(30.dp), MaterialTheme.colorScheme.primary)
                        }
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderAgainSection(message: String, onBrowse: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Order again", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onBrowse) { Text("Browse") }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        action?.let { TextButton(onClick = onAction) { Text(it) } }
    }
}

private data class PromoItem(val title: String, val subtitle: String, val channel: OrderChannel)

private data class CommerceContent(
    val categories: List<String>,
    val sponsored: List<PromoItem>,
    val offers: List<PromoItem>,
    val popular: List<PromoItem>,
    val orderAgain: String,
)

private fun commerceContent(channel: OrderChannel): CommerceContent = if (channel == OrderChannel.FOOD) {
    CommerceContent(
        categories = listOf("Biryani", "Pizza", "Bengali", "Chinese", "Burger", "Desserts"),
        sponsored = listOf(
            PromoItem("Kitchen Street", "Free delivery on selected meals", channel),
            PromoItem("Biryani House", "Popular combos available today", channel),
        ),
        offers = listOf(
            PromoItem("Meal deals", "Save on selected restaurant orders", channel),
            PromoItem("Quick bites", "Offers on snacks and beverages", channel),
        ),
        popular = listOf(
            PromoItem("Local favourites", "Well-rated restaurants nearby", channel),
            PromoItem("Fast delivery", "Meals prepared for a quicker dispatch", channel),
        ),
        orderAgain = "Your recent restaurant orders will appear here.",
    )
} else {
    CommerceContent(
        categories = listOf("Vegetables", "Fruits", "Fish & Meat", "Dairy", "Snacks", "Beverages"),
        sponsored = listOf(
            PromoItem("Daily Basket", "Everyday essentials from a nearby store", channel),
            PromoItem("Fresh Market", "Fresh produce and household staples", channel),
        ),
        offers = listOf(
            PromoItem("Pantry savings", "Offers on selected household essentials", channel),
            PromoItem("Fresh picks", "Seasonal produce offers", channel),
        ),
        popular = listOf(
            PromoItem("Weekly essentials", "Frequently purchased groceries", channel),
            PromoItem("Neighbourhood stores", "Popular markets near your address", channel),
        ),
        orderAgain = "Your recent grocery and market orders will appear here.",
    )
}
