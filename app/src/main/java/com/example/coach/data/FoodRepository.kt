package com.example.coach.data

import com.example.coach.data.db.AppDatabase
import com.example.coach.data.db.FoodProductEntity

class FoodRepository(
    private val db: AppDatabase,
    private val api: OpenFoodFactsApi
) {

    /** Конвертация sodium (г) в соль (г): соль = натрий × 2.5. */
    private fun saltFromNutriments(n: OffNutriments?): Double {
        if (n == null) return 0.0
        return n.salt100g ?: (n.sodium100g?.times(2.5) ?: 0.0)
    }

    suspend fun getProductByBarcode(barcode: String): FoodProductEntity? {
        db.foodDao().getProductByBarcode(barcode)?.let { return it }

        return try {
            val response = api.getProductByBarcode(barcode)
            if (response.status == 1 && response.product != null) {
                val p = response.product
                val n = p.nutriments
                val product = FoodProductEntity(
                    barcode = barcode,
                    name = p.productName?.takeIf { it.isNotBlank() } ?: "Продукт $barcode",
                    brand = p.brands,
                    caloriesPer100g = n?.energyKcal100g ?: 0.0,
                    proteinsPer100g = n?.proteins100g ?: 0.0,
                    fatsPer100g = n?.fat100g ?: 0.0,
                    carbsPer100g = n?.carbohydrates100g ?: 0.0,
                    fiberPer100g = n?.fiber100g ?: 0.0,
                    saltPer100g = saltFromNutriments(n),
                    sugarPer100g = n?.sugars100g ?: 0.0,
                    isUserCreated = false
                )
                db.foodDao().insertProduct(product)
                product
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchProducts(query: String): List<FoodProductEntity> {
        val local = db.foodDao().searchProducts(query)
        if (local.isNotEmpty()) return local

        return try {
            val response = api.searchProducts(query)
            val products = response.products?.mapNotNull { p ->
                val n = p.nutriments ?: return@mapNotNull null
                val name = p.productName?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val barcode = "off_${name.hashCode()}_${System.currentTimeMillis()}"
                FoodProductEntity(
                    barcode = barcode,
                    name = name,
                    brand = p.brands,
                    caloriesPer100g = n.energyKcal100g ?: 0.0,
                    proteinsPer100g = n.proteins100g ?: 0.0,
                    fatsPer100g = n.fat100g ?: 0.0,
                    carbsPer100g = n.carbohydrates100g ?: 0.0,
                    fiberPer100g = n.fiber100g ?: 0.0,
                    saltPer100g = saltFromNutriments(n),
                    sugarPer100g = n.sugars100g ?: 0.0,
                    isUserCreated = false
                )
            } ?: emptyList()

            products.forEach { db.foodDao().insertProduct(it) }
            products
        } catch (_: Exception) {
            emptyList()
        }
    }
}
