package com.example.meteost3f.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

private const val COORDINATE_EPSILON = 0.01

/** Persiste la liste des villes favorites (JSON dans les SharedPreferences). */
class FavoritesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): List<LastLocation> {
        val raw = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<LastLocation>>(raw) }.getOrDefault(emptyList())
    }

    fun save(favorites: List<LastLocation>) {
        prefs.edit().putString(KEY_FAVORITES, json.encodeToString(favorites)).apply()
    }

    private companion object {
        const val PREFS_NAME = "meteost3f_prefs"
        const val KEY_FAVORITES = "favorites"
    }
}

fun LastLocation.isSamePlace(other: LastLocation): Boolean =
    abs(latitude - other.latitude) < COORDINATE_EPSILON &&
        abs(longitude - other.longitude) < COORDINATE_EPSILON
