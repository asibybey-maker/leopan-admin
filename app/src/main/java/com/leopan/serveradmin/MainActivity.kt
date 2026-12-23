package com.leopan.serveradmin

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

private val Background = Color(0xFF090817)
private val CardColor = Color(0xCC21183D)
private val Neon = Color(0xFF50E8D5)
private val Purple = Color(0xFFB45CFF)
private val White = Color(0xFFF4F0FF)

private const val LOCAL_URL =
    "http://127.0.0.1:3000/panel?key=leopanbey123"

private const val EXTERNAL_URL =
    "https://tailscale-termux.tail63ea99.ts.net/panel?key=leopanbey123"

private const val EXTERNAL_HEALTH =
    "https://tailscale-termux.tail63ea99.ts.net/api/health"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            LeopanApp()
        }
    }
}

@Composable
fun LeopanApp() {
    val context = LocalContext.current

    var serverStatus by remember { mutableStateOf("Kontrol edilmedi") }
    var funnelStatus by remember { mutableStateOf("Kontrol edilmedi") }
    var activeUrl by remember { mutableStateOf(EXTERNAL_URL) }
    var showPanel by remember { mutableStateOf(false) }

    val background = Brush.verticalGradient(
        listOf(
            Color(0xFF190D35),
            Background,
            Color(0xFF071B31)
        )
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Background,
            surface = CardColor,
            primary = Neon,
            secondary = Purple
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .padding(18.dp)
        ) {
            Text(
                "LEOPAN",
                color = Neon,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                "SUNUCU YÖNETİM MERKEZİ",
                color = White.copy(alpha = 0.65f),
                fontSize = 12.sp
            )

            Spacer(Modifier.height(22.dp))

            CardBox {
                Text(
                    "SUNUCU DURUMU",
                    color = White,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    serverStatus,
                    color = Neon,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Funnel: $funnelStatus",
                    color = Purple
                )
            }

            Spacer(Modifier.height(14.dp))

            CardBox {
                Text(
                    "SUNUCU KONTROLLERİ",
                    color = White,
                    fontWeight = FontWeight.Bold
                )

                ActionButton("Sunucuyu Başlat", Neon) {
                    TermuxController.startServer(context)
                    serverStatus = "Başlatma komutu gönderildi"
                }

                ActionButton("Sunucuyu Durdur", Color(0xFFFF647C)) {
                    TermuxController.stopServer(context)
                    serverStatus = "Durdurma komutu gönderildi"
                }

                ActionButton("Sunucuyu Yeniden Başlat", Purple) {
                    TermuxController.restartServer(context)
                    serverStatus = "Yeniden başlatma komutu gönderildi"
                }

                ActionButton("Tailscale Funnel Başlat", Neon) {
                    TermuxController.startFunnel(context)
                    funnelStatus = "Başlatma komutu gönderildi"
                }

                ActionButton("Termux İzinlerini Hazırla", Purple) {
                    TermuxController.prepare(context)
                }
            }

            Spacer(Modifier.height(14.dp))

            CardBox {
                Text(
                    "YÖNETİM PANELİ",
                    color = White,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            activeUrl = LOCAL_URL
                            showPanel = true
                        }
                    ) {
                        Text("Yerel")
                    }

                    Button(
                        onClick = {
                            activeUrl = EXTERNAL_URL
                            showPanel = true
                        }
                    ) {
                        Text("Dış bağlantı")
                    }
                }

                Button(
                    onClick = { showPanel = !showPanel },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showPanel) "Paneli Gizle" else "Paneli Aç")
                }
            }

            if (showPanel) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            loadUrl(activeUrl)
                        }
                    },
                    update = {
                        if (it.url != activeUrl) it.loadUrl(activeUrl)
                    }
                )
            }
        }
    }
}

@Composable
fun CardBox(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        ),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun ActionButton(
    title: String,
    color: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color.copy(alpha = 0.85f),
            contentColor = Color(0xFF090817)
        )
    ) {
        Text(title, fontWeight = FontWeight.Bold)
    }
}
