package com.example.cityguardian

import org.osmdroid.util.GeoPoint


object PlacesMemoryStorage {

    val savedPlaces = mutableListOf<GeoPoint>()


    fun addPlace(point: GeoPoint) {
        savedPlaces.add(point)
    }


    fun clearPlaces() {
        savedPlaces.clear()
    }
}