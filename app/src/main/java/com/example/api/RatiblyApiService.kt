package com.example.api

import com.example.model.TaskItem
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

interface RatiblyApiService {

    @GET
    suspend fun fetchTasksFromUrl(
        @Url url: String,
        @Header("Authorization") authHeader: String?
    ): Response<List<TaskItem>>

    @POST
    suspend fun postTaskToUrl(
        @Url url: String,
        @Header("Authorization") authHeader: String?,
        @Body task: TaskItem
    ): Response<TaskItem>
}
