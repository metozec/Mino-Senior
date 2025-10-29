package com.example.minosenior.Network
import com.google.gson.annotations.SerializedName

data class Location(
    @SerializedName("uid") val uid: Int,
    @SerializedName("rid") val rid: Int,
    @SerializedName("location") val location: LocationData,
    @SerializedName("healthStatus") val healthStatus: Int
)
