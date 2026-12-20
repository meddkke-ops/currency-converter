package com.meddkke.currencyconverter

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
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
            text = "Currency Converter"
            textSize = 28f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#9E9E9E"))
            gravity = Gravity.CENTER
        }

        pricesText = TextView(this).apply {
            text = "جاري جلب الأسعار..."
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 32)
        }

        amountField = EditText(this).apply {
            hint = "أدخل المبلغ"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            textSize = 22f
            background = null
            setPadding(0, 24, 0, 24)
        }

        // زر أخضر (يسار): ليرة → دولار
        val btnLiraToUsd = Button(this).apply {
            text = "ليرة → دولار"
            setTextColor(Color.parseColor("#2E7D32"))
            textSize = 16f
            setTypeface(Typeface.DEFAULT_BOLD)
            background = roundedWhiteButton()
        }

        // زر أحمر (يمين): دولار → ليرة
        val btnUsdToLira = Button(this).apply {
            text = "دولار → ليرة"
            setTextColor(Color.parseColor("#C62828"))
            textSize = 16f
            setTypeface(Typeface.DEFAULT_BOLD)
            background = roundedWhiteButton()
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val lp1 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = 12
        }
        val lp2 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = 12
        }

        btnRow.addView(btnLiraToUsd, lp1)
        btnRow.addView(btnUsdToLira, lp2)

        resultText = TextView(this).apply {
            text = ""
            textSize = 26f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#FFE082"))
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 0)
        }

        // اليسار: ليرة → دولار (قسمة)
        btnLiraToUsd.setOnClickListener {
            doConvert(toSyp = false)
        }

        // اليمين: دولار → ليرة (ضرب)
        btnUsdToLira.setOnClickListener {
            doConvert(toSyp = true)
        }

        root.addView(title)
        root.addView(pricesText)
        root.addView(amountField)
        root.addView(btnRow)
        root.addView(resultText)

        setContentView(root)

        fetchRates()
    }

    private fun roundedWhiteButton(): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 60f
            setColor(Color.WHITE)
        }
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
            var sell = parts.getOrNull(0)?.toDoubleOrNull() ?: 0.0
            var buy = parts.getOrNull(1)?.toDoubleOrNull() ?: 0.0

            // حل مشكلة صفر: إذا واحد صفر نستخدم الثاني
            if (sell <= 0.0 && buy > 0.0) sell = buy
            if (buy <= 0.0 && sell > 0.0) buy = sell

            mainHandler.post {
                sellPrice = sell
                buyPrice = buy
                pricesText.text =
                    "سعر بيع الدولار: ${"%.2f".format(buy)} ل.س\nسعر شراء الدولار: ${"%.2f".format(sell)} ل.س"
            }
        }
    }

    private fun doConvert(toSyp: Boolean) {
        val value = amountField.text.toString().toDoubleOrNull()
        if (value == null) {
            resultText.text = "أدخل رقماً صحيحاً"
            return
        }

        var rate = if (toSyp) sellPrice else buyPrice
        if (rate <= 0.0) rate = if (sellPrice > 0.0) sellPrice else buyPrice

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
