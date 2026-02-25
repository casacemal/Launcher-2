package com.example.carlauncher

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var locationManager: LocationManager
    private var speed by mutableStateOf(0.0f)
    private var location by mutableStateOf<Location?>(null)

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(newLocation: Location) {
            speed = newLocation.speed
            location = newLocation
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // İzin verilmemişse, burada izin isteme mantığını ekleyebiliriz.
        }

        val apps = getInstalledApps()

        setContent {
            val context = LocalContext.current
            Column {
                Row {
                    MediaInfoDisplay()
                    Speedometer(speed = speed)
                    Button(onClick = { 
                        val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0"))
                        context.startActivity(mapIntent)
                     }) {
                        Text("Harita")
                    }
                    WeatherDisplay(location = location)
                    Button(onClick = { 
                        val mediaIntent = Intent(context, MediaPlayerActivity::class.java)
                        context.startActivity(mediaIntent)
                    }) {
                        Text("Medya Oynatıcı")
                    }
                }
                AppDrawer(apps = apps)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000, // 1 saniye
                1f, // 1 metre
                locationListener
            )
        }
    }

    private fun getInstalledApps(): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN, null)
        intent.addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
    }
}

@Composable
fun WeatherDisplay(location: Location?) {
    var weather by remember { mutableStateOf<WeatherResponse?>(null) }
    val weatherRepo = remember { WeatherRepository() }

    LaunchedEffect(location) {
        location?.let {
            while (true) {
                weather = weatherRepo.getWeatherData(it.latitude, it.longitude)
                delay(600000) // 10 dakika
            }
        }
    }

    weather?.let {
        Text(text = "${it.current_weather.temperature}°C", modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun Speedometer(speed: Float) {
    val speedKmh = speed * 3.6
    Text(text = "${String.format("%.1f", speedKmh)} km/h", modifier = Modifier.padding(16.dp))
}

@Composable
fun MediaInfoDisplay() {
    val mediaMetadata by MediaState.mediaMetadata.collectAsState()
    val context = LocalContext.current

    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        mediaMetadata.albumArt?.let { bitmap ->
            Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Album Art", modifier = Modifier.size(64.dp))
        }
        Column(modifier = Modifier.padding(start = 8.dp)) {
            mediaMetadata.track?.let {
                Text(text = it)
            }
            mediaMetadata.artist?.let {
                Text(text = it)
            }
            Row {
                IconButton(onClick = { 
                    val intent = Intent("com.example.carlauncher.MEDIA_COMMAND")
                    intent.putExtra("command", "previous")
                    context.sendBroadcast(intent)
                 }) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
                }
                IconButton(onClick = { 
                    val intent = Intent("com.example.carlauncher.MEDIA_COMMAND")
                    intent.putExtra("command", "play_pause")
                    context.sendBroadcast(intent)
                 }) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play/Pause")
                }
                IconButton(onClick = { 
                    val intent = Intent("com.example.carlauncher.MEDIA_COMMAND")
                    intent.putExtra("command", "next")
                    context.sendBroadcast(intent)
                 }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next")
                }
            }
        }
    }
}

@Composable
fun AppDrawer(apps: List<ResolveInfo>) {
    LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 128.dp)) {
        items(apps) {
            val context = LocalContext.current
            val pm = context.packageManager
            val appName = it.loadLabel(pm).toString()
            val appIcon = it.loadIcon(pm)
            Column(modifier = Modifier.padding(8.dp).clickable { 
                val launchIntent = pm.getLaunchIntentForPackage(it.activityInfo.packageName)
                context.startActivity(launchIntent)
            }) {
                Image(bitmap = (appIcon as android.graphics.drawable.BitmapDrawable).bitmap.asImageBitmap(), contentDescription = appName, modifier = Modifier.size(48.dp))
                Text(text = appName)
            }
        }
    }
}
