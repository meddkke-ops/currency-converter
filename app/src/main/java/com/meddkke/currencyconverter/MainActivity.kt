package com.meddkke.currencyconverter

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {

    companion object {
        init {
            System.loadLibrary("native-lib")
        }
    }

    private external fun parseRates(html: String): String
    private external fun convert(amount: Double, rate: Double, toSyp: Boolean): Double

    private var sellPrice = 0.0
    private var buyPrice = 0.0

    private lateinit var pricesText: TextView
    private lateinit var amountField: EditText
    private lateinit var resultText: TextView

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "محول العملات"
            textSize = 28f
            setTextColor(Color.rgb(255, 193, 7))
            gravity = Gravity.CENTER
        }

        pricesText = TextView(this).apply {
            text = "جاري جلب الأسعار..."
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }

        amountField = EditText(this).apply {
            hint = "أدخل المبلغ"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            textSize = 20f
        }

        val btnSyp = Button(this).apply {
            text = "دولار → ليرة"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(46, 125, 50))
        }

        val btnUsd = Button(this).apply {
            text = "ليرة → دولار"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(198, 40, 40))
        }

        resultText = TextView(this).apply {
            text = ""
            textSize = 24f
            setTextColor(Color.rgb(255, 224, 130))
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }

        btnSyp.setOnClickListener { doConvert(toSyp = true) }
        btnUsd.setOnClickListener { doConvert(toSyp = false) }

        root.addView(title)
        root.addView(pricesText)
        root.addView(amountField)
        root.addView(btnSyp)
        root.addView(btnUsd)
        root.addView(resultText)

        setContentView(root)

        fetchRates()
    }

    private fun fetchRates() {
        executor.execute {
            var html: String? = null
            try {
                val url = URL("https://sp-today.com/")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 15000
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android)")
                }
                conn.connect()
                if (conn.responseCode in 200..299) {
                    html = conn.inputStream.bufferedReader().use { it.readText() }
                }
                conn.disconnect()
            } catch (_: Exception) {
            }

            if (html.isNullOrEmpty()) {
                mainHandler.post {
                    pricesText.text = "تحقق من اتصالك بالإنترنت"
                }
                return@execute
            }

            val parsed = parseRates(html)
            val parts = parsed.split(",")
            val sell = parts.getOrNull(0)?.toDoubleOrNull() ?: 0.0
            val buy = parts.getOrNull(1)?.toDoubleOrNull() ?: sell

            mainHandler.post {
                sellPrice = sell
                buyPrice = buy
                pricesText.text =
                    "سعر البيع: ${"%.2f".format(buy)} ل.س\nسعر الشراء: ${"%.2f".format(sell)} ل.س"
            }
        }
    }

    private fun doConvert(toSyp: Boolean) {
        val value = amountField.text.toString().toDoubleOrNull()
        if (value == null) {
            resultText.text = "أدخل رقماً صحيحاً"
            return
        }

        val rate = if (toSyp) sellPrice else buyPrice
        if (rate <= 0.0) {
            resultText.text = "الأسعار غير جاهزة بعد"
            return
        }

        val res = convert(value, rate, toSyp)
        val formatted = formatNumber(res)
        resultText.text = if (toSyp) "$formatted ليرة" else "$formatted دولار"
    }

    private fun formatNumber(value: Double): String {
        val fmt = NumberFormat.getNumberInstance(Locale.US)
        fmt.maximumFractionDigits = if (value == value.toLong().toDouble()) 0 else 2
        return fmt.format(value)
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
