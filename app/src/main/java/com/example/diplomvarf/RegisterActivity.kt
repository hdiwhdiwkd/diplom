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

class RegisterActivity : AppCompatActivity() {

    private lateinit var etRegLogin: EditText
    private lateinit var etRegPassword: EditText
    private lateinit var etRegPasswordConfirm: EditText
    private lateinit var btnRegister: Button
    private lateinit var btnGoToLogin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        etRegLogin = findViewById(R.id.etRegLogin)
        etRegPassword = findViewById(R.id.etRegPassword)
        etRegPasswordConfirm = findViewById(R.id.etRegPasswordConfirm)
        btnRegister = findViewById(R.id.btnRegister)
        btnGoToLogin = findViewById(R.id.btnGoToLogin)

        btnRegister.setOnClickListener {
            val login = etRegLogin.text.toString().trim()
            val password = etRegPassword.text.toString().trim()
            val passwordConfirm = etRegPasswordConfirm.text.toString().trim()

            if (login.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "⚠️ Заполни все поля!", Toast.LENGTH_SHORT).show()
            } else if (password != passwordConfirm) {
                Toast.makeText(this, "❌ Пароли не совпадают!", Toast.LENGTH_SHORT).show()
            } else if (password.length < 4) {
                Toast.makeText(this, "⚠️ Пароль минимум 4 символа!", Toast.LENGTH_SHORT).show()
            } else {
                registerUser(login, password)
            }
        }

        btnGoToLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun registerUser(login: String, password: String) {
        CoroutineScope(Dispatchers.IO).launch {
            var connection: Connection? = null

            try {
                Class.forName("com.mysql.jdbc.Driver")

                val url = "jdbc:mysql://cfif31.ru:3306/ISPr25-21_ZvaginchevSA_Kursovoi25?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                val dbUser = "ISPr25-21_ZvaginchevSA"
                val dbPassword = "ISPr25-21_ZvaginchevSA"

                connection = DriverManager.getConnection(url, dbUser, dbPassword)

                val checkStmt = connection.prepareStatement("SELECT * FROM users WHERE login = ? LIMIT 1")
                checkStmt.setString(1, login)
                val rs = checkStmt.executeQuery()

                if (rs.next()) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@RegisterActivity, "❌ Такой логин уже занят!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val insertStmt = connection.prepareStatement(
                        "INSERT INTO users (login, password, role_id) VALUES (?, ?, 1)"
                    )
                    insertStmt.setString(1, login)
                    insertStmt.setString(2, password)
// role_id = 1 (обычный пользователь)

                    val rowsAffected = insertStmt.executeUpdate()

                    if (rowsAffected > 0) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@RegisterActivity, "✅ Регистрация успешна!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                            finish()
                        }
                    }

                    insertStmt.close()
                }

                rs.close()
                checkStmt.close()

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RegisterActivity, "❌ Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                }
                e.printStackTrace()
            } finally {
                connection?.close()
            }
        }
    }
}