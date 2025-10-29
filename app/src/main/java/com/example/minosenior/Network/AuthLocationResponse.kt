package com.example.minosenior.Network
import com.google.gson.annotations.SerializedName

data class AuthLocationResponse(
    @SerializedName(value = "status") val status: String,
    @SerializedName(value = "message") val message: String,
    @SerializedName(value = "data") val data: LocationResponseData
)
