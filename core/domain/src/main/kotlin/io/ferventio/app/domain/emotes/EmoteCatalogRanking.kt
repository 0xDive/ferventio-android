package io.ferventio.app.domain

class EmoteCatalogSearchIndex internal constructor(
    val byUsageKey: Map<String, ThirdPartyEmoteAsset>,
    internal val byCode: Map<String, ThirdPartyEmoteAsset>,
    internal val entries: List<EmoteCatalogSearchEntry>,
    private val entriesByTwoCharToken: Map<String, List<EmoteCatalogSearchEntry>>,
) {
    internal fun candidates(normalizedQuery: String): List<EmoteCatalogSearchEntry> =
        if (normalizedQuery.length < 2) {
            entries
        } else {
            entriesByTwoCharToken[normalizedQuery.substring(0, 2)].orEmpty()
        }
}

internal data class EmoteCatalogSearchEntry(
    val asset: ThirdPartyEmoteAsset,
    val normalizedCode: String,
    val key: String,
)

internal data class EmoteUsageStat(
    val count: Int,
    val mostRecentIndex: Int,
)

class EmoteUsageRanking internal constructor(
    internal val usageByKey: Map<String, EmoteUsageStat>,
)

private data class MutableEmoteUsageStat(
    var count: Int,
    val mostRecentIndex: Int,
)

object EmoteCatalogRanking {
    fun buildUsageRanking(
        recentEmoteKeys: List<String>,
    ): EmoteUsageRanking = EmoteUsageRanking(buildUsageStats(recentEmoteKeys))

    fun buildSearchIndex(
        catalog: List<ThirdPartyEmoteAsset>,
    ): EmoteCatalogSearchIndex {
        val byUsageKey = LinkedHashMap<String, ThirdPartyEmoteAsset>(catalog.size)
        val byCode = HashMap<String, ThirdPartyEmoteAsset>(catalog.size)
        val entries = ArrayList<EmoteCatalogSearchEntry>(catalog.size)
        val buckets = linkedMapOf<String, MutableList<EmoteCatalogSearchEntry>>()

        catalog.forEach { asset ->
            val normalizedCode = asset.code.lowercase()
            byCode[normalizedCode] = asset
            val key = asset.usageKey
            if (key in byUsageKey) return@forEach
            byUsageKey[key] = asset
            val entry = EmoteCatalogSearchEntry(asset, normalizedCode, key)
            entries += entry

            if (entry.normalizedCode.length >= 2) {
                for (index in 0 until entry.normalizedCode.lastIndex) {
                    val token = entry.normalizedCode.substring(index, index + 2)
                    val bucket = buckets.getOrPut(token) { arrayListOf() }
                    if (bucket.lastOrNull() !== entry) bucket.add(entry)
                }
            }
        }

        return EmoteCatalogSearchIndex(
            byUsageKey = byUsageKey,
            byCode = byCode,
            entries = entries,
            entriesByTwoCharToken = buckets,
        )
    }

    fun search(
        query: String,
        index: EmoteCatalogSearchIndex,
        recentEmoteKeys: List<String>,
        favoriteEmoteKeys: Set<String> = emptySet(),
        limit: Int,
        providerId: String? = null,
        usageRanking: EmoteUsageRanking? = null,
    ): List<ThirdPartyEmoteAsset> {
        val term = query.trim().lowercase()
        if (term.isEmpty()) return emptyList()
        val usage = usageRanking?.usageByKey ?: buildUsageStats(recentEmoteKeys)
        if (limit <= 0) return emptyList()
        return searchWithLayoutFallback(term) { normalizedQuery ->
            val order = compareBy<EmoteCatalogSearchEntry> { entry ->
                when {
                    entry.normalizedCode == normalizedQuery -> 0
                    entry.normalizedCode.startsWith(normalizedQuery) -> 1
                    else -> 2
                }
            }
                .thenBy { if (it.asset.scope == EmoteScope.CHANNEL) 0 else 1 }
                .thenBy { if (it.key in favoriteEmoteKeys) 0 else 1 }
                .thenByDescending { usage[it.key]?.count ?: 0 }
                .thenBy { usage[it.key]?.mostRecentIndex ?: Int.MAX_VALUE }
                .thenBy { providerSortOrder(it.asset.provider) }
                .thenBy { it.normalizedCode }

            // Keep only the visible results. Insert after equal entries to preserve catalog order.
            val candidates = index.candidates(normalizedQuery)
            val best = ArrayList<EmoteCatalogSearchEntry>(minOf(limit, candidates.size))
            for (entry in candidates) {
                if (providerId != null && entry.asset.provider != providerId) continue
                if (normalizedQuery.length != 2 && !entry.normalizedCode.contains(normalizedQuery)) continue
                if (best.size == limit && order.compare(entry, best.last()) >= 0) continue
                var low = 0
                var high = best.size
                while (low < high) {
                    val mid = (low + high) ushr 1
                    if (order.compare(entry, best[mid]) < 0) high = mid else low = mid + 1
                }
                if (best.size == limit) best.removeAt(best.lastIndex)
                best.add(low, entry)
            }
            best.map { it.asset }
        }
    }

