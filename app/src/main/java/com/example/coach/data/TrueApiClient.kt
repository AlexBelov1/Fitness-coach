package com.example.coach.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface TrueApi {
    /**
     * Пример метода API Каталога: получение краткой информации о карточке по GTIN.
     * Точный путь и параметры зависят от версии API — см. docs.crpt.ru.
     */
    @GET("v3/short-product")
    suspend fun getShortProduct(
        @Header("Authorization") auth: String,
        @Query("gtin") gtin: String
    ): TrueApiProductResponse
}

data class TrueApiProductResponse(
    val gtin: String?,
    val productName: String?,
    val brand: String?,
    val productGroup: String?,
    val calories: Double? = null,
    val proteins: Double? = null,
    val fats: Double? = null,
    val carbs: Double? = null
)

object TrueApiClient {
    private const val BASE_URL = "https://апи.честныйзнак.рф/" // уточни актуальный домен в документации

    val api: TrueApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TrueApi::class.java)
    }
}
