package com.example.minosenior.Network
import com.google.gson.annotations.SerializedName

data class LocationResponseData(
    @SerializedName("deviationStatus") val deviationStatus: Int,
    @SerializedName("dangerStatus") val dangerStatus: Int,
    @SerializedName("gatherStatus") val gatherStatus: Int,
    @SerializedName("gatherProgress") val gatherProgress: Boolean
)
