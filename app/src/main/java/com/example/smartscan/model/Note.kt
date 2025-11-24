package com.example.smartscan.model

import com.google.gson.annotations.SerializedName

data class Note(
    @SerializedName("note_id") val noteId: String,
    @SerializedName("title") val title: String?,
    @SerializedName("content") val content: String?,
    @SerializedName("s3_url") val s3Url: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("status") val status: String
)
