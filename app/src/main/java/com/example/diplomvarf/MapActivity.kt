package com.example.diplomvarf

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.sql.DriverManager

class MapActivity : AppCompatActivity() {

    private lateinit var btnBack: Button
    private lateinit var btnBuildRoute: Button
    private lateinit var btnSaveRoute: Button
    private lateinit var btnExit: Button
    private lateinit var tvInfo: TextView
    private lateinit var routesContainer: LinearLayout
    private var isAdmin = false
    private var routeSaved = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        // 🔙 Обработка кнопки "Назад"
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })

        isAdmin = intent.getBooleanExtra("IS_ADMIN", false)

        btnBack = findViewById(R.id.btnBack)
        btnBuildRoute = findViewById(R.id.btnBuildRoute)
        btnSaveRoute = findViewById(R.id.btnSaveRoute)
        tvInfo = findViewById(R.id.tvInfo)
        routesContainer = findViewById(R.id.routesContainer)

        btnExit = Button(this).apply {
            text = "🚪 Выйти"
            visibility = View.GONE
            setOnClickListener { logout() }
        }

        val mainLayout = findViewById<LinearLayout>(R.id.mainLayout)
        mainLayout.addView(btnExit)

        if (isAdmin) {
            btnBuildRoute.visibility = View.VISIBLE
            btnSaveRoute.visibility = View.VISIBLE
            tvInfo.text = "👑 Админ-панель: Создайте маршрут"
        } else {
            tvInfo.text = "📋 Выберите маршрут из списка ниже"
        }

        btnBuildRoute.setOnClickListener { buildRouteInMaps() }
        btnSaveRoute.setOnClickListener {
            if (!routeSaved) showSaveDialog()
        }
        btnBack.setOnClickListener {
            startActivity(Intent(this, MainActivity2::class.java))
            finish()
        }

        loadRoutesFromDatabase()
    }

    // 🛤️ Построить маршрут в Google Maps
    private fun buildRouteInMaps() {
        val uri = Uri.parse("http://maps.google.com/maps?saddr=55.751244,37.618423&daddr=55.755,37.617")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.setPackage("com.google.android.apps.maps")

        try {
            startActivity(intent)
            Toast.makeText(this, "🗺️ Постройте маршрут и вернитесь", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            val webIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(webIntent)
            Toast.makeText(this, "🌐 Открываю в браузере", Toast.LENGTH_SHORT).show()
        }
    }

    // 💾 Диалог сохранения маршрута
    private fun showSaveDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("💾 Сохранить маршрут")

        val inputName = EditText(this).apply { hint = "Название маршрута" }
        val inputStart = EditText(this).apply { hint = "Начало (широта,долгота)" }
        val inputEnd = EditText(this).apply { hint = "Конец (широта,долгота)" }

        inputStart.setText("55.751244,37.618423")
        inputEnd.setText("55.755,37.617")

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 20, 50, 20)
            addView(inputName)
            addView(inputStart)
            addView(inputEnd)
        }

        builder.setView(container)

        builder.setPositiveButton("Сохранить") { dialog, _ ->
            val routeName = inputName.text.toString().ifEmpty { "Маршрут ${System.currentTimeMillis()}" }
            val startCoords = inputStart.text.toString()
            val endCoords = inputEnd.text.toString()

            try {
                val (startLat, startLng) = startCoords.split(",").map { it.toDouble() }
                val (endLat, endLng) = endCoords.split(",").map { it.toDouble() }
                saveRouteToDatabase(routeName, startLat, startLng, endLat, endLng)
            } catch (e: Exception) {
                Toast.makeText(this@MapActivity, "❌ Неверный формат координат!", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }

        builder.setNegativeButton("Отмена", null)
        builder.show()
    }

    // 🗄️ Сохранение в БД
    private fun saveRouteToDatabase(routeName: String, startLat: Double, startLng: Double, endLat: Double, endLng: Double) {
        CoroutineScope(Dispatchers.IO).launch {
            var connection: java.sql.Connection? = null

            try {
                Class.forName("com.mysql.jdbc.Driver")

                val url = "jdbc:mysql://cfif31.ru:3306/ISPr25-21_ZvaginchevSA_Kursovoi25?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                val dbUser = "ISPr25-21_ZvaginchevSA"
                val dbPassword = "ISPr25-21_ZvaginchevSA"

                connection = DriverManager.getConnection(url, dbUser, dbPassword)

                val stmt = connection.prepareStatement(
                    "INSERT INTO routes (route_name, start_lat, start_lng, end_lat, end_lng, created_by) VALUES (?, ?, ?, ?, ?, ?)"
                )
                stmt.setString(1, routeName)
                stmt.setDouble(2, startLat)
                stmt.setDouble(3, startLng)
                stmt.setDouble(4, endLat)
                stmt.setDouble(5, endLng)
                stmt.setString(6, "admin")

                val rowsAffected = stmt.executeUpdate()

                withContext(Dispatchers.Main) {
                    if (rowsAffected > 0) {
                        Toast.makeText(this@MapActivity, "✅ Маршрут сохранён!", Toast.LENGTH_SHORT).show()
                        routeSaved = true
                        btnExit.visibility = View.VISIBLE
                        btnSaveRoute.text = "✅ Сохранено"
                        btnSaveRoute.isEnabled = false
                        loadRoutesFromDatabase()
                    }
                }

                stmt.close()

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MapActivity, "❌ Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                }
                e.printStackTrace()
            } finally {
                connection?.close()
            }
        }
    }

    // 📋 Загрузка маршрутов из БД
    private fun loadRoutesFromDatabase() {
        CoroutineScope(Dispatchers.IO).launch {
            var connection: java.sql.Connection? = null

            try {
                Class.forName("com.mysql.jdbc.Driver")

                val url = "jdbc:mysql://cfif31.ru:3306/ISPr25-21_ZvaginchevSA_Kursovoi25?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                val dbUser = "ISPr25-21_ZvaginchevSA"
                val dbPassword = "ISPr25-21_ZvaginchevSA"

                connection = DriverManager.getConnection(url, dbUser, dbPassword)

                val stmt = connection.prepareStatement("SELECT * FROM routes ORDER BY created_at DESC")
                val rs = stmt.executeQuery()

                val routes = mutableListOf<RouteData>()
                while (rs.next()) {
                    val id = rs.getInt("id")
                    val name = rs.getString("route_name")
                    val startLat = rs.getDouble("start_lat")
                    val startLng = rs.getDouble("start_lng")
                    val endLat = rs.getDouble("end_lat")
                    val endLng = rs.getDouble("end_lng")
                    val createdBy = rs.getString("created_by")
                    val createdAt = rs.getString("created_at")

                    routes.add(RouteData(id, name, startLat, startLng, endLat, endLng, createdBy, createdAt))
                }

                withContext(Dispatchers.Main) {
                    displayRoutes(routes)
                }

                rs.close()
                stmt.close()

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MapActivity, "❌ Ошибка загрузки: ${e.message}", Toast.LENGTH_LONG).show()
                }
                e.printStackTrace()
            } finally {
                connection?.close()
            }
        }
    }

    // 📱 Отображение маршрутов
    private fun displayRoutes(routes: List<RouteData>) {
        routesContainer.removeAllViews()

        if (routes.isEmpty()) {
            val tvNoRoutes = TextView(this).apply {
                text = "📭 Нет сохранённых маршрутов"
                textSize = 16f
                setPadding(0, 40, 0, 40)
                gravity = android.view.Gravity.CENTER
            }
            routesContainer.addView(tvNoRoutes)
            return
        }

        val tvTitle = TextView(this).apply {
            text = "📋 Доступные маршруты (${routes.size})"
            textSize = 18f
            setPadding(0, 20, 0, 10)
        }
        routesContainer.addView(tvTitle)

        val uniqueRoutes = routes.distinctBy { it.id }

        uniqueRoutes.forEach { route ->
            val routeCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(android.R.drawable.dialog_frame)
                setPadding(30, 20, 30, 20)
            }

            val tvRouteName = TextView(this).apply {
                text = "🛤️ ${route.name}"
                textSize = 16f
                setTextColor(getColor(android.R.color.black))
            }

            val tvRouteInfo = TextView(this).apply {
                text = "📍 От: ${String.format("%.4f", route.startLat)}, ${String.format("%.4f", route.startLng)}\n" +
                        "🎯 До: ${String.format("%.4f", route.endLat)}, ${String.format("%.4f", route.endLng)}\n" +
                        "👤 Создал: ${route.createdBy} | 📅 ${route.createdAt ?: "N/A"}"
                textSize = 12f
                setTextColor(getColor(android.R.color.darker_gray))
            }

            val btnOpenRoute = Button(this).apply {
                text = "🗺️ Открыть маршрут"
                setLayoutParams(LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 10 })
                setOnClickListener {
                    openRouteInMaps(route)
                }
            }

            routeCard.addView(tvRouteName)
            routeCard.addView(tvRouteInfo)
            routeCard.addView(btnOpenRoute)

            routesContainer.addView(routeCard)
        }
    }

    // 🗺️ Открыть маршрут в Google Maps
    private fun openRouteInMaps(route: RouteData) {
        val uri = Uri.parse(
            "http://maps.google.com/maps?saddr=${route.startLat},${route.startLng}&daddr=${route.endLat},${route.endLng}"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.setPackage("com.google.android.apps.maps")

        try {
            startActivity(intent)
            Toast.makeText(this, "🗺️ Открываю: ${route.name}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            val webIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(webIntent)
            Toast.makeText(this, "🌐 Открываю в браузере", Toast.LENGTH_SHORT).show()
        }
    }

    // 🚪 Выход
    private fun logout() {
        AlertDialog.Builder(this)
            .setTitle("🚪 Выход")
            .setMessage("Вы действительно хотите выйти?")
            .setPositiveButton("Да") { _, _ ->
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .setNegativeButton("Нет", null)
            .show()
    }

    // 📦 Класс для хранения данных маршрута
    data class RouteData(
        val id: Int,
        val name: String,
        val startLat: Double,
        val startLng: Double,
        val endLat: Double,
        val endLng: Double,
        val createdBy: String,
        val createdAt: String?
    )
}