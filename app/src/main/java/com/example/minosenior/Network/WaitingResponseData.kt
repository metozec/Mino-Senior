package com.example.minosenior.Network

import com.google.gson.annotations.SerializedName

data class WaitingResponseData(
    @SerializedName(value = "groupState") val groupState: Boolean,
    @SerializedName(value = "mTel") val mTel: String,
)
