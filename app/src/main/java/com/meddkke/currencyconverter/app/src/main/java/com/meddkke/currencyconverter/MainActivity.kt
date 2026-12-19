package com.meddkke.currencyconverter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.text.NumberFormat
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                CurrencyConverterScreen()
            }
        }
    }
}

@Composable
fun CurrencyConverterScreen() {
    val scope = rememberCoroutineScope()
    var sellPrice by remember { mutableStateOf<Double?>(null) }
    var buyPrice by remember { mutableStateOf<Double?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var amount by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        scope.launch {
            loading = true
            try {
                val (s, b) = withContext(Dispatchers.IO) { fetchRates() }
                sellPrice = s
                buyPrice = b
            } catch (e: Exception) {
                error = "تحقق من اتصالك بالإنترنت"
            }
            loading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D)),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color(0xFFFFC107))
        } else if (error != null) {
            Text(text = error!!, color = Color.White, fontSize = 20.sp, textAlign = TextAlign.Center)
        } else {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "محول العملات",
                    color = Color(0xFFFFC107),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "سعر البيع: ${"%.2f".format(buyPrice)} ل.س\nسعر الشراء: ${"%.2f".format(sellPrice)} ل.س",
                    color = Color.White,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("أدخل المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFFC107),
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = Color(0xFFFFC107),
                        unfocusedLabelColor = Color.Gray
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val value = amount.toDoubleOrNull()
                            if (value == null) {
                                result = "أدخل رقماً صحيحاً"
                            } else {
                                val res = value * ((sellPrice ?: 0.0) * 100)
                                result = "${formatNumber(res)} ليرة"
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Text("ليرة ← دولار", color = Color.White)
                    }

                    Button(
                        onClick = {
                            val value = amount.toDoubleOrNull()
                            if (value == null) {
                                result = "أدخل رقماً صحيحاً"
                            } else {
                                val res = value / ((buyPrice ?: 1.0) * 100)
                                result = "${formatNumber(res)} دولار"
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                    ) {
                        Text("دولار ← ليرة", color = Color.White)
                    }
                }

                Text(
                    text = result,
                    color = Color(0xFFFFE082),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun fetchRates(): Pair<Double, Double> {
    val client = OkHttpClient()
    val request = Request.Builder()
        .url("https://sp-today.com/")
        .header("User-Agent", "Mozilla/5.0 (Android)")
        .build()
    val html = client.newCall(request).execute().use { it.body?.string() ?: "" }
    val doc = Jsoup.parse(html)
    val spans = doc.select("span.transition-colors")
    val sell = spans.getOrNull(0)?.text()?.trim()?.toDoubleOrNull() ?: 0.0
    val buy = spans.getOrNull(1)?.text()?.trim()?.toDoubleOrNull() ?: sell
    return Pair(sell, buy)
}

private fun formatNumber(value: Double): String {
    val fmt = NumberFormat.getNumberInstance(Locale.US)
    fmt.maximumFractionDigits = if (value == value.toLong().toDouble()) 0 else 2
    return fmt.format(value)
}
