package com.example.coach.data

object MediaResolver {
    /** Превращает относительный путь из JSON в полный URI для Coil. */
    fun resolveAssetPath(relativePath: String?): String? {
        if (relativePath.isNullOrBlank()) return null
        return "file:///android_asset/$relativePath"
    }
}
