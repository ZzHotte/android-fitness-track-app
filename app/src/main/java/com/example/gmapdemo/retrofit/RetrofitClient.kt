package com.example.gmapdemo.retrofit

import com.example.gmapdemo.BuildConfig
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val BASE_URL = "https://deezerdevs-deezer.p.rapidapi.com/"

    private val rapidApiInterceptor = Interceptor { chain ->
        val request = chain.request().newBuilder()
            .addHeader("x-rapidapi-key", BuildConfig.RAPIDAPI_KEY)
            .addHeader("x-rapidapi-host", "deezerdevs-deezer.p.rapidapi.com")
            .build()
        chain.proceed(request)
    }

    val instance: DeezerApiService by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor(rapidApiInterceptor)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        retrofit.create(DeezerApiService::class.java)
    }
}
