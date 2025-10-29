package com.example.minosenior

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.minosenior.Network.AuthLocationResponse
import com.example.minosenior.Network.AuthResponse
import com.example.minosenior.Network.LocationData
import com.example.minosenior.Network.RetrofitClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.math.sqrt

class LocationMonitoringScreen : AppCompatActivity(), SensorEventListener  {
    //google 위치 서버 클라이언트 객체
    private var mFusedLocationProviderClient: FusedLocationProviderClient? = null
    // 사용자 마지막 위치 저장 변수
    private lateinit var mLastLocation: Location
    // 위치 요청 관리 객체
    private lateinit var mLocationRequest: LocationRequest
    // 위치 권한 요청시 사용되는 고유 요청 코드
    private val REQUEST_PERMISSION_LOCATION = 10
    // 위치 업데이트 요청 간격
    private val UPDATE_INTERVAL = 1000L // 1초

    //센서
    private val SHAKE_THRESHOLD_GRAVITY = 1.5F
    lateinit var sensorManager: SensorManager
    lateinit var accelerometer: Sensor

    //타이머
    private var timeInSeconds = 0
    private var virbrateAndAlarm = 0

    //위험 상태 변수
    private var healthStatus = 0
    private var isDanger = false

    // 진동과 알림
    lateinit var vibrator: Vibrator
    lateinit var notification: Uri
    lateinit var ringtone: Ringtone

