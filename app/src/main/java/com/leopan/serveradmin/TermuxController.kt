package com.leopan.serveradmin

import android.content.Context
import android.content.Intent

object TermuxController {

    private const val TERMUX_PACKAGE = "com.termux"
    private const val BASH =
        "/data/data/com.termux/files/usr/bin/bash"

    private fun execute(context: Context, command: String) {
        val intent = Intent("com.termux.RUN_COMMAND").apply {
            setClassName(
                TERMUX_PACKAGE,
                "com.termux.app.RunCommandService"
            )
            putExtra("com.termux.RUN_COMMAND_PATH", BASH)
            putExtra(
                "com.termux.RUN_COMMAND_ARGUMENTS",
                arrayOf("-lc", command)
            )
            putExtra(
                "com.termux.RUN_COMMAND_WORKDIR",
                "/data/data/com.termux/files/home"
            )
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
        }

        context.startService(intent)
    }

    fun prepare(context: Context) {
        execute(
            context,
            """
            mkdir -p ~/.termux
            grep -q allow-external-apps ~/.termux/termux.properties ||
            echo 'allow-external-apps=true' >> ~/.termux/termux.properties
            termux-reload-settings
            """.trimIndent()
        )
    }

    fun startServer(context: Context) {
        execute(
            context,
            """
            cd ~/leopan-server &&
            tmux kill-session -t sunucu 2>/dev/null;
            tmux new -d -s sunucu \
            "cd ~/leopan-server && while true; do node server.js >> server.log 2>&1; sleep 2; done";
            termux-wake-lock
            """.trimIndent()
        )
    }

    fun stopServer(context: Context) {
        execute(context, "tmux kill-session -t sunucu 2>/dev/null; termux-wake-unlock")
    }

    fun startFunnel(context: Context) {
        execute(context, "tailscale funnel --bg 3000")
    }

    fun restartServer(context: Context) {
        stopServer(context)
        startServer(context)
    }
}
EOcat > app/src/main/java/com/leopan/serveradmin/MainActivity.kt <<'EOF'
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
