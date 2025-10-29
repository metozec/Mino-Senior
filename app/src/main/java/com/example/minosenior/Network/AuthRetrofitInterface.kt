package com.example.minosenior.Network
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthRetrofitInterFace {
    @POST("/user/join/seniors") // @Method(api address)
    fun joinGroup(@Body user: User): /*응답*/Call<AuthResponse>

    @GET("/group/state")
    fun checkGroupStatus(@Query("gid") gid: String?): Call<WaitingAuthResponse>

    @DELETE("/user/join")
    fun deleteGroup(@Query("uid") uid : Int?): Call<Void>

    @POST("/location/report/senior") // @Method(api address)
    fun transmissionLocation(@Body location: Location): /*응답*/Call<AuthLocationResponse>

//    @DELETE("/user/join")
//    fun deletejoingroup(@Path("uid") uid: Int): Call<AuthResponse>
}