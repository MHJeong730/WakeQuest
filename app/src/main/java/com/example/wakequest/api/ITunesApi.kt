package com.example.wakequest.api

import retrofit2.http.GET
import retrofit2.http.Query

interface ITunesApi {
    @GET("search")
    suspend fun searchTracks(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 20
    ): ITunesSearchResponse
}

data class ITunesSearchResponse(
    val resultCount: Int,
    val results: List<Track>
)

data class Track(
    val trackId: Long,
    val trackName: String,
    val artistName: String,
    val previewUrl: String?,
    val artworkUrl100: String?
)