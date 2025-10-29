package com.example.minosenior.Network
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // BaseURL 가림
    private const val BASE_URL = "base_URL"

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val authRetrofitInterFace: AuthRetrofitInterFace = retrofit.create(AuthRetrofitInterFace::class.java)
}