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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class GlobalDiscoverySection(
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
)

data class GlobalDiscoveryState(
    val metadata: DiscoveryMetadata? = null,
    val categoryKey: String = "all",
    val kind: DiscoveryResultKind = DiscoveryResultKind.RESTAURANTS,
    val sections: Map<DiscoveryResultKind, GlobalDiscoverySection> = emptyMap(),
    val combined: Boolean = false,
    val metadataLoading: Boolean = true,
    val metadataError: String? = null,
    val metadataErrorCode: String? = null,
    val removedCategory: String? = null,
) {
    val selectedCategory: DiscoveryCategory? get() = metadata?.categories?.firstOrNull { it.key == categoryKey }
    val visibleKinds: List<DiscoveryResultKind>
        get() = selectedCategory?.takeIf { combined }?.let { category ->
            listOf(DiscoveryResultKind.RESTAURANTS, DiscoveryResultKind.DISHES)
                .filter { it in category.supportedResultKinds }
        } ?: listOf(kind)
    fun section(kind: DiscoveryResultKind): GlobalDiscoverySection = sections[kind] ?: GlobalDiscoverySection()
    private val selected get() = section(kind)
    val queryKey: String get() = "global:$categoryKey:${kind.name}"
    val dishes get() = selected.dishes
    val restaurants get() = selected.restaurants
    val ready get() = selected.ready
    val loading get() = if (metadataLoading || metadataError != null) metadataLoading && !ready else selected.loading
    val refreshing get() = metadataLoading && ready || selected.refreshing
    val appending get() = selected.appending
    val hasNext get() = selected.hasNext
    val partial get() = selected.partial
    val error get() = metadataError ?: selected.error
    val errorCode get() = if (metadataError != null) metadataErrorCode else selected.errorCode
    val allSectionsReady get() = metadata != null && !metadataLoading && visibleKinds.all { section(it).ready }
}

