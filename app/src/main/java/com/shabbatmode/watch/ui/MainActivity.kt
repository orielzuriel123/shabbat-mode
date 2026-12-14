package com.shabbatmode.watch.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.shabbatmode.watch.alarm.ShabbatAlarmScheduler
import com.shabbatmode.watch.data.ShabbatConfig
import com.shabbatmode.watch.data.ShabbatPreferences
import com.shabbatmode.watch.halacha.ShabbatCalculator
import com.shabbatmode.watch.system.SystemSettingsHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                SetupScreen(
                    onLaunchShabbatMode = {
                        startActivity(Intent(this, ShabbatActivity::class.java))
                    }
                )
            }
        }
    }
}

@Composable
private fun SetupScreen(onLaunchShabbatMode: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { ShabbatPreferences(context.applicationContext) }
    val config by prefs.configFlow.collectAsState(initial = ShabbatConfig())
    val listState = rememberScalingLazyListState()

    var statusMessage by remember { mutableStateOf<String?>(null) }

    val shabbatTimes = remember(
        config.latitude,
        config.longitude,
        config.elevation,
        config.candleLightingMinutes,
        config.inIsrael
    ) {
        ShabbatCalculator.calculateUpcomingShabbat(
            latitude = config.latitude,
            longitude = config.longitude,
            elevation = config.elevation,
            candleLightingMinutes = config.candleLightingMinutes,
            inIsrael = config.inIsrael
        )
    }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    fun fetchAndSaveLocation() {
        statusMessage = "מאתר מיקום..."
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    scope.launch {
                        prefs.saveLocation(
                            lat = location.latitude,
                            lon = location.longitude,
                            elevation = location.altitude,
                            name = String.format("%.3f, %.3f", location.latitude, location.longitude)
                        )
                        if (config.autoScheduleEnabled) {
                            ShabbatAlarmScheduler.scheduleNextShabbat(
                                context.applicationContext,
                                prefs.getConfig()
                            )
                        }
                        statusMessage = "המיקום עודכן ונשמר"
                    }
                } else {
                    statusMessage = "לא התקבל מיקום, נסה שוב"
                }
            }
            .addOnFailureListener {
                statusMessage = "שגיאה בקבלת מיקום"
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchAndSaveLocation()
        } else {
            statusMessage = "נדרשת הרשאת מיקום"
        }
    }

    val hasSecureSettings = remember { SystemSettingsHelper.hasWriteSecureSettings(context) }

    ScreenScaffold(scrollState = listState) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "מצב שבת",
                    color = Color(0xFFE6C27A),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            // כרטיס זמני השבת הקרובה
            item {
                Card(
                    onClick = {},
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF151515)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = shabbatTimes.parasha,
                            color = Color(0xFFE6C27A),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "כניסה: ${ShabbatCalculator.formatTime(shabbatTimes.candleLightingMillis)} | שקיעה: ${ShabbatCalculator.formatTime(shabbatTimes.sunsetMillis)}",
                            color = Color.White,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "צאת השבת: ${ShabbatCalculator.formatTime(shabbatTimes.havdalahMillis)}",
                            color = Color(0xFFCCCCCC),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // כפתור כניסה מיידית למצב שבת
            item {
                Button(
                    onClick = onLaunchShabbatMode,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D4F3E)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("הפעל מצב שבת כעת", fontSize = 13.sp, color = Color.White)
                }
            }

            // מתג תזמון אוטומטי
            item {
                SwitchButton(
                    checked = config.autoScheduleEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            !SystemSettingsHelper.canScheduleExactAlarms(context)
                        ) {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            )
                            statusMessage = "אשר תזמון מדויק בהגדרות"
                        } else {
                            scope.launch {
                                prefs.setAutoScheduleEnabled(enabled)
                                val updated = prefs.getConfig()
                                if (enabled) {
                                    ShabbatAlarmScheduler.scheduleNextShabbat(
                                        context.applicationContext,
                                        updated
                                    )
                                    statusMessage = "השבת הבאה תוזמנה"
                                } else {
                                    ShabbatAlarmScheduler.cancelAlarms(context.applicationContext)
                                    statusMessage = "התזמון האוטומטי בוטל"
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("תזמון אוטומטי", fontSize = 13.sp)
                }
            }

            // עדכון מיקום לפני שבת
            item {
                Button(
                    onClick = {
                        val fineGranted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val coarseGranted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED

                        if (fineGranted || coarseGranted) {
                            fetchAndSaveLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("עדכן מיקום GPS", fontSize = 13.sp, color = Color.White)
                        Text(
                            text = config.locationName,
                            fontSize = 10.sp,
                            color = Color(0xFFAAAAAA)
                        )
                    }
                }
            }

            // הנחיה חשובה למצב תיאטרון (Theater Mode)
            item {
                Card(
                    onClick = {},
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1810)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "המלצה לפני כניסת שבת:",
                            color = Color(0xFFE6C27A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "החלק מטה והפעל "מצב תיאטרון" (Theater Mode) כדי להבטיח כיבוי מסך ומניעת התראות מערכת.",
                            color = Color(0xFFDDDDDD),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // סטטוס הרשאת WRITE_SECURE_SETTINGS (ADB)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasSecureSettings) "מוכן ✓" else "חסר ADB",
                        color = if (hasSecureSettings) Color(0xFF81C784) else Color(0xFFE57373),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "שליטת מחוות התעוררות:",
                        color = Color(0xFFAAAAAA),
                        fontSize = 11.sp
                    )
                }
            }

            statusMessage?.let { msg ->
                item {
                    Text(
                        text = msg,
                        color = Color(0xFFE6C27A),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
