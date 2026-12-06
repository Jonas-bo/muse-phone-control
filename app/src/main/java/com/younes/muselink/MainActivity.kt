package com.younes.muselink

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var statusText: TextView
    private lateinit var lastCommandText: TextView
    private lateinit var timeText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.status_text)
        lastCommandText = findViewById(R.id.last_command_text)
        timeText = findViewById(R.id.time_text)

        findViewById<Button>(R.id.btn_start_service).setOnClickListener {
            requestPermissionsIfNeeded()
            PollService.start(this)
            Toast.makeText(this, "تم تشغيل الخدمة", Toast.LENGTH_SHORT).show()
            refresh()
        }
        findViewById<Button>(R.id.btn_test_ring).setOnClickListener {
            CommandExecutor.ring(this)
            Toast.makeText(this, "رنين تجريبي", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_stop_ring).setOnClickListener {
            CommandExecutor.stopRing()
            Toast.makeText(this, "تم إيقاف الرنين", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_alarm_permission).setOnClickListener {
            openExactAlarmSettings()
        }

        val msg = intent.getStringExtra("muse_message")
        if (!msg.isNullOrEmpty()) {
            lastCommandText.text = "رسالة: $msg"
        }

        requestPermissionsIfNeeded()
        PollService.start(this)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val prefs = getSharedPreferences("muselink", Context.MODE_PRIVATE)
        val lastPoll = prefs.getLong("last_poll", 0L)
        val lastCmd = prefs.getString("last_command", "لا يوجد بعد")
        val lastId = prefs.getString("last_id", "-")
        val running = PollService.isRunning
        statusText.text = if (running) {
            "متصل ✓ — آخر فحص: " + if (lastPoll > 0) {
                android.text.format.DateFormat.format("HH:mm:ss", lastPoll)
            } else {
                "لم يتم بعد"
            }
        } else {
            "الخدمة متوقفة — اضغط زر التشغيل"
        }
        lastCommandText.text = "آخر أمر: $lastCmd (id: $lastId)"
        timeText.text = "الوقت الآن: " +
            android.text.format.DateFormat.format("yyyy-MM-dd HH:mm:ss", System.currentTimeMillis())
    }

    private fun requestPermissionsIfNeeded() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) {
            requestPermissions(needed.toTypedArray(), 1001)
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= 31) {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!am.canScheduleExactAlarms()) {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
                return
            }
        }
        Toast.makeText(this, "إذن المنبه الدقيق مفعّل", Toast.LENGTH_SHORT).show()
    }
}
