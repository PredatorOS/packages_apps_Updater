/*
 * SPDX-FileCopyrightText: The PredatorOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalSerializationApi::class)

package org.predatoros.updater.data.source.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonIgnoreUnknownKeys
import okhttp3.OkHttpClient
import okhttp3.Request
import org.predatoros.updater.R
import java.io.IOException
import java.util.concurrent.TimeUnit

@Suppress("PROVIDED_RUNTIME_TOO_LOW")
@Serializable
@JsonIgnoreUnknownKeys
data class SourceChangelogResponse(
    @SerialName("generated_at") val generatedAt: Long = 0L,
    @SerialName("branch") val branch: String = "celerity",
    @SerialName("days") val days: Int = 45,
    @SerialName("commits") val commits: List<SourceChangelogCommit> = emptyList(),
)

@Suppress("PROVIDED_RUNTIME_TOO_LOW")
@Serializable
@JsonIgnoreUnknownKeys
data class SourceChangelogCommit(
    @SerialName("timestamp") val timestamp: Long = 0L,
    @SerialName("date") val date: String = "",
    @SerialName("repo") val repo: String = "",
    @SerialName("component") val component: String = "",
    @SerialName("sha") val sha: String = "",
    @SerialName("title") val title: String = "",
    @SerialName("author") val author: String = "",
    @SerialName("url") val url: String = "",
)

object SourceChangelogFetcher {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var cachedResponse: SourceChangelogResponse? = null

    suspend fun fetch(
        context: Context,
        forceRefresh: Boolean = false,
    ): SourceChangelogResponse {
        if (!forceRefresh) {
            cachedResponse?.let { return it }
        }
        val url = context.getString(R.string.source_changelog_url)
        val parsed = withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url).build()
            val body = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Unexpected HTTP status: ${response.code}")
                }
                response.body?.string() ?: throw IOException("Empty response body")
            }
            json.decodeFromString<SourceChangelogResponse>(body)
        }
        cachedResponse = parsed
        return parsed
    }
}
