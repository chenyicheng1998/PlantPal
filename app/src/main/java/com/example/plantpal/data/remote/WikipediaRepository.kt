package com.example.plantpal.data.remote

import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/** What the "Care info" section can show. */
sealed interface CareInfoResult {
    data class Found(
        val title: String,
        val description: String?,
        val extract: String,
        val pageUrl: String?
    ) : CareInfoResult

    /** No article with this name (or the name is ambiguous). */
    data object NotFound : CareInfoResult

    /** No internet connection or the server could not be reached. */
    data object Offline : CareInfoResult

    /** Anything else that went wrong. */
    data object Failed : CareInfoResult
}

class WikipediaRepository(private val api: WikipediaApi = WikipediaClient.api) {

    suspend fun fetchSummary(plantName: String): CareInfoResult {
        val name = plantName.trim()
        if (name.isEmpty()) return CareInfoResult.NotFound

        return try {
            findSummary(name) ?: CareInfoResult.NotFound
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            CareInfoResult.Failed
        } catch (e: IOException) {
            CareInfoResult.Offline
        } catch (e: Exception) {
            CareInfoResult.Failed
        }
    }

    /**
     * First try the name as an article title. If there is no such article, or it is a
     * disambiguation page (like "Mint"), search for "<name> plant" and use the best match.
     */
    private suspend fun findSummary(name: String): CareInfoResult.Found? {
        summaryOrNull(name)?.let { return it }

        val keys = api.searchPages("$name plant", 3).pages.orEmpty().mapNotNull { it.key }
        for (key in keys) {
            summaryOrNull(key)?.let { return it }
        }
        return null
    }

    /** The summary, or null if the article does not exist, is empty or is a disambiguation page. */
    private suspend fun summaryOrNull(title: String): CareInfoResult.Found? {
        val dto = try {
            api.getSummary(title)
        } catch (e: HttpException) {
            if (e.code() == 404) return null else throw e
        }
        val extract = dto.extract?.trim().orEmpty()
        if (dto.type == "disambiguation" || extract.isEmpty()) return null

        return CareInfoResult.Found(
            title = dto.title ?: title,
            description = dto.description,
            extract = extract,
            pageUrl = dto.contentUrls?.desktop?.page
        )
    }
}