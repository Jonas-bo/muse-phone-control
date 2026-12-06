package com.younes.muselink

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

class MessageActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        setContentView(R.layout.activity_message)
        val text = intent.getStringExtra("muse_message") ?: "رسالة من Muse"
        findViewById<TextView>(R.id.message_text).text = text
        findViewById<Button>(R.id.btn_close_message).setOnClickListener { finish() }
        findViewById<Button>(R.id.btn_stop_ring_message).setOnClickListener {
            CommandExecutor.stopRing()
            finish()
        }
    }
}
