package com.example.diplomvarf

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity2 : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val textView = TextView(this).apply {
            text = "🎉 Добро пожаловать в приложение!\n\nВы успешно вошли!"
            textSize = 24f
            setPadding(24, 100, 24, 24)
        }

        val btnLogout = Button(this).apply {
            text = "🚪 Выйти"
            setOnClickListener {
                startActivity(Intent(this@MainActivity2, LoginActivity::class.java))
                finish()
            }
        }

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            addView(textView)
            addView(btnLogout)
        }

        setContentView(layout)
    }
}