/** Each visible result kind has its own server cursor, saved depth, retry state and request. */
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
        val pages: Int = 0,
        val cursor: String? = null,
        val hasNext: Boolean = false,
        val partial: Boolean = false,
        val ready: Boolean = false,
    ) {
        fun section() = GlobalDiscoverySection(dishes, restaurants, ready, loading = false,
            hasNext = hasNext, partial = partial)
    }
    private enum class Operation { INITIAL, APPEND, RESTART }

    // Keep both active result kinds in the same bounded, category-and-kind cache.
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
    private var metadataJob: Job? = null
    private val jobs = mutableMapOf<DiscoveryResultKind, Job>()
    private val operations = mutableMapOf<DiscoveryResultKind, Operation>()
    private var metadataNeeded = true
    private var capabilityDisabled = false

    fun activate(channel: OrderChannel, combined: Boolean = false, ownerId: String? = null) {
        if (ownerId != null) {
            val previousOwner = saved.get<String>("globalFoodOwner")
            if (previousOwner != null && previousOwner != ownerId) {
                cancelRequests()
                cache.clear()
                overrides.clear()
                restorePages.clear()
                saved.remove<String>("globalFoodCategory")
                saved.remove<ArrayList<String>>("globalFoodKinds")
                saved.remove<ArrayList<String>>("globalFoodPages")
                state = GlobalDiscoveryState()
                metadataNeeded = true
                capabilityDisabled = false
            }
            saved["globalFoodOwner"] = ownerId
        }
        val modeChanged = state.combined != combined
        state = state.copy(combined = combined)
        active = channel == OrderChannel.FOOD
        if (!active) {
            cancelRequests()
            state = state.copy(sections = state.sections.mapValues { (_, section) ->
                section.copy(loading = !section.ready, refreshing = false, appending = false)
            })
            publish(state)
        } else if (!capabilityDisabled && metadataJob?.isActive != true) {
            if (metadataNeeded && jobs.isEmpty()) metadata()
            else if (modeChanged && state.metadata != null) selectVisibleQueries()
            else {
                state.visibleKinds.filter { !state.section(it).ready && it !in jobs }.forEach { load(it) }
                publish(state)
            }
        }
    }

    fun selectCategory(key: String) {
        val category = state.metadata?.categories?.firstOrNull { it.key == key } ?: return
        if (!active || key == state.categoryKey) return
        state = state.copy(removedCategory = null)
        choose(category)
        selectVisibleQueries()
    }

    fun selectKind(kind: DiscoveryResultKind) {
        val category = state.selectedCategory ?: return
        if (!active || state.combined || kind !in category.supportedResultKinds || kind == state.kind) return
        overrides[category.key] = kind
        saved["globalFoodKinds"] = ArrayList(overrides.map { "${it.key}|${it.value.name}" })
        state = state.copy(kind = kind, removedCategory = null)
        selectVisibleQueries()
    }

    fun retry(kind: DiscoveryResultKind = state.kind) {
        if (!active || capabilityDisabled || metadataJob?.isActive == true || kind in jobs) return
        val section = state.section(kind)
        when {
            metadataNeeded || section.errorCode in METADATA_ERRORS -> {
                cancelRequests()
                metadata(restartKind = kind)
            }
            kind !in state.visibleKinds -> return
            section.errorCode in CURSOR_ERRORS -> load(kind, Operation.RESTART)
            operations[kind] == Operation.APPEND -> load(kind, Operation.APPEND)
            section.partial && section.ready || operations[kind] == Operation.RESTART -> load(kind, Operation.RESTART)
            else -> load(kind)
        }
    }

    fun refresh() { if (active && !capabilityDisabled && metadataJob?.isActive != true && jobs.isEmpty()) metadata() }

    fun loadMore(kind: DiscoveryResultKind = state.kind) {
        val section = state.section(kind)
        if (active && kind in state.visibleKinds && section.hasNext && section.ready &&
            kind !in jobs && metadataJob?.isActive != true) load(kind, Operation.APPEND)
    }

    private fun choose(category: DiscoveryCategory) {
        val override = overrides[category.key]?.takeIf { it in category.supportedResultKinds }
        if (override == null) overrides.remove(category.key)
        state = state.copy(categoryKey = category.key, kind = override ?: category.defaultResultKind)
        saved["globalFoodCategory"] = category.key
    }

    private fun cancelRequests() {
        generation++
        metadataJob?.cancel()
        metadataJob = null
        jobs.values.forEach(Job::cancel)
        jobs.clear()
    }

    private fun valid(token: Long) = active && !capabilityDisabled && token == generation && scope.isActive

    private fun disable() {
        capabilityDisabled = true
        cancelRequests()
        cache.clear()
        disabled()
    }

    private fun metadata(restartKind: DiscoveryResultKind = state.kind) {
        if (!active || metadataJob?.isActive == true || jobs.isNotEmpty()) return
        metadataNeeded = true
        val token = ++generation
        val request = scope.launch(start = CoroutineStart.LAZY) {
            val locale = Locale.getDefault().let { Locale.Builder().setLanguage(it.language.ifBlank { "en" }).apply {
                if (it.country.isNotBlank()) setRegion(it.country)
            }.build().toLanguageTag() }
            val result = repository.getDiscoveryMetadata(locale)
            if (!valid(token)) return@launch
            metadataJob = null
            when (result) {
                is ApiResult.Error -> {
                    if (result.statusCode == 404 && result.code == "DISCOVERY_NOT_ENABLED") disable()
                    else {
                        state = state.copy(metadataLoading = false, metadataError = result.message, metadataErrorCode = result.code)
                        publish(state)
                    }
                }
                is ApiResult.Success -> {
                    val metadata = result.data
                    if (state.metadata?.taxonomyRevision != null && state.metadata?.taxonomyRevision != metadata.taxonomyRevision) cache.clear()
                    val category = metadata.categories.firstOrNull { it.key == state.categoryKey }
                    val fallback = category ?: metadata.categories.first { it.key == "all" }
                    state = state.copy(metadata = metadata, metadataLoading = false, metadataError = null, metadataErrorCode = null,
                        removedCategory = if (category == null) state.categoryKey else state.removedCategory)
                    choose(fallback)
                    metadataNeeded = false
                    // An explicit metadata retry/refresh restarts the requested kind. A valid cached
                    // companion stays cached; a changed taxonomy invalidates both kinds.
                    selectVisibleQueries(restartKind.takeIf { it in state.visibleKinds } ?: state.kind)
                }
            }
        }
        metadataJob = request
        state = state.copy(metadataLoading = true, metadataError = null, metadataErrorCode = null,
            sections = state.sections.mapValues { (_, section) ->
                section.copy(loading = false, refreshing = false, appending = false)
            })
        publish(state)
        request.start()
    }

    private fun selectVisibleQueries(restartKind: DiscoveryResultKind? = null) {
        cancelRequests()
        operations.clear()
        val kinds = state.visibleKinds
        val activeQueries = kinds.map { Query(state.categoryKey, it) }.toSet()
        cache.entries.removeAll { it.key !in activeQueries && it.value.dishes.size + it.value.restaurants.size > 200 }
        state = state.copy(metadataLoading = false, metadataError = null, metadataErrorCode = null, sections = kinds.associateWith { kind ->
            touch(Query(state.categoryKey, kind))?.takeIf { it.ready }?.section() ?: GlobalDiscoverySection()
        })
        publish(state)
        kinds.forEach { kind ->
            load(kind, if (kind == restartKind) Operation.RESTART else Operation.INITIAL)
        }
    }

    private fun touch(query: Query): Entry? = cache.remove(query)?.also { cache[query] = it }

    private fun trimCache() {
        val activeQueries = state.visibleKinds.map { Query(state.categoryKey, it) }.toSet()
        while (cache.size > 4) cache.remove(cache.keys.first { it !in activeQueries })
    }

    private fun load(kind: DiscoveryResultKind, operation: Operation = Operation.INITIAL) {
        if (!active || state.metadata == null || capabilityDisabled || kind !in state.visibleKinds || kind in jobs) return
        val token = generation
        val query = Query(state.categoryKey, kind)
        val old = touch(query)
        if (operation == Operation.INITIAL && old?.ready == true) {
            operations.remove(kind)
            saveDepth(query, old.pages)
            setSection(kind, old.section())
            return
        }
        if (operation == Operation.APPEND && old?.hasNext != true) return
        operations[kind] = operation
        // A new kind starts with one page. Additional pages here only replay the
        // user-owned depth saved after earlier explicit pagination.
        val target = if (operation == Operation.APPEND) (old?.pages ?: 0) + 1 else restorePages[query] ?: 1
        var pending = if (operation == Operation.RESTART) Entry() else old ?: Entry()
        val visible = old?.takeIf { it.ready } ?: pending
        val request = scope.launch(start = CoroutineStart.LAZY) {
            do {
                val cursor = pending.cursor
                val result = repository.getDiscoveryPage(query.key, query.kind, cursor)
                if (!valid(token)) return@launch
                if (result is ApiResult.Error) {
                    if (result.statusCode == 404 && result.code == "DISCOVERY_NOT_ENABLED") {
                        disable()
                        return@launch
                    }
                    if (old?.ready != true) cache[query] = pending
                    fail(kind, result.message, result.code)
                    return@launch
                }
                val page = (result as ApiResult.Success).data
                if (page.taxonomyRevision != state.metadata?.taxonomyRevision || (page.hasNext && page.nextCursor == cursor)) {
                    fail(kind, "Discovery changed. Refresh to continue.", "DISCOVERY_QUERY_CHANGED")
                    return@launch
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
            trimCache()
            saveDepth(query, pending.pages)
            operations.remove(kind)
            jobs.remove(kind)
            setSection(kind, pending.section())
        }
        jobs[kind] = request
        setSection(kind, visible.section().copy(loading = !visible.ready,
            refreshing = visible.ready && operation != Operation.APPEND, appending = operation == Operation.APPEND))
        request.start()
    }

    private fun fail(kind: DiscoveryResultKind, message: String, code: String?) {
        jobs.remove(kind)
        trimCache()
        // A failed staged first load resumes at the last successfully read cursor.
        if (operations[kind] == Operation.RESTART && !state.section(kind).ready && code !in CURSOR_ERRORS) {
            operations[kind] = Operation.INITIAL
        }
        setSection(kind, state.section(kind).copy(loading = false, refreshing = false, appending = false,
            error = message, errorCode = code))
    }

    private fun setSection(kind: DiscoveryResultKind, section: GlobalDiscoverySection) {
        state = state.copy(sections = state.sections + (kind to section))
        publish(state)
    }

    private fun saveDepth(query: Query, pages: Int) {
        restorePages.remove(query)
        restorePages[query] = pages
        // Only query depths survive process death; data and opaque cursors remain in memory.
        while (restorePages.size > 4) restorePages.remove(restorePages.keys.first())
        saved["globalFoodPages"] = ArrayList(restorePages.map { "${it.key.savedKey}|${it.value}" })
    }

    private companion object {
        val METADATA_ERRORS = setOf("DISCOVERY_QUERY_CHANGED", "DISCOVERY_CATEGORY_RETIRED", "DISCOVERY_CATEGORY_NOT_FOUND", "UNSUPPORTED_DISCOVERY_RESULT_KIND")
        val CURSOR_ERRORS = setOf("INVALID_DISCOVERY_CURSOR", "DISCOVERY_CURSOR_EXPIRED")
    }
}
