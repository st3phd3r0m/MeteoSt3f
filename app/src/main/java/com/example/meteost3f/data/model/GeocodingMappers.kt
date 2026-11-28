package com.example.meteost3f.data.model

import com.example.meteost3f.data.LastLocation

fun GeocodingResult.toLocation(): LastLocation =
    LastLocation(listOfNotNull(name, country).joinToString(", "), latitude, longitude)

/** Libellé détaillé (avec la région) pour distinguer les homonymes dans les suggestions. */
val GeocodingResult.detailedLabel: String
    get() = listOfNotNull(name, admin1, country).distinct().joinToString(", ")
