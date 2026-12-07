package com.example.mycityweatherapp

data class City(
    val englishName: String,
    val chineseName: String,
    val targetLocation: String,
    val latitude: Double,
    val longitude: Double
) {
    override fun toString(): String {
        return "$englishName ($chineseName)"
    }
}
