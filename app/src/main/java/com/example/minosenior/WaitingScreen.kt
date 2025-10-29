package com.example.minosenior

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.minosenior.Network.AuthResponse
import com.example.minosenior.Network.RetrofitClient
import com.example.minosenior.Network.WaitingAuthResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class WaitingScreen : AppCompatActivity() {
    private lateinit var uidTextView: TextView
    val totalRetries : Int = 999
    private var retryCount = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_waiting_screen)

        uidTextView = findViewById(R.id.uidText)

        val uid = intent.getIntExtra("uidIntent", 0)
        Log.d("WaitingScreen", "UID: $uid")

        val gid = intent.getStringExtra("gid")

        // UID 값을 TextView에 설정
        uidTextView.text = uid.toString()


        // Check Group Status Example
        val checkStatusCall = RetrofitClient.authRetrofitInterFace.checkGroupStatus(gid)
        checkStatusCall.enqueue(object : Callback<WaitingAuthResponse> {
            override fun onResponse(call: Call<WaitingAuthResponse>, response: Response<WaitingAuthResponse>) {
                if (response.isSuccessful) {
                    val authResponse = response.body()
                    Log.d("스테이터스", "Status: ${authResponse?.status}")
                    Log.d("메세지", "Message: ${authResponse?.message}")
                    Log.d("데이터", "Data: ${authResponse?.data}")

                    // UID 값 추출 및 사용
                    val isgroupState = authResponse?.data?.groupState
                    // 전화번호 값 추출 및 사용
                    val mtel = authResponse?.data?.mTel.toString()
                    Log.d("tel", mtel)

                    if (isgroupState == false) {
                        if (retryCount++ < totalRetries) {
                            Toast.makeText(
                                this@WaitingScreen,
                                "Retrying API Call -  ($retryCount / $totalRetries)",
                                Toast.LENGTH_SHORT
                            ).show()
                            call.clone().enqueue(this)
                        }
                        // isgroupState가 false여도 화면 전환 // 임시
//                        val intent = Intent(this@WaitingScreen, LocationMonitoringScreen::class.java)
//                        startActivity(intent)
                    } else {
                        // Show a Toast message for the successful status check

                        // isgroupState가 true면 화면 전환
                        val intent =
                            Intent(this@WaitingScreen, LocationMonitoringScreen::class.java)
                        intent.putExtra("uidValue", uid)
                        intent.putExtra("telIntent", mtel)
                        startActivity(intent)
                    }
                } else {
                    // 통신이 실패했을때
//                    if (retryCount++ < totalRetries) {
//                        Toast.makeText(
//                            this@WaitingScreen,
//                            "Retrying API Call -  ($retryCount / $totalRetries)",
//                            Toast.LENGTH_SHORT
//                        ).show()
//                        call.clone().enqueue(this)
//                    }
                }
            }

            override fun onFailure(call: Call<WaitingAuthResponse>, t: Throwable) {
                // 실패 처리
                Log.e("WaitingScreen", "Failure: ${t.message}", t)

            }
        })


        val button1: Button = findViewById(R.id.btn_GroupOut)
        button1.setOnClickListener {

            val deleteUID = RetrofitClient.authRetrofitInterFace.deleteGroup(uid)
            deleteUID.enqueue(object : Callback<Void> {
                override fun onResponse(call: Call<Void>, response: Response<Void>) {
                    if (response.isSuccessful) {
                        Log.d("Delete", "deleteGroup")
                    }
                }

                override fun onFailure(call: Call<Void>, t: Throwable) {
                    Log.d("Fail", "deleteFail")
                }
            })

            val intent = Intent(this, GroupJoinScreen::class.java)

            startActivity(intent)
        }

        val button2: Button = findViewById(R.id.btn_home)
        button2.setOnClickListener {

            val intent = Intent(this, MainActivity::class.java)

            startActivity(intent)
        }
        addOnBackPressedCallback()

    }

    private fun addOnBackPressedCallback() {
        val callback = object : OnBackPressedCallback(true){
            override fun handleOnBackPressed() {
            }
        }
        this.onBackPressedDispatcher.addCallback(this, callback)
    }
}