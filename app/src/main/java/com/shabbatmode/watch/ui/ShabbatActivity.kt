package com.shabbatmode.watch.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.shabbatmode.watch.data.ShabbatPreferences
import com.shabbatmode.watch.halacha.ShabbatCalculator
import com.shabbatmode.watch.halacha.ShabbatTimes
import com.shabbatmode.watch.system.SystemSettingsHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ShabbatActivity : ComponentActivity() {

    companion object {
        const val ACTION_CLOSE_SHABBAT_UI = "com.shabbatmode.watch.CLOSE_SHABBAT_UI"
    }

    private var isAmbientState by mutableStateOf(false)
    private var currentTimeText by mutableStateOf(formatCurrentTime())

    private val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
            isAmbientState = true
            currentTimeText = formatCurrentTime()
        }

        override fun onExitAmbient() {
            isAmbientState = false
            currentTimeText = formatCurrentTime()
        }

        override fun onUpdateAmbient() {
            currentTimeText = formatCurrentTime()
        }
    }

    private lateinit var ambientObserver: AmbientLifecycleObserver

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == ACTION_CLOSE_SHABBAT_UI) {
                finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ambientObserver = AmbientLifecycleObserver(this, ambientCallback)
        lifecycle.addObserver(ambientObserver)

        val filter = IntentFilter(ACTION_CLOSE_SHABBAT_UI)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(closeReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(closeReceiver, filter)
        }

        setContent {
            MaterialTheme {
                ShabbatScreen(
                    isAmbient = isAmbientState,
                    externalTimeText = currentTimeText,
                    onTimeTick = { currentTimeText = formatCurrentTime() },
                    onExitShabbat = { finish() }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(closeReceiver)
        } catch (_: IllegalArgumentException) {
        }
    }

    private fun formatCurrentTime(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
}

@Composable
private fun ShabbatScreen(
    isAmbient: Boolean,
    externalTimeText: String,
    onTimeTick: () -> Unit,
    onExitShabbat: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { ShabbatPreferences(context.applicationContext) }

    var shabbatTimes by remember { mutableStateOf<ShabbatTimes?>(null) }
    var isLocked by remember { mutableStateOf(true) }
    var isPressingUnlock by remember { mutableStateOf(false) }
    var unlockProgress by remember { mutableFloatStateOf(0f) }

    // טעינת הזמנים מהמיקום השמור בלבד (אפס גישה לחיישנים!)
    LaunchedEffect(Unit) {
        val config = prefs.getConfig()
        prefs.setShabbatActive(true)
        SystemSettingsHelper.disableWakeGesture(context.applicationContext, prefs)

        shabbatTimes = ShabbatCalculator.calculateUpcomingShabbat(
            latitude = config.latitude,
            longitude = config.longitude,
            elevation = config.elevation,
            candleLightingMinutes = config.candleLightingMinutes,
            inIsrael = config.inIsrael
        )
    }

    // עדכון השעה רק אחת לדקה דרך ACTION_TIME_TICK לחיסכון מקסימלי בסוללה
    DisposableEffect(Unit) {
        val tickReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_TIME_TICK) {
                    onTimeTick()
                }
            }
        }
        context.registerReceiver(tickReceiver, IntentFilter(Intent.ACTION_TIME_TICK))
        onDispose {
            try {
                context.unregisterReceiver(tickReceiver)
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    // חסימת כפתור חזרה בזמן נעילה
    BackHandler(enabled = isLocked) {
        // מונע יציאה בשוגג
    }

    // טיימר לחיצה ארוכה של 3 שניות (בסגנון Water Lock)
    LaunchedEffect(isPressingUnlock) {
        if (isPressingUnlock && isLocked && !isAmbient) {
            val totalMillis = 3000L
            val stepMillis = 50L
            var elapsed = 0L
            while (isPressingUnlock && elapsed < totalMillis) {
                delay(stepMillis)
                elapsed += stepMillis
                unlockProgress = (elapsed.toFloat() / totalMillis).coerceIn(0f, 1f)
            }
            if (isPressingUnlock && elapsed >= totalMillis) {
                isLocked = false
                isPressingUnlock = false
                unlockProgress = 0f
            }
        } else {
            unlockProgress = 0f
        }
    }

    val primaryTextColor = if (isAmbient) Color(0xFF9E9E9E) else Color.White
    val secondaryTextColor = if (isAmbient) Color(0xFF707070) else Color(0xFFCCCCCC)
    val accentColor = if (isAmbient) Color(0xFF888888) else Color(0xFFE6C27A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isLocked, isAmbient) {
                if (isLocked && !isAmbient) {
                    detectTapGestures(
                        onPress = {
                            isPressingUnlock = true
                            tryAwaitRelease()
                            isPressingUnlock = false
                        }
                    )
                }
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        // טבעת התקדמות סביב המסך בזמן לחיצה ארוכה לשחרור
        if (isPressingUnlock && unlockProgress > 0f && !isAmbient) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = Color(0xFFE6C27A),
                    startAngle = -90f,
                    sweepAngle = 360f * unlockProgress,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // השעה הנוכחית
            Text(
                text = externalTimeText,
                color = primaryTextColor,
                fontSize = 42.sp,
                fontWeight = if (isAmbient) FontWeight.Light else FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // פרשת השבוע
            Text(
                text = shabbatTimes?.parasha ?: "טוען...",
                color = accentColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            // כניסת שבת, שקיעה וצאת השבת
            shabbatTimes?.let { times ->
                ZmanRow(
                    label = "כניסת שבת",
                    value = ShabbatCalculator.formatTime(times.candleLightingMillis),
                    labelColor = secondaryTextColor,
                    valueColor = primaryTextColor
                )
                ZmanRow(
                    label = "שקיעה",
                    value = ShabbatCalculator.formatTime(times.sunsetMillis),
                    labelColor = secondaryTextColor,
                    valueColor = primaryTextColor
                )
                ZmanRow(
                    label = "צאת השבת",
                    value = ShabbatCalculator.formatTime(times.havdalahMillis),
                    labelColor = secondaryTextColor,
                    valueColor = primaryTextColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // חיווי נעילה או כפתור יציאה לאחר שחרור
            if (!isAmbient) {
                if (isLocked) {
                    Text(
                        text = if (isPressingUnlock) "ממשיך לשחרר..." else "🔒 לחיצה ארוכה 3 שנ׳ לשחרור",
                        color = Color(0xFF777777),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isLocked = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222)),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("נעל", fontSize = 11.sp, color = Color.White)
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    prefs.setShabbatActive(false)
                                    SystemSettingsHelper.restoreWakeGesture(
                                        context.applicationContext,
                                        prefs
                                    )
                                    onExitShabbat()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B2E2E)),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("צא משבת", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZmanRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = label,
            color = labelColor,
            fontSize = 12.sp
        )
    }
}
