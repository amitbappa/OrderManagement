package com.thinking.orderapplication.data.remote

import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object NetworkClientFactory {
    fun okHttp(authInterceptor: Interceptor): OkHttpClient = OkHttpClient.Builder().addInterceptor(authInterceptor).build()
    fun retrofit(baseUrl: String, client: OkHttpClient, gson: Gson): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl).client(client).addConverterFactory(GsonConverterFactory.create(gson)).build()
}
