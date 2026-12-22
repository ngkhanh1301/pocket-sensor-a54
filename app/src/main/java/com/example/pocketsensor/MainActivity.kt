package com.example.pocketsensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelSensor: Sensor? = null
    private var magSensor: Sensor? = null
    private var lightSensor: Sensor? = null
    private var linearAccelSensor: Sensor? = null

    private var vibrator: Vibrator? = null

    // UI Header & Tabs
    private lateinit var tvHeaderTitle: TextView
    private lateinit var panelLevel: LinearLayout
    private lateinit var panelCompass: LinearLayout
    private lateinit var panelLight: LinearLayout
    private lateinit var panelVibration: LinearLayout
    private lateinit var tabButtons: List<MaterialButton>

    // Level views
    private lateinit var bubbleLevelView: BubbleLevelView
    private lateinit var tvAngleX: TextView
    private lateinit var tvAngleY: TextView
    private lateinit var tvLevelStatus: TextView

    // Compass & EMF views
    private lateinit var compassView: CompassView
    private lateinit var tvCompassHeading: TextView
    private lateinit var tvMagneticValue: TextView
    private lateinit var progressMagnetic: ProgressBar
    private lateinit var tvMagneticHint: TextView

    // Light views
    private lateinit var tvLuxValue: TextView
    private lateinit var progressLux: ProgressBar
    private lateinit var tvLuxLabel: TextView

    // Vibration views
    private lateinit var vibrationGraphView: VibrationGraphView
    private lateinit var tvVibCurrent: TextView
    private lateinit var tvVibPeak: TextView
    private lateinit var tvVibStatus: TextView

    // Sensor state
    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false

    private var smoothXDeg = 0f
    private var smoothYDeg = 0f
    private var rawXDeg = 0f
    private var rawYDeg = 0f
    private var offsetXDeg = 0f
    private var offsetYDeg = 0f
    private var wasBalanced = false

    private var smoothAzimuth = 0f
    private var lastEmfBuzzTime = 0L

    private var gravityMag = SensorManager.GRAVITY_EARTH
    private var peakVibration = 0f
    private var currentTab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
        linearAccelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        bindViews()
        setupTabsAndButtons()
        selectTab(0)
    }

    override fun onResume() {
        super.onResume()
        accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        lightSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        linearAccelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    private fun bindViews() {
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        panelLevel = findViewById(R.id.panelLevel)
        panelCompass = findViewById(R.id.panelCompass)
        panelLight = findViewById(R.id.panelLight)
        panelVibration = findViewById(R.id.panelVibration)

        tabButtons = listOf(
            findViewById(R.id.tabLevel),
            findViewById(R.id.tabCompass),
            findViewById(R.id.tabLight),
            findViewById(R.id.tabVibration)
        )

        bubbleLevelView = findViewById(R.id.bubbleLevelView)
        tvAngleX = findViewById(R.id.tvAngleX)
        tvAngleY = findViewById(R.id.tvAngleY)
        tvLevelStatus = findViewById(R.id.tvLevelStatus)

        compassView = findViewById(R.id.compassView)
        tvCompassHeading = findViewById(R.id.tvCompassHeading)
        tvMagneticValue = findViewById(R.id.tvMagneticValue)
        progressMagnetic = findViewById(R.id.progressMagnetic)
        tvMagneticHint = findViewById(R.id.tvMagneticHint)

        tvLuxValue = findViewById(R.id.tvLuxValue)
        progressLux = findViewById(R.id.progressLux)
        tvLuxLabel = findViewById(R.id.tvLuxLabel)

        vibrationGraphView = findViewById(R.id.vibrationGraphView)
        tvVibCurrent = findViewById(R.id.tvVibCurrent)
        tvVibPeak = findViewById(R.id.tvVibPeak)
        tvVibStatus = findViewById(R.id.tvVibStatus)
    }

    private fun setupTabsAndButtons() {
        tabButtons.forEachIndexed { index, button ->
            button.setOnClickListener { selectTab(index) }
        }

        // Hiệu chuẩn 0° hữu ích trên Galaxy A54 do cụm camera sau lồi
        findViewById<MaterialButton>(R.id.btnCalibrateLevel).setOnClickListener {
            offsetXDeg = rawXDeg
            offsetYDeg = rawYDeg
            buzz(35L)
        }

        findViewById<MaterialButton>(R.id.btnResetCalibrate).setOnClickListener {
            offsetXDeg = 0f
            offsetYDeg = 0f
            buzz(25L)
        }

        findViewById<MaterialButton>(R.id.btnResetVib).setOnClickListener {
            peakVibration = 0f
            vibrationGraphView.clear()
            tvVibPeak.text = "0.00 m/s²"
            tvVibCurrent.text = "0.00 m/s²"
            tvVibStatus.text = "Đã đặt lại đồ thị"
        }
    }

    private fun selectTab(index: Int) {
        currentTab = index
        panelLevel.visibility = if (index == 0) View.VISIBLE else View.GONE
        panelCompass.visibility = if (index == 1) View.VISIBLE else View.GONE
        panelLight.visibility = if (index == 2) View.VISIBLE else View.GONE
        panelVibration.visibility = if (index == 3) View.VISIBLE else View.GONE

        tvHeaderTitle.text = when (index) {
            0 -> "Thước Thủy"
            1 -> "La Bàn & Từ Trường"
            2 -> "Đo Độ Sáng"
            else -> "Đồ Thị Rung Chấn"
        }

        val activeBg = ContextCompat.getColor(this, R.color.accent)
        val inactiveBg = ContextCompat.getColor(this, R.color.btn_secondary)
        val activeText = ContextCompat.getColor(this, R.color.text_primary)
        val inactiveText = ContextCompat.getColor(this, R.color.text_secondary)

        tabButtons.forEachIndexed { i, btn ->
            btn.setBackgroundColor(if (i == index) activeBg else inactiveBg)
            btn.setTextColor(if (i == index) activeText else inactiveText)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, accelValues, 0, 3)
                hasAccel = true
                handleLevelUpdate(event.values[0], event.values[1], event.values[2])
                if (linearAccelSensor == null) {
                    val mag = sqrt(
                        event.values[0] * event.values[0] +
                            event.values[1] * event.values[1] +
                            event.values[2] * event.values[2]
                    )
                    gravityMag = 0.9f * gravityMag + 0.1f * mag
                    handleVibrationUpdate(abs(mag - gravityMag))
                }
                if (hasMag) handleCompassUpdate()
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magValues, 0, 3)
                hasMag = true
                handleMagneticFieldUpdate(event.values[0], event.values[1], event.values[2])
                if (hasAccel) handleCompassUpdate()
            }

            Sensor.TYPE_LIGHT -> {
                handleLightUpdate(event.values[0])
            }

            Sensor.TYPE_LINEAR_ACCELERATION -> {
                val mag = sqrt(
                    event.values[0] * event.values[0] +
                        event.values[1] * event.values[1] +
                        event.values[2] * event.values[2]
                )
                handleVibrationUpdate(mag)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun handleLevelUpdate(ax: Float, ay: Float, az: Float) {
        val xDeg = Math.toDegrees(atan2(ax.toDouble(), sqrt((ay * ay + az * az).toDouble()))).toFloat()
        val yDeg = Math.toDegrees(atan2(ay.toDouble(), sqrt((ax * ax + az * az).toDouble()))).toFloat()

        rawXDeg = xDeg
        rawYDeg = yDeg

        val calibratedX = xDeg - offsetXDeg
        val calibratedY = yDeg - offsetYDeg

        val alpha = 0.18f
        smoothXDeg += alpha * (calibratedX - smoothXDeg)
        smoothYDeg += alpha * (calibratedY - smoothYDeg)

        val balanced = abs(smoothXDeg) < 1.0f && abs(smoothYDeg) < 1.0f
        if (currentTab == 0) {
            bubbleLevelView.updateAngles(smoothXDeg, smoothYDeg, balanced)
            tvAngleX.text = String.format(Locale.getDefault(), "%.1f°", smoothXDeg)
            tvAngleY.text = String.format(Locale.getDefault(), "%.1f°", smoothYDeg)
            if (balanced) {
                tvLevelStatus.text = "Cân bằng chuẩn (0°)"
                tvLevelStatus.setTextColor(ContextCompat.getColor(this, R.color.accent))
                if (!wasBalanced) buzz(28L)
            } else {
                tvLevelStatus.text = "Chưa cân bằng — nghiêng nhẹ để vào tâm"
                tvLevelStatus.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            }
        }
        wasBalanced = balanced
    }

    private fun handleCompassUpdate() {
        val ok = SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)
        if (!ok) return

        SensorManager.getOrientation(rotationMatrix, orientationAngles)
        var azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
        if (azimuth < 0f) azimuth += 360f

        // Làm mượt góc quay tránh giật khi đi qua ranh giới 359° -> 0°
        var diff = azimuth - smoothAzimuth
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        smoothAzimuth = (smoothAzimuth + 0.18f * diff + 360f) % 360f

        if (currentTab == 1) {
            compassView.updateAzimuth(smoothAzimuth)
            tvCompassHeading.text = String.format(
                Locale.getDefault(),
                "%.0f° — %s",
                smoothAzimuth,
                directionLabel(smoothAzimuth)
            )
        }
    }

    private fun directionLabel(deg: Float): String = when {
        deg >= 337.5f || deg < 22.5f -> "Bắc"
        deg < 67.5f -> "Đông Bắc"
        deg < 112.5f -> "Đông"
        deg < 157.5f -> "Đông Nam"
        deg < 202.5f -> "Nam"
        deg < 247.5f -> "Tây Nam"
        deg < 292.5f -> "Tây"
        else -> "Tây Bắc"
    }

    private fun handleMagneticFieldUpdate(mx: Float, my: Float, mz: Float) {
        val strength = sqrt(mx * mx + my * my + mz * mz)
        if (currentTab != 1) return

        tvMagneticValue.text = String.format(Locale.getDefault(), "%.0f µT", strength)
        progressMagnetic.progress = strength.toInt().coerceIn(0, 150)

        when {
            strength >= 80f -> {
                tvMagneticHint.text = "Phát hiện từ trường mạnh (nam châm / loa / thiết bị điện)!"
                tvMagneticHint.setTextColor(ContextCompat.getColor(this, R.color.danger))
                val now = System.currentTimeMillis()
                if (now - lastEmfBuzzTime > 700L) {
                    lastEmfBuzzTime = now
                    buzz(30L)
                }
            }
            strength >= 60f -> {
                tvMagneticHint.text = "Từ trường hơi cao hơn mức nền"
                tvMagneticHint.setTextColor(ContextCompat.getColor(this, R.color.warn))
            }
            else -> {
                tvMagneticHint.text = "Mức nền bình thường (~30–60 µT)"
                tvMagneticHint.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            }
        }
    }

    private fun handleLightUpdate(lux: Float) {
        if (currentTab != 2) return

        tvLuxValue.text = String.format(Locale.getDefault(), "%.0f", lux)
        progressLux.progress = lux.toInt().coerceIn(0, 1000)

        val (label, colorRes) = when {
            lux < 50f -> "Rất tối — hợp phòng ngủ" to R.color.text_secondary
            lux < 250f -> "Dịu — sinh hoạt nhẹ" to R.color.accent_cyan
            lux < 650f -> "Đủ sáng — học & làm việc tốt" to R.color.accent
            lux < 2000f -> "Rất sáng — gần cửa sổ / đèn mạnh" to R.color.warn
            else -> "Ánh sáng gắt / ngoài trời" to R.color.danger
        }
        tvLuxLabel.text = label
        tvLuxLabel.setTextColor(ContextCompat.getColor(this, colorRes))
    }

    private fun handleVibrationUpdate(magnitude: Float) {
        val filtered = if (magnitude < 0.08f) 0f else magnitude
        if (filtered > peakVibration) {
            peakVibration = filtered
        }
        if (currentTab != 3) return

        vibrationGraphView.addSample(filtered)
        tvVibCurrent.text = String.format(Locale.getDefault(), "%.2f m/s²", filtered)
        tvVibPeak.text = String.format(Locale.getDefault(), "%.2f m/s²", peakVibration)

        tvVibStatus.text = when {
            filtered >= 5.0f -> "Rung rất mạnh"
            filtered >= 1.5f -> "Rung rõ rệt"
            filtered >= 0.3f -> "Rung nhẹ"
            else -> "Yên tĩnh"
        }
    }

    private fun buzz(ms: Long) {
        vibrator?.let {
            it.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
}
