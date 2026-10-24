package com.thinking.orderapplication.ui.navigation

import androidx.lifecycle.SavedStateHandle
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.domain.model.*
import com.thinking.orderapplication.domain.repository.StoreRepository
import java.util.Locale
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class GlobalDiscoveryState(
    val metadata: DiscoveryMetadata? = null,
    val categoryKey: String = "all",
    val kind: DiscoveryResultKind = DiscoveryResultKind.RESTAURANTS,
    val dishes: List<DiscoveryDish> = emptyList(),
    val restaurants: List<DiscoveryRestaurant> = emptyList(),
    val ready: Boolean = false,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val appending: Boolean = false,
    val hasNext: Boolean = false,
    val partial: Boolean = false,
    val error: String? = null,
    val errorCode: String? = null,
    val removedCategory: String? = null,
) {
    val queryKey: String get() = "global:$categoryKey:${kind.name}"
    val selectedCategory: DiscoveryCategory? get() = metadata?.categories?.firstOrNull { it.key == categoryKey }
}

/** Home query state only. All catalog membership, prices and pagination remain server-owned. */
internal class GlobalHomeDiscovery(
    private val repository: StoreRepository,
    private val saved: SavedStateHandle,
    private val scope: CoroutineScope,
    private val publish: (GlobalDiscoveryState) -> Unit,
    private val disabled: () -> Unit,
) {
    private data class Query(val key: String, val kind: DiscoveryResultKind) {
        val savedKey get() = "$key|${kind.name}"
    }
    private data class Entry(
        val dishes: List<DiscoveryDish> = emptyList(),
        val restaurants: List<DiscoveryRestaurant> = emptyList(),
        val pages: Int = 0, val cursor: String? = null, val hasNext: Boolean = false,
        val partial: Boolean = false, val ready: Boolean = false,
    )
    // LRU bounds inactive query count. Large active lists are driven solely by explicit Load More.
    private val cache = linkedMapOf<Query, Entry>()
    private val overrides = saved.get<ArrayList<String>>("globalFoodKinds").orEmpty().mapNotNull {
        val parts = it.split('|')
        runCatching { parts[0] to DiscoveryResultKind.valueOf(parts[1]) }.getOrNull()
    }.toMap().toMutableMap()
    private val restorePages = saved.get<ArrayList<String>>("globalFoodPages").orEmpty().mapNotNull {
        val parts = it.split('|')
        runCatching { Query(parts[0], DiscoveryResultKind.valueOf(parts[1])) to parts[2].toInt().coerceAtLeast(1) }.getOrNull()
    }.toMap().toMutableMap()
    private var state = GlobalDiscoveryState(categoryKey = saved["globalFoodCategory"] ?: "all")
    private var active = false
    private var generation = 0L
    private var job: Job? = null
    private var metadataNeeded = true
    private var lastAppend = false
    private var lastRestart = false

    fun activate(channel: OrderChannel) {
        active = channel == OrderChannel.FOOD
        if (!active) {
            generation++
            job?.cancel()
            job = null
            state = state.copy(loading = !state.ready, refreshing = false, appending = false)
            publish(state)
        } else if (job?.isActive != true) {
            if (metadataNeeded) metadata() else if (!state.ready) load() else publish(state)
        }
    }

    fun selectCategory(key: String) {
        val category = state.metadata?.categories?.firstOrNull { it.key == key } ?: return
        if (key == state.categoryKey) return
        state = state.copy(removedCategory = null)
        choose(category)
        load()
    }

    fun selectKind(kind: DiscoveryResultKind) {
        val category = state.selectedCategory ?: return
        if (kind !in category.supportedResultKinds || kind == state.kind) return
        overrides[category.key] = kind
        saved["globalFoodKinds"] = ArrayList(overrides.map { "${it.key}|${it.value.name}" })
        state = state.copy(kind = kind, removedCategory = null)
        load()
    }

    fun retry() {
        if (!active || job?.isActive == true) return
        when {
            metadataNeeded || state.errorCode in setOf("DISCOVERY_QUERY_CHANGED", "DISCOVERY_CATEGORY_RETIRED", "DISCOVERY_CATEGORY_NOT_FOUND", "UNSUPPORTED_DISCOVERY_RESULT_KIND") -> metadata()
            state.errorCode in setOf("INVALID_DISCOVERY_CURSOR", "DISCOVERY_CURSOR_EXPIRED") -> load(restart = true)
            lastAppend -> load(append = true)
            (state.partial && state.ready) || lastRestart -> load(restart = true)
            else -> load()
        }
    }

    fun refresh() { if (active && job?.isActive != true) metadata() }
    fun loadMore() { if (active && state.hasNext && state.ready && job?.isActive != true) load(append = true) }

    private fun choose(category: DiscoveryCategory) {
        val override = overrides[category.key]?.takeIf { it in category.supportedResultKinds }
        if (override == null) overrides.remove(category.key)
        state = state.copy(categoryKey = category.key, kind = override ?: category.defaultResultKind)
        saved["globalFoodCategory"] = category.key
    }

    private fun metadata() {
        if (!active || job?.isActive == true) return
        metadataNeeded = true
        val token = ++generation
        state = state.copy(loading = !state.ready, refreshing = state.ready, error = null, errorCode = null)
        publish(state)
        val request = scope.launch(start = CoroutineStart.LAZY) {
            // Backend accepts a BCP-47 language tag without extensions; labels fall back server-side.
            val locale = Locale.getDefault().let { Locale.Builder().setLanguage(it.language.ifBlank { "en" }).apply {
                if (it.country.isNotBlank()) setRegion(it.country)
            }.build().toLanguageTag() }
            val result = repository.getDiscoveryMetadata(locale)
            if (token != generation || !active) return@launch
            job = null
            when (result) {
                is ApiResult.Error -> {
                    if (result.statusCode == 404 && result.code == "DISCOVERY_NOT_ENABLED") {
                        cache.clear()
                        disabled()
                    } else {
                        state = state.copy(loading = false, refreshing = false, error = result.message, errorCode = result.code)
                        publish(state)
                    }
                }
                is ApiResult.Success -> {
                    val metadata = result.data
                    if (state.metadata?.taxonomyRevision != null && state.metadata?.taxonomyRevision != metadata.taxonomyRevision) cache.clear()
                    val category = metadata.categories.firstOrNull { it.key == state.categoryKey }
                    val fallback = category ?: metadata.categories.first { it.key == "all" }
                    state = state.copy(metadata = metadata, removedCategory = if (category == null) state.categoryKey else state.removedCategory)
                    choose(fallback)
                    metadataNeeded = false
                    load(restart = true)
                }
            }
        }
        job = request
        request.start()
    }

    private fun load(append: Boolean = false, restart: Boolean = false) {
        if (!active || state.metadata == null) return
        generation++
        job?.cancel()
        val token = generation
        val query = Query(state.categoryKey, state.kind)
        // Inactive summaries have a bounded footprint; their saved page depth can be reloaded.
        cache.entries.removeAll { it.key != query && it.value.dishes.size + it.value.restaurants.size > 200 }
        val old = cache.remove(query)
        if (old != null) cache[query] = old
        while (cache.size > 4) cache.remove(cache.keys.first())
        val target = if (append) (old?.pages ?: 0) + 1 else restorePages[query] ?: 1
        if (!append && !restart && old?.ready == true) {
            lastAppend = false
            lastRestart = false
            display(old)
            return
        }
        if (append && old?.hasNext != true) return
        lastAppend = append
        lastRestart = restart && old?.ready == true
        var pending = if (restart) Entry() else old ?: Entry()
        val visible = old?.takeIf { it.ready && (restart || append) } ?: pending
        display(visible)
        state = state.copy(loading = !visible.ready, refreshing = visible.ready && !append, appending = append, error = null, errorCode = null)
        publish(state)
        val request = scope.launch(start = CoroutineStart.LAZY) {
            do {
                val cursor = pending.cursor
                val result = repository.getDiscoveryPage(query.key, query.kind, cursor)
                if (token != generation || !active) return@launch
                if (result is ApiResult.Error) {
                    if (result.statusCode == 404 && result.code == "DISCOVERY_NOT_ENABLED") {
                        cache.clear(); job = null; disabled(); return@launch
                    }
                    // Staged restoration survives failed retries. Existing ready data stays visible.
                    if (old?.ready != true) cache[query] = pending
                    state = state.copy(loading = false, refreshing = false, appending = false,
                        error = result.message, errorCode = result.code)
                    publish(state); job = null; return@launch
                }
                val page = (result as ApiResult.Success).data
                if (page.taxonomyRevision != state.metadata?.taxonomyRevision || (page.hasNext && page.nextCursor == cursor)) {
                    state = state.copy(loading = false, refreshing = false, appending = false,
                        error = "Discovery changed. Refresh to continue.", errorCode = "DISCOVERY_QUERY_CHANGED")
                    publish(state); job = null; return@launch
                }
                pending = Entry(
                    dishes = (pending.dishes + page.dishes).distinctBy { it.product.id },
                    restaurants = (pending.restaurants + page.restaurants).distinctBy { it.store.id },
                    pages = pending.pages + 1, cursor = page.nextCursor, hasNext = page.hasNext,
                    partial = pending.partial || page.partial,
                    ready = pending.pages + 1 >= target || !page.hasNext,
                )
                if (old?.ready != true) cache[query] = pending
            } while (!pending.ready)
            cache[query] = pending
            restorePages[query] = pending.pages
            // Keep only four saved query page counts; never save catalog payloads or signed cursors.
            while (restorePages.size > 4) restorePages.remove(restorePages.keys.first())
            saved["globalFoodPages"] = ArrayList(restorePages.map { "${it.key.savedKey}|${it.value}" })
            display(pending)
            lastAppend = false
            lastRestart = false
            while (cache.size > 4) cache.remove(cache.keys.first())
            job = null
        }
        job = request
        request.start()
    }

    private fun display(entry: Entry) {
        state = state.copy(dishes = entry.dishes, restaurants = entry.restaurants, ready = entry.ready,
            hasNext = entry.hasNext, partial = entry.partial, loading = false, refreshing = false,
            appending = false, error = null, errorCode = null)
        publish(state)
    }
}
