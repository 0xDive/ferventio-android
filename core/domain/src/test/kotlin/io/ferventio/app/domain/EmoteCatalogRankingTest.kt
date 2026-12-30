package io.ferventio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class EmoteCatalogRankingTest {
    @Test
    fun wrongLayoutUsesTheSameRankingAndProviderFilter() {
        val kappa = asset("1", "Kappa")
        val prefix = asset("2", "KappaPride")
        val catalog = listOf(prefix, kappa)
        val index = EmoteCatalogRanking.buildSearchIndex(catalog)
        assertEquals(listOf(kappa, prefix), EmoteCatalogRanking.suggestions("hey Лфззф", catalog, emptyList()))
        assertEquals(listOf(kappa), EmoteCatalogRanking.search("Лфззф", index, emptyList(), limit = 1))
        assertEquals(emptyList<ThirdPartyEmoteAsset>(), EmoteCatalogRanking.search(
            "Лфззф", index, emptyList(), limit = 2, providerId = "bttv",
        ))
    }

    @Test
    fun literalMatchesWinAndEnglishKeysCanFindRussianCodes() {
        val russian = asset("1", "Привет")
        val literal = asset("2", "Ghbdtn")
        assertEquals(listOf(russian), EmoteCatalogRanking.suggestions("Ghbdtn", listOf(russian), emptyList()))
        assertEquals(listOf(literal), EmoteCatalogRanking.suggestions("Ghbdtn", listOf(russian, literal), emptyList()))
    }

    @Test
    fun exactMatchComesBeforePrefixAndContainsMatches() {
        val exact = asset("1", "GAGAGA")
        val prefix = asset("2", "GAGAGAZoom")
        val contains = asset("3", "MegaGAGAGA")

        val result = EmoteCatalogRanking.suggestions(
            input = "hello GAGAGA",
            catalog = listOf(contains, prefix, exact),
            recentEmoteKeys = emptyList(),
        )

        assertEquals(listOf(exact, prefix, contains), result)
    }

    @Test
    fun channelMatchComesBeforeGlobalMatchWithSamePrefix() {
        val global = asset("1", "PepeSmile", scope = EmoteScope.GLOBAL)
        val channel = asset("2", "PepeWave", scope = EmoteScope.CHANNEL)

        val result = EmoteCatalogRanking.suggestions(
            input = "Pepe",
            catalog = listOf(global, channel),
            recentEmoteKeys = emptyList(),
        )

        assertEquals(channel, result.first())
    }

    @Test
    fun frequentlyUsedMatchWinsInsideSameSearchClass() {
        val first = asset("1", "CatWave")
        val frequent = asset("2", "CatJam")

        val result = EmoteCatalogRanking.suggestions(
            input = "Cat",
            catalog = listOf(first, frequent),
            recentEmoteKeys = listOf(frequent.usageKey, frequent.usageKey, first.usageKey),
        )

        assertEquals(frequent, result.first())
    }


    @Test
    fun favouriteMatchWinsBeforeEquallyUsedMatch() {
        val regular = asset("1", "CatWave")
        val favourite = asset("2", "CatJam")

        val result = EmoteCatalogRanking.suggestions(
            input = "Cat",
            catalog = listOf(regular, favourite),
            recentEmoteKeys = emptyList(),
            favoriteEmoteKeys = setOf(favourite.usageKey),
        )

        assertEquals(favourite, result.first())
    }

    @Test
    fun indexedSearchMatchesDirectRanking() {
        val exact = asset("1", "Cat")
        val prefix = asset("2", "CatJam")
        val contains = asset("3", "MegaCat")
        val catalog = listOf(contains, prefix, exact)
        val recent = listOf(prefix.usageKey, prefix.usageKey)

        val direct = EmoteCatalogRanking.search(
            query = "Cat",
            catalog = catalog,
            recentEmoteKeys = recent,
            favoriteEmoteKeys = setOf(exact.usageKey),
            limit = 8,
        )
        val indexed = EmoteCatalogRanking.search(
            query = "Cat",
            index = EmoteCatalogRanking.buildSearchIndex(catalog),
            recentEmoteKeys = recent,
            favoriteEmoteKeys = setOf(exact.usageKey),
            limit = 8,
        )

        assertEquals(direct, indexed)
    }

    @Test
    fun prebuiltUsageRankingAvoidsRecountingRecentKeysPerQuery() {
        val regular = asset("1", "CatWave")
        val frequent = asset("2", "CatJam")
        val index = EmoteCatalogRanking.buildSearchIndex(listOf(regular, frequent))
        val usage = EmoteCatalogRanking.buildUsageRanking(
            listOf(frequent.usageKey, frequent.usageKey, regular.usageKey),
        )

        val result = EmoteCatalogRanking.search(
            query = "Cat",
            index = index,
            recentEmoteKeys = emptyList(),
            usageRanking = usage,
            limit = 8,
        )

        assertEquals(frequent, result.first())
    }

    @Test
    fun usageRankingCountsInOneOrderAndKeepsNewestOccurrenceIndex() {
        val ranking = EmoteCatalogRanking.buildUsageRanking(
            listOf("cat", "dog", "cat", "cat", "dog"),
        )

        assertEquals(3, ranking.usageByKey.getValue("cat").count)
        assertEquals(0, ranking.usageByKey.getValue("cat").mostRecentIndex)
        assertEquals(2, ranking.usageByKey.getValue("dog").count)
        assertEquals(1, ranking.usageByKey.getValue("dog").mostRecentIndex)
    }

    @Test
    fun indexedSearchRespectsProviderFilter() {
        val sevenTv = asset("1", "WaveCat", provider = "7tv")
        val twitch = asset("2", "WaveCat", provider = "twitch")
        val index = EmoteCatalogRanking.buildSearchIndex(listOf(sevenTv, twitch))

        val result = EmoteCatalogRanking.search(
            query = "Wave",
            index = index,
            recentEmoteKeys = emptyList(),
            limit = 8,
            providerId = "twitch",
        )

        assertEquals(listOf(twitch), result)
    }

    @Test
    fun recentKeepsLastUsedOrderAndRemovesDuplicates() {
        val older = asset("1", "Older")
        val newest = asset("2", "Newest")

        val result = EmoteCatalogRanking.recent(
            catalog = listOf(older, newest),
            recentEmoteKeys = listOf(newest.usageKey, older.usageKey, newest.usageKey),
            limit = 10,
        )

        assertEquals(listOf(newest, older), result)
    }

    @Test
    fun recordsOnlyExactEmoteTokensFromSentMessage() {
        val cat = asset("1", "cat")
        val catJam = asset("2", "catJAM")

        val result = EmoteCatalogRanking.usedInText(
            text = "hello catJAM catapult catJAM",
            catalog = listOf(cat, catJam),
        )

        assertEquals(listOf(catJam, catJam), result)
    }

    @Test
    fun boundedResultsMatchFullSortForTiesRepeatedTokensAndUsage() {
        val catalog = List(400) { asset(it.toString(), if (it % 3 == 0) "baaaa" else "aaa" + it % 50) }
        val index = EmoteCatalogRanking.buildSearchIndex(catalog)
        val recent = catalog.takeLast(15).map { it.usageKey }
        val favorites = setOf(catalog[155].usageKey)
        for (limit in listOf(0, 1, 8, 240, 500)) {
            for (query in listOf("a", "AA", "aaa", "aaa1")) {
                assertEquals(
                    EmoteCatalogRanking.search(query, catalog, recent, favorites, limit),
                    EmoteCatalogRanking.search(query, index, recent, favorites, limit),
                )
            }
        }
        val text = "aaa1  AAA1 baaaa unknown"
        assertEquals(EmoteCatalogRanking.usedInText(text, catalog), EmoteCatalogRanking.usedInText(text, index))
    }

    private fun asset(
        id: String,
        code: String,
        scope: EmoteScope = EmoteScope.GLOBAL,
        provider: String = "7tv",
    ) = ThirdPartyEmoteAsset(
        id = id,
        code = code,
        provider = provider,
        imageType = "webp",
        animated = false,
        imageUrl1x = "https://cdn/$id/1",
        imageUrl2x = "https://cdn/$id/2",
        imageUrl3x = "https://cdn/$id/3",
        scope = scope,
    )
}
