package com.jb.ghmonitor

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.jb.ghmonitor.data.api.GitHubApi
import com.jb.ghmonitor.data.repository.FileSystemStateRepository
import com.jb.ghmonitor.data.repository.GitHubRepositoryImpl
import com.jb.ghmonitor.domain.MonitorService
import com.jb.ghmonitor.domain.logic.StateDiffer
import com.jb.ghmonitor.presentation.MonitorCommand
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

fun main(args: Array<String>) {
    MonitorCommand().main(args)
}

class AppCompositionRoot(private val token: String) {

    private val json = Json { ignoreUnknownKeys = true }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/vnd.github.v3+json")
                .build()
            chain.proceed(request)
        }
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val gitHubApi = retrofit.create(GitHubApi::class.java)

    private val gitHubRepository = GitHubRepositoryImpl(gitHubApi)
    private val stateRepository = FileSystemStateRepository()
    private val stateDiffer = StateDiffer()

    val monitorService = MonitorService(gitHubRepository, stateRepository, stateDiffer)
}




