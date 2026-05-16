package com.example.gmapdemo.retrofit


import com.example.gmapdemo.bean.PlaylistResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface DeezerApiService {
    @GET("search")
    fun search(
        @Query("q") q: String
    ): Call<PlaylistResponse>
}
