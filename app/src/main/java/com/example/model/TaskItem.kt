package com.example.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SubTaskItem(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "isCompleted") val isCompleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TaskItem(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "description") val description: String = "",
    @Json(name = "dueDate") val dueDate: String = "",
    @Json(name = "priority") val priority: String = "Medium", // High, Medium, Low
    @Json(name = "category") val category: String = "💡 عام",
    @Json(name = "isCompleted") val isCompleted: Boolean = false,
    @Json(name = "synced") val synced: Boolean = false, // Local status flag
    @Json(name = "subtasks") val subtasks: List<SubTaskItem> = emptyList(),
    @Json(name = "totalFocusMinutes") val totalFocusMinutes: Int = 0
) {
    fun safeCategory(): String {
        @Suppress("SENSELESS_COMPARISON")
        return if (category == null) "💡 عام" else category
    }
}
