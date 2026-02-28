package com.example.diplomvarf

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager

class LoginActivity : AppCompatActivity() {

    private lateinit var etLogin: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnGoToRegister: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etLogin = findViewById(R.id.etLogin)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnGoToRegister = findViewById(R.id.btnGoToRegister)

        btnLogin.setOnClickListener {
            val login = etLogin.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (login.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "⚠️ Введи логин и пароль!", Toast.LENGTH_SHORT).show()
            } else {
                checkUser(login, password)
            }
        }

        btnGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun checkUser(login: String, password: String) {
        CoroutineScope(Dispatchers.IO).launch {
            var connection: Connection? = null

            try {
                Class.forName("com.mysql.jdbc.Driver")

                val url = "jdbc:mysql://cfif31.ru:3306/ISPr25-21_ZvaginchevSA_Kursovoi25?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                val dbUser = "ISPr25-21_ZvaginchevSA"
                val dbPassword = "ISPr25-21_ZvaginchevSA"

                connection = DriverManager.getConnection(url, dbUser, dbPassword)

                val stmt = connection.prepareStatement(
                    "SELECT * FROM users WHERE login = ? AND password = ? LIMIT 1"
                )
                stmt.setString(1, login)
                stmt.setString(2, password)

                val rs = stmt.executeQuery()

                if (rs.next()) {
                    // ✅ Пользователь найден!
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@LoginActivity, "✅ Добро пожаловать, $login!", Toast.LENGTH_SHORT).show()

                        // 👤 ПРОВЕРЯЕМ АДМИНА (логин = "1")
                        val isAdmin = (login == "1")

                        // 🚀 Переход на карту
                        val intent = Intent(this@LoginActivity, MapActivity::class.java)
                        intent.putExtra("IS_ADMIN", isAdmin)
                        startActivity(intent)
                        finish()
                    }
                } else {
                    // ❌ Неверный логин или пароль
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@LoginActivity, "❌ Неверный логин или пароль!", Toast.LENGTH_SHORT).show()
                    }
                }

                rs.close()
                stmt.close()

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@LoginActivity, "❌ Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                }
                e.printStackTrace()
            } finally {
                connection?.close()
            }
        }
    }
}