package com.example.smartscan.network

import com.example.smartscan.model.Note
import retrofit2.http.GET
import retrofit2.http.Query

interface NotesApi {
    @GET("/")
    suspend fun getNotes(@Query("user_id") userId: String): List<Note>
}