    fun suggestions(
        input: String,
        catalog: List<ThirdPartyEmoteAsset>,
        recentEmoteKeys: List<String>,
        favoriteEmoteKeys: Set<String> = emptySet(),
        limit: Int = 8,
    ): List<ThirdPartyEmoteAsset> {
        val token = input.takeLastWhile { !it.isWhitespace() }
            .takeIf { it.length >= 2 && !it.startsWith('/') }
            ?: return emptyList()
        return search(token, catalog, recentEmoteKeys, favoriteEmoteKeys, limit)
    }

    fun search(
        query: String,
        catalog: List<ThirdPartyEmoteAsset>,
        recentEmoteKeys: List<String>,
        favoriteEmoteKeys: Set<String> = emptySet(),
        limit: Int,
    ): List<ThirdPartyEmoteAsset> {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) return emptyList()
        val usage = buildUsageStats(recentEmoteKeys)
        return searchWithLayoutFallback(normalizedQuery) { term ->
            catalog.asSequence()
                .filter { it.code.contains(term, ignoreCase = true) }
                .distinctBy { it.usageKey }
                .sortedWith(searchComparator(term, usage, favoriteEmoteKeys))
                .take(limit.coerceAtLeast(0))
                .toList()
        }
    }

    fun recent(
        catalog: List<ThirdPartyEmoteAsset>,
        recentEmoteKeys: List<String>,
        limit: Int,
    ): List<ThirdPartyEmoteAsset> {
        if (recentEmoteKeys.isEmpty()) return emptyList()
        val byKey = catalog.asSequence().distinctBy { it.usageKey }.associateBy { it.usageKey }
        return recentEmoteKeys.asSequence()
            .distinct()
            .mapNotNull(byKey::get)
            .take(limit.coerceAtLeast(0))
            .toList()
    }

    fun frequent(
        catalog: List<ThirdPartyEmoteAsset>,
        recentEmoteKeys: List<String>,
        limit: Int,
    ): List<ThirdPartyEmoteAsset> {
        val usage = buildUsageStats(recentEmoteKeys)
        if (usage.isEmpty()) return emptyList()
        return catalog.asSequence()
            .distinctBy { it.usageKey }
            .filter { it.usageKey in usage }
            .sortedWith(
                compareByDescending<ThirdPartyEmoteAsset> { usage[it.usageKey]?.count ?: 0 }
                    .thenBy { usage[it.usageKey]?.mostRecentIndex ?: Int.MAX_VALUE }
                    .thenBy { it.code.lowercase() },
            )
            .take(limit.coerceAtLeast(0))
            .toList()
    }

    private val whitespace = Regex("\\s+")

    fun usedInText(text: String, index: EmoteCatalogSearchIndex): List<ThirdPartyEmoteAsset> =
        if (text.isBlank() || index.byCode.isEmpty()) emptyList()
        else text.split(whitespace).mapNotNull { index.byCode[it.lowercase()] }

    fun usedInText(
        text: String,
        catalog: List<ThirdPartyEmoteAsset>,
    ): List<ThirdPartyEmoteAsset> {
        if (text.isBlank() || catalog.isEmpty()) return emptyList()
        val byCode = catalog.asSequence()
            .associateBy { it.code.lowercase() }
        return text.split(whitespace)
            .mapNotNull { token -> byCode[token.lowercase()] }
    }

    private fun buildUsageStats(recentEmoteKeys: List<String>): Map<String, EmoteUsageStat> {
        if (recentEmoteKeys.isEmpty()) return emptyMap()
        val stats = LinkedHashMap<String, MutableEmoteUsageStat>()
        recentEmoteKeys.forEachIndexed { index, key ->
            val existing = stats[key]
            if (existing == null) {
                stats[key] = MutableEmoteUsageStat(
                    count = 1,
                    mostRecentIndex = index,
                )
            } else {
                existing.count += 1
            }
        }
        return stats.mapValues { (_, stat) ->
            EmoteUsageStat(
                count = stat.count,
                mostRecentIndex = stat.mostRecentIndex,
            )
        }
    }

    private fun searchComparator(
        query: String,
        usage: Map<String, EmoteUsageStat>,
        favoriteEmoteKeys: Set<String>,
    ): Comparator<ThirdPartyEmoteAsset> =
        compareBy<ThirdPartyEmoteAsset> {
            when {
                it.code.equals(query, ignoreCase = true) -> 0
                it.code.startsWith(query, ignoreCase = true) -> 1
                else -> 2
            }
        }
            .thenBy { if (it.scope == EmoteScope.CHANNEL) 0 else 1 }
            .thenBy { if (it.usageKey in favoriteEmoteKeys) 0 else 1 }
            .thenByDescending { usage[it.usageKey]?.count ?: 0 }
            .thenBy { usage[it.usageKey]?.mostRecentIndex ?: Int.MAX_VALUE }
            .thenBy { providerSortOrder(it.provider) }
            .thenBy { it.code.lowercase() }

    private fun providerSortOrder(providerId: String): Int = when (providerId) {
        "twitch" -> 0
        "betterttv" -> 1
        "frankerfacez" -> 2
        "7tv" -> 3
        else -> Int.MAX_VALUE
    }

}
