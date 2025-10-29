package com.example.minosenior

import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Button
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity


class MainActivity : AppCompatActivity() {
    // 뒤로가기 버튼 시간 확인 변수
    var backPressedTime: Long = 0L
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        val button: Button = findViewById(R.id.btn_groupJoin)

        // 버튼 누르면 화면 전환
        button.setOnClickListener {

            //val intent = Intent(this, GroupJoinScreen::class.java)
            val intent = Intent(this, GroupJoinScreen::class.java)
            startActivity(intent)
        }

        addOnBackPressedCallback()
    }
    // 버튼 두번 누르면 종료 함수
    private fun addOnBackPressedCallback() {
        val callback = object : OnBackPressedCallback(true){
            override fun handleOnBackPressed() {
                if(System.currentTimeMillis() - backPressedTime >=1500 ) {
                    backPressedTime = System.currentTimeMillis()

                } else {
                    finishAffinity()
                }
            }
        }
        this.onBackPressedDispatcher.addCallback(this, callback)
    }
}