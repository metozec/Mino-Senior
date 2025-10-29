package com.example.minosenior
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import android.util.Log
import android.widget.Button
import android.widget.Toast
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import android.widget.EditText
import androidx.activity.OnBackPressedCallback
import androidx.core.widget.doAfterTextChanged
import com.example.minosenior.Network.AuthResponse
import com.example.minosenior.Network.RetrofitClient
import com.example.minosenior.Network.User


class GroupJoinScreen : AppCompatActivity() {

    private lateinit var firstNumber: EditText
    private lateinit var secondNumber: EditText
    private lateinit var thirdNumber: EditText
    private lateinit var forthNumber: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_group_join_screen)

        firstNumber = findViewById(R.id.firstNumber_EditText)
        secondNumber = findViewById(R.id.secondNumber_EditText)
        thirdNumber = findViewById(R.id.thirdNumber_EditText)
        forthNumber = findViewById(R.id.forthNumber_EditText)

        // EditText의 텍스트가 변경되었을때 실행되는 함수
        firstNumber.doAfterTextChanged {
            if (firstNumber.text.isNotEmpty())
            {
                secondNumber.requestFocus()
            }
        }

        secondNumber.doAfterTextChanged {
            if (secondNumber.text.isNotEmpty())
            {
                thirdNumber.requestFocus()
            }
            else
            {
                firstNumber.requestFocus()
            }
        }

        thirdNumber.doAfterTextChanged {
            if (thirdNumber.text.isNotEmpty())
            {
                forthNumber.requestFocus()
            }
            else
            {
                secondNumber.requestFocus()
            }
        }

        forthNumber.doAfterTextChanged {
            if (forthNumber.text.isEmpty())
            {
                thirdNumber.requestFocus();
            }
        }

        val button: Button = findViewById(R.id.btn_wait_group)
        button.setOnClickListener {
            // EditText에서 문자열 가져오기
            val inputFirstText = firstNumber.text.toString().trim()
            val inputSecondText = secondNumber.text.toString().trim()
            val inputThirdText = thirdNumber.text.toString().trim()
            val inputForthText = forthNumber.text.toString().trim()

            // 모든 EditText가 비어있는지 확인
            if (inputFirstText.isEmpty() && inputSecondText.isEmpty() && inputThirdText.isEmpty() && inputForthText.isEmpty()) {

            } else {
                // Join Group Example
                val user = User(gid = "$inputFirstText$inputSecondText$inputThirdText$inputForthText")


                // Retrofit 요청
                val joinCall = RetrofitClient.authRetrofitInterFace.joinGroup(user)
                joinCall.enqueue(object : Callback<AuthResponse> {
                    override fun onResponse(
                        call: Call<AuthResponse>,
                        response: Response<AuthResponse>
                    ) {
                        if (response.isSuccessful) {
                            val authResponse = response.body()
                            Log.d("GroupJoinScreen", "Status: ${authResponse?.status}")
                            Log.d("GroupJoinScreen", "Message: ${authResponse?.message}")
                            Log.d("GroupJoinScreen", "Data: ${authResponse?.data}")

                            // UID 값 추출 및 사용
                            val uidFromResponse = authResponse?.data?.uid

                            Log.d("GroupJoinScreen", "UID from response: $uidFromResponse")

                            // 네트워크 요청이 성공하면 새로운 액티비티 시작
                            val intent = Intent(this@GroupJoinScreen, WaitingScreen::class.java)

                            intent.putExtra("uidIntent", uidFromResponse)
                            intent.putExtra("gid", "$inputFirstText$inputSecondText$inputThirdText$inputForthText")
                            startActivity(intent)


                        } else {
                            // 에러 처리
                            Log.e(
                                "GroupJoinScreen",
                                "Error: ${response.code()} - ${response.message()}"
                            )

                            // 네트워크 요청이 실패해도 일단 시작
//                            val intent = Intent(this@GroupJoinScreen, WaitingScreen::class.java)
//                            intent.putExtra("uidIntent", uidFromResponse)
//                            startActivity(intent)
                        }
                    }

                    override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                        // 실패 처리
                        Log.e("GroupJoinScreen", "Failure: ${t.message}", t)
                    }
                })
            }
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