    // text UI
    lateinit var locationText: TextView
    lateinit var locationSubText: TextView
    // health UI
    lateinit var healthCheckProgressBar: ProgressBar
    lateinit var healthCheckBtn: Button
    lateinit var healthText: TextView
    // warning UI
    lateinit var healthWarningProgressBar: ProgressBar
    lateinit var healthWarningText: TextView
    // danger UI
    lateinit var dangerCheckProgressBar: ProgressBar
    lateinit var dangerCheckBtn: Button
    lateinit var dangerText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_location_monitoring_screen)
        
        // text UI
        locationText = findViewById(R.id.locationText)
        locationSubText = findViewById(R.id.locationSubText)
        // health UI
        healthCheckProgressBar = findViewById(R.id.healthProgressBar)
        healthCheckBtn = findViewById(R.id.btnIsHealthBtn)
        healthText = findViewById(R.id.healthStatetext)
        // warning UI
        healthWarningProgressBar = findViewById(R.id.healthWarningProgressBar)
        healthWarningText = findViewById(R.id.healthWarningText)
        // danger UI
        dangerCheckProgressBar = findViewById(R.id.dangerProgressBar)
        dangerCheckBtn = findViewById(R.id.btnIsDangerBtn)
        dangerText = findViewById(R.id.healthDangertext)

        // 진동 객체 얻기
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = this.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator;
        } else {
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }

        // 소리 얻기
        notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        ringtone = RingtoneManager.getRingtone(applicationContext, notification)

        // SensorManager와 Accelerometer가 null인지 확인
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)!!

        val dynamicButton = Button(this)
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        dynamicButton.layoutParams = layoutParams

        val button2: Button = findViewById(R.id.btn_home)

        // 객체를 생성하고 위치 업데이트의 우선순위, 간격 설정
        mLocationRequest = LocationRequest.create().apply {
            //짧은 간격의 요청 고려
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
            // 위치 업데이트 주기
            interval = UPDATE_INTERVAL
            // 가장 빠른 위치 업데이트 주기
            fastestInterval = UPDATE_INTERVAL
        }

        // 권한 확인후 실행
        if (checkPermissionForLocation(this)) {
            startLocationUpdates()
        }

        button2.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }

        addOnBackPressedCallback()
    }

    override fun onResume() {
        super.onResume()
        // sensorManager와 accelerometer가 null이 아닌 경우에만 리스너 등록
        sensorManager?.let { sm ->
            accelerometer?.let { acc ->
                sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // sensorManager와 accelerometer가 null이 아닌 경우에만 리스너 해제
        accelerometer?.let {
            sensorManager?.unregisterListener(this)
        }
    }

    // 시작 위치 업데이트
    private fun startLocationUpdates() {
        // 위치 서비스 클라이언트 초기화
        //FusedLocationProviderClient의 인스턴스를 생성.
        mFusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
        //권한
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        //mLocationRequest에 따라 위치 업데이트를 요청하고 mLocationCallback에 전달
        // 기기의 위치에 관한 정기 업데이트를 요청하는 메서드 실행
        // 지정한 루퍼 스레드(Looper.myLooper())에서 콜백(mLocationCallback)으로 위치 업데이트를 요청
        mFusedLocationProviderClient!!.requestLocationUpdates(
            mLocationRequest,
            mLocationCallback,
            Looper.myLooper()
        )
    }

    //위치가 업데이트되면 호출
    // 시스템으로 부터 위치 정보를 콜백으로 받음
    private val mLocationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            locationResult.lastLocation?.let {
                mLastLocation = it
                changeOnLocation(mLastLocation)
            }
        }
    }

    //변경되는 위치 좌표 서버로 보냄
    private fun changeOnLocation(location: Location) {
        val tel = intent.getStringExtra("telIntent")
        val latitude = location.latitude
        val longitude = location.longitude
        Log.d("changeLocation", "위치좌표 서버로 보내는 중")
        Log.d("경도", "latitude: $latitude")
        Log.d("위도", "longitude: $longitude")

        val uidValue = intent.getIntExtra("uidValue", 0)

        val locationFactor = com.example.minosenior.Network.Location(
            uid = uidValue,
            rid = 0,
            LocationData(latitude, longitude),
            healthStatus
        )

        Log.d("locationFactor:", "location포맷: \\n${locationFactor}\"")
        
        // 서버에서 위험 정보 받을때 사용 
        val locationCall = RetrofitClient.authRetrofitInterFace.transmissionLocation(locationFactor)
        locationCall.enqueue(object : Callback<AuthLocationResponse> {
            override fun onResponse(call: Call<AuthLocationResponse>, response: Response<AuthLocationResponse>) {
                if (response.isSuccessful) {
                    val authResponse = response.body()
                    Log.d("스테이터스", "Status: ${authResponse?.status}")
                    Log.d("메세++지", "Message: ${authResponse?.message}")
                    Log.d("데이터", "Data: ${authResponse?.data}")
                    // 상태가 위험일 때
                    if (authResponse?.data?.deviationStatus == 2 || authResponse?.data?.dangerStatus == 2){
                        locationText.text = "위험"
                        locationSubText.text = tel.toString()

                        dangerCheckProgressBar.visibility = View.VISIBLE
                        dangerText.visibility = View.VISIBLE

                        healthWarningProgressBar.visibility = View.INVISIBLE
                        healthWarningText.visibility = View.INVISIBLE
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vibrator.vibrate(
                                VibrationEffect.createOneShot(
                                    500, VibrationEffect.DEFAULT_AMPLITUDE
                                )
                            )
                        } else {
                            vibrator.vibrate(500)
                        }
                        ringtone.play()
                    } else if (authResponse?.data?.deviationStatus == 1 || authResponse?.data?.dangerStatus == 1) {
                        locationText.text = "위험 지역 접근중!!"
                        locationSubText.text = ""

                        dangerCheckProgressBar.visibility = View.INVISIBLE
                        dangerText.visibility = View.INVISIBLE

                        healthWarningProgressBar.visibility = View.VISIBLE
                        healthWarningText.visibility = View.VISIBLE
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vibrator.vibrate(
                                VibrationEffect.createOneShot(
                                    500, VibrationEffect.DEFAULT_AMPLITUDE
                                )
                            )
                        } else {
                            vibrator.vibrate(500)
                        }
                        ringtone.play()
                    } else {
                        locationText.text = "위치 전송중..."
                        locationSubText.text = ""
                        dangerCheckProgressBar.visibility = View.INVISIBLE
                        dangerText.visibility = View.INVISIBLE

                        healthWarningProgressBar.visibility = View.INVISIBLE
                        healthWarningText.visibility = View.INVISIBLE
                    }

                    if (authResponse?.data?.gatherProgress == true) {

                        val intent = Intent(this@LocationMonitoringScreen, GatheringScreen::class.java)

                        startActivity(intent)
                    }
                } else {
//                    Log.e(
//                        "LocationData",
//                        "Error: ${response.code()} - ${response.message()}"
//                    )

                }
            }

            override fun onFailure(call: Call<AuthLocationResponse>, t: Throwable) {
                //Log.e("FailSendData", "Failure: ${t.message}", t)

            }
        })
    }
    // 권한 확인
    private fun checkPermissionForLocation(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                true
            } else {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                    REQUEST_PERMISSION_LOCATION
                )
                false
            }
        } else {
            true
        }
    }
    // 권한 요청 결과
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSION_LOCATION) {
            if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationUpdates()
            } else {
                Log.d("ttt", "onRequestPermissionsResult() _ 권한 허용 거부")
            }
        }
    }

    // 뒤로가기 버튼을 눌러도 다른 액티비티 화면으로 넘어가지 않음
    private fun addOnBackPressedCallback() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Add custom back press handling here if needed
            }
        }
        this.onBackPressedDispatcher.addCallback(this, callback)
    }
    //액티비티 파괴될때 호출
    override fun onDestroy() {
        super.onDestroy()
        mFusedLocationProviderClient?.removeLocationUpdates(mLocationCallback)
    }

    override fun onSensorChanged(event: SensorEvent?) {

        val tel = intent.getStringExtra("telIntent")

        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER){
            val axisX = event.values[0]
            val axisY = event.values[1]
            val axisZ = event.values[2]

            val gravityX = axisX / SensorManager.GRAVITY_EARTH
            val gravityY = axisY / SensorManager.GRAVITY_EARTH
            val gravityZ = axisZ / SensorManager.GRAVITY_EARTH

            val gForce = sqrt((gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ).toDouble())
            if (gForce > SHAKE_THRESHOLD_GRAVITY){

                Log.d("handShaking", "움직이는 중")

                HealthClickListener()


                if (isDanger){
                    dangerCheckProgressBar.visibility = View.VISIBLE
                    dangerCheckBtn.visibility = View.VISIBLE
                    dangerText.visibility = View.VISIBLE
                    // 위험 상태 업데이트
                    healthStatus = 2
                    locationText.text = "위험"
                    locationSubText.text = tel.toString()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                        vibrator.vibrate(
//                            VibrationEffect.createOneShot(
//                                500, VibrationEffect.DEFAULT_AMPLITUDE
//                            )
//                        )
                    } else {
                        //vibrator.vibrate(500)
                    }
                    //ringtone.play()
                } else {
                    healthCheckProgressBar.visibility = View.INVISIBLE
                    healthCheckBtn.visibility = View.INVISIBLE
                    healthText.visibility = View.INVISIBLE
                    timeInSeconds = 0
                }
            }
            else {
                //Log.d("not handShaking", "안 움직이는 중")

                timeInSeconds += 1
                virbrateAndAlarm += 1

                if (timeInSeconds >= 1500){
                    healthCheckProgressBar.visibility = View.VISIBLE
                    healthCheckBtn.visibility = View.VISIBLE
                    healthText.visibility = View.VISIBLE
                    locationText.text = "위험감지"
                    locationSubText.text = "버튼을 눌러 주십시오"
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Log.d("진동시작", timeInSeconds.toString())
//                        vibrator.vibrate(
//                            VibrationEffect.createOneShot(
//                                500, VibrationEffect.DEFAULT_AMPLITUDE
//
//                            )
//                        )
                    } else {
                        //vibrator.vibrate(500)
                    }
                }

                // 약 12초
                // 약 25초
                if (timeInSeconds >= 3000) {
                    healthCheckProgressBar.visibility = View.INVISIBLE
                    healthCheckBtn.visibility = View.INVISIBLE
                    healthText.visibility = View.INVISIBLE

                    dangerCheckProgressBar.visibility = View.VISIBLE
                    dangerCheckBtn.visibility = View.VISIBLE
                    dangerText.visibility = View.VISIBLE

                    isDanger = true
                    // 위험 상태 업데이트
                    healthStatus = 2
                    locationText.text = "위험"
                    locationSubText.text = tel.toString()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                        vibrator.vibrate(
//                            VibrationEffect.createOneShot(
//                                500, VibrationEffect.DEFAULT_AMPLITUDE
//                            )
//                        )
                    } else {
                        //vibrator.vibrate(500)
                    }
                    //ringtone.play()
                }

                HealthClickListener()

                Log.d("timeInSeconds", timeInSeconds.toString())

//                Toast.makeText(
//                    this@LocationMonitoringScreen,
//                    "not handShaking1: 안 움직이는 중",
//                    Toast.LENGTH_SHORT
//                ).show()

            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        Log.d("accuracyChanged", "센서 정확도 변하는중")
    }

    private fun HealthClickListener() {
        healthCheckBtn.setOnClickListener{
            healthCheckProgressBar.visibility = View.INVISIBLE
            healthCheckBtn.visibility = View.INVISIBLE
            healthText.visibility = View.INVISIBLE
            timeInSeconds = 0
            locationText.text = "위치 전송중..."
            locationSubText.text = ""
            vibrator.cancel()
        }

        dangerCheckBtn.setOnClickListener{
            dangerCheckProgressBar.visibility = View.INVISIBLE
            dangerCheckBtn.visibility = View.INVISIBLE
            dangerText.visibility = View.INVISIBLE
            // 정상 상태 업데이트
            healthStatus = 0
            timeInSeconds = 0
            locationText.text = "위치 전송중..."
            locationSubText.text = ""
            vibrator.cancel()
            ringtone.stop()
            isDanger = false
        }
    }
}
