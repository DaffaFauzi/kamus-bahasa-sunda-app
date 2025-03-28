package com.example.dictionaryapp.api

import com.example.dictionaryapp.models.WordResponse
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

interface WordApi {
    @GET("undakusukbasa")
    suspend fun getAllWords(): WordResponse

    object RetrofitInstance {

        val api: WordApi by lazy {
            Retrofit.Builder()
                .baseUrl("https://hibersunda.onrender.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(WordApi::class.java)
        }
    }
}