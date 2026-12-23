package com.music.app.feature.update.github

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray

/** Someone who has contributed to Sona, the project Music was built from - ArchiveTune's `AboutContributor`. */
@Immutable
data class Contributor(
    val login: String,
    val avatarUrl: String,
    val profileUrl: String,
)

/**
 * Sona's contributors, bots left out - ArchiveTune's `AboutContributorsRepository`. Music is built from
 * Sona, so About credits the people who built it, while updates still come from Music's own repository.
 * Kept on the device between asks - see [CachedGitHubResource]; the cache is named for Sona so a list
 * kept from Music's repository is never shown in its place.
 */
object Contributors {
    private const val Limit = 20

    private val resource = CachedGitHubResource("sona_contributors", "/contributors?per_page=$Limit", ::parse, GitHub.SONA_API_URL)

    /** The kept contributors, or null when none have been kept. */
    fun cached(context: Context): List<Contributor>? = resource.cached(context)

    /** The contributors - asking GitHub now when [forceRefresh]. */
    suspend fun all(context: Context, forceRefresh: Boolean = false): Result<List<Contributor>> =
        runCatchingCancellable { resource.fetch(context, forceRefresh).value }

    private fun parse(json: String): List<Contributor> {
        val array = JSONArray(json)
        return (0 until array.length()).map(array::getJSONObject)
            .filterNot { it.optString("type").equals("Bot", ignoreCase = true) || it.optString("login").endsWith("[bot]") }
            .map { Contributor(it.optString("login"), it.optString("avatar_url"), it.optString("html_url")) }
            .filter { it.login.isNotBlank() && it.avatarUrl.isNotBlank() }
            .take(Limit)
    }
}
