package com.example.coach.data

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProductByBarcode(@Path("barcode") barcode: String): OffProductResponse

    @GET("cgi/search.pl")
    suspend fun searchProducts(
        @Query("search_terms") query: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): OffSearchResponse
}

data class OffProductResponse(
    val code: String?,
    val product: OffProduct?,
    val status: Int
)

data class OffProduct(
    @SerializedName("product_name") val productName: String?,
    val brands: String?,
    val nutriments: OffNutriments?
)

data class OffNutriments(
    @SerializedName("energy-kcal_100g") val energyKcal100g: Double?,
    @SerializedName("proteins_100g") val proteins100g: Double?,
    @SerializedName("fat_100g") val fat100g: Double?,
    @SerializedName("carbohydrates_100g") val carbohydrates100g: Double?,
    // --- Микронутриенты ---
    @SerializedName("fiber_100g") val fiber100g: Double?,
    @SerializedName("salt_100g") val salt100g: Double?,
    @SerializedName("sodium_100g") val sodium100g: Double?,
    @SerializedName("sugars_100g") val sugars100g: Double?
)

data class OffSearchResponse(
    val products: List<OffProduct>?
)

object ApiClient {
    private const val BASE_URL = "https://world.openfoodfacts.org/"

    val api: OpenFoodFactsApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenFoodFactsApi::class.java)
    }
}
