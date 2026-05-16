package com.example.gmapdemo.retrofit

import com.example.gmapdemo.bean.CurrentWeather
import com.example.gmapdemo.bean.Forecast
import retrofit2.http.GET
import retrofit2.http.Query

interface RetrofitApi {
    @GET("v2.0/forecast/daily?")
    suspend fun getForecastWeather(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("key") key: String
    ): Forecast

    @GET("v2.0/current?")
    suspend fun getCurrentWeather(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("key") key: String
    ): CurrentWeather
}