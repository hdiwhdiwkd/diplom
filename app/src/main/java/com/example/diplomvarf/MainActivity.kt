package com.example.diplomvarf

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // 🎨 Красивые отступы для современных экранов
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 🔘 Кнопка подключения
        val btnConnect = findViewById<Button>(R.id.btnConnect)
        btnConnect.setOnClickListener {
            connectToMySQL()
            Toast.makeText(this, "🔄 Пытаемся подключиться...", Toast.LENGTH_SHORT).show()
        }
    }

    // 🗄️ Функция подключения к MySQL
    private fun connectToMySQL() {
        CoroutineScope(Dispatchers.IO).launch {
            var connection: Connection? = null

            try {
                // 🔑 Драйвер MySQL
                Class.forName("com.mysql.jdbc.Driver")

                // 📍 ТВОИ ДАННЫЕ ОТ БАЗЫ
                val hostname = "cfif31.ru"
                val database = "ISPr25-21_ZvaginchevSA_Kursovoi25"  // Schema
                val user = "ISPr25-21_ZvaginchevSA"  // Логин MySQL
                val password = "ISPr25-21_ZvaginchevSA"  // Пароль

                // 🚪 URL подключения (с параметрами для надёжности)
                val url = "jdbc:mysql://$hostname:3306/$database?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"

                // 🚪 Подключаемся
                connection = DriverManager.getConnection(url, user, password)

                // 🎉 Ура! Подключились!
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "✅ Подключились к $database!", Toast.LENGTH_SHORT).show()
                }

                // 🧪 Бонус: пробуем прочитать данные из таблицы users
                val result = readUsers(connection)
                withContext(Dispatchers.Main) {
                    if (result.isNotEmpty()) {
                        Toast.makeText(this@MainActivity, "📋 Найдено пользователей: ${result.size}", Toast.LENGTH_LONG).show()
                    }
                }

            } catch (e: Exception) {
                // 😢 Ошибка
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "❌ Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                }
                e.printStackTrace()
            } finally {
                // 🚪 Закрываем соединение
                try {
                    connection?.close()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    // 📋 Бонус: функция читает логины из таблицы users
    private fun readUsers(connection: Connection?): List<String> {
        val users = mutableListOf<String>()
        try {
            val stmt = connection?.createStatement()
            // Запрос: берём столбец login из таблицы users
            val rs: ResultSet? = stmt?.executeQuery("SELECT login FROM users LIMIT 10")

            while (rs?.next() == true) {
                val login = rs.getString("login")  // столбец login
                users.add(login)
                println("👤 Найден пользователь: $login")
            }

            rs?.close()
            stmt?.close()
        } catch (e: Exception) {
            println("⚠️ Ошибка при чтении users: ${e.message}")
        }
        return users
    }
}