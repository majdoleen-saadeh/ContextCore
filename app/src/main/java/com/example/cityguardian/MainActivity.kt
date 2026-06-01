package com.example.cityguardian

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Build
import android.os.Bundle
import android.telephony.SmsManager
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lightSensor: Sensor? = null

    private var acceleration = 0f
    private var currentAcceleration = 0f
    private var lastAcceleration = 0f


    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val LOCATION_PERMISSION_REQUEST_CODE = 100
    private val SMS_PERMISSION_REQUEST_CODE = 101


    private var emergencyNumber = ""
    private var shakeSensitivityThreshold = 12.0f
    private var lightSensitivityThreshold = 2.0f


    data class Landmark(val name: String, val lat: Double, val lon: Double)


    private val landmarksList = listOf(
        Landmark("Amman Citadel", 31.9544, 35.9356),
        Landmark("Roman Theater", 31.9516, 35.9394),
        Landmark("Zarqa River Park", 32.0727, 36.0879),
        Landmark("Tafila Technical University", 30.8355, 35.6186),
        Landmark("Petra Treasury", 30.3227, 35.4431)
    )

    private val GEOFENCE_RADIUS_METERS = 150f


    private lateinit var mapView: MapView


    private lateinit var smartSilentManager: SmartSilentManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        val sharedPref = getSharedPreferences("CityGuardianPrefs", Context.MODE_PRIVATE)
        val isDarkMode = sharedPref.getBoolean("DARK_MODE", false)
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }


        Configuration.getInstance().load(applicationContext, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))

        Configuration.getInstance().userAgentValue = packageName

        setContentView(R.layout.activity_main)


        smartSilentManager = SmartSilentManager(this)


        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

        currentAcceleration = SensorManager.GRAVITY_EARTH
        lastAcceleration = SensorManager.GRAVITY_EARTH
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)


        val drawerLayout: DrawerLayout = findViewById(R.id.drawerLayout)
        val navView: NavigationView = findViewById(R.id.navigationView)
        val topAppBar: MaterialToolbar = findViewById(R.id.topAppBar)

        val containerSafety: FrameLayout = findViewById(R.id.containerSafety)
        val containerSilent: FrameLayout = findViewById(R.id.containerSilent)
        val containerExplorer: FrameLayout = findViewById(R.id.containerExplorer)
        val containerMap: FrameLayout = findViewById(R.id.containerMap)
        val cardsScrollView: View = findViewById(R.id.cardsScrollView)


        topAppBar.setNavigationOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_profile, R.id.nav_contacts, R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                }
                R.id.nav_saved_places -> {
                    startActivity(Intent(this, SavedPlacesActivity::class.java))
                }
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }


        mapView = findViewById(R.id.mapView)
        mapView.setMultiTouchControls(true)
        mapView.controller.setZoom(15.0)


        for (landmark in landmarksList) {
            val point = GeoPoint(landmark.lat, landmark.lon)
            val marker = Marker(mapView)
            marker.position = point
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            marker.title = landmark.name


            marker.icon?.mutate()?.setTint(Color.parseColor("#FFD700"))

            mapView.overlays.add(marker)
        }


        val mReceive: MapEventsReceiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                return false
            }

            override fun longPressHelper(p: GeoPoint): Boolean {
                val newMarker = Marker(mapView)
                newMarker.position = p
                newMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                newMarker.title = "Saved Place"
                mapView.overlays.add(newMarker)
                mapView.invalidate()

                PlacesMemoryStorage.addPlace(p)
                Toast.makeText(this@MainActivity, "تم حفظ الموقع مؤقتاً!", Toast.LENGTH_SHORT).show()
                return true
            }
        }
        val overlayEvents = MapEventsOverlay(mReceive)
        mapView.overlays.add(overlayEvents)


        val btnSendAlert: Button? = findViewById(R.id.btnSendAlert)
        btnSendAlert?.setOnClickListener { sendEmergencyAlert() }


        val bottomNav: BottomNavigationView = findViewById(R.id.bottomNavigationView)



        val btnViewMap: Button? = findViewById(R.id.btnViewMap)
        btnViewMap?.setOnClickListener {

            bottomNav.selectedItemId = R.id.nav_map
        }

        bottomNav.setOnItemSelectedListener { item ->

            containerMap.visibility = View.GONE
            cardsScrollView.visibility = View.VISIBLE

            when (item.itemId) {
                R.id.nav_home -> {
                    containerSafety.visibility = View.VISIBLE
                    containerSilent.visibility = View.VISIBLE
                    containerExplorer.visibility = View.VISIBLE
                    getLocationAndUpdateExplorerCard()
                    true
                }
                R.id.nav_safety -> {
                    containerSafety.visibility = View.VISIBLE
                    containerSilent.visibility = View.GONE
                    containerExplorer.visibility = View.GONE
                    true
                }
                R.id.nav_silent -> {
                    containerSafety.visibility = View.GONE
                    containerSilent.visibility = View.VISIBLE
                    containerExplorer.visibility = View.GONE
                    true
                }
                R.id.nav_explorer -> {
                    containerSafety.visibility = View.GONE
                    containerSilent.visibility = View.GONE
                    containerExplorer.visibility = View.VISIBLE
                    getLocationAndUpdateExplorerCard()
                    true
                }
                R.id.nav_map -> {
                    cardsScrollView.visibility = View.GONE
                    containerMap.visibility = View.VISIBLE
                    updateMapLocation()
                    true
                }
                else -> false
            }
        }
        bottomNav.selectedItemId = R.id.nav_home
    }


    override fun onStart() {
        super.onStart()
        val sharedPref = getSharedPreferences("CityGuardianPrefs", Context.MODE_PRIVATE)


        emergencyNumber = sharedPref.getString("EMERGENCY_NUMBER", "0780733406") ?: "0780733406"
        shakeSensitivityThreshold = sharedPref.getString("SHAKE_SENSITIVITY", "12.0")?.toFloatOrNull() ?: 12.0f
        lightSensitivityThreshold = sharedPref.getString("LIGHT_SENSITIVITY", "2.0")?.toFloatOrNull() ?: 2.0f


        val navView: NavigationView = findViewById(R.id.navigationView)
        val headerView = navView.getHeaderView(0)

        val tvName = headerView.findViewById<TextView>(R.id.tvHeaderName)
        val tvTitle = headerView.findViewById<TextView>(R.id.tvHeaderTitle)

        tvName.text = sharedPref.getString("USER_NAME", "H_Majdoleen")
        tvTitle.text = sharedPref.getString("USER_TITLE", "Software Engineer")
    }

    private fun updateMapLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    val myGeoPoint = GeoPoint(location.latitude, location.longitude)
                    mapView.controller.animateTo(myGeoPoint)

                    val myMarker = Marker(mapView)
                    myMarker.position = myGeoPoint
                    myMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    myMarker.title = "موقعي الحالي"
                    mapView.overlays.add(myMarker)
                }
            }
        }
    }

    private fun sendEmergencyAlert() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.SEND_SMS), SMS_PERMISSION_REQUEST_CODE)
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                val message = if (location != null) "EMERGENCY! My location: https://maps.google.com/?q=${location.latitude},${location.longitude}" else "EMERGENCY! Location unavailable."
                sendSmsActual(message)
            }
        } else sendSmsActual("EMERGENCY! Location access denied.")
    }

    private fun sendSmsActual(message: String) {
        try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) getSystemService(SmsManager::class.java) else SmsManager.getDefault()
            smsManager.sendTextMessage(emergencyNumber, null, message, null, null)
            Toast.makeText(this, "🚨 تم إرسال رسالة الاستغاثة بنجاح!", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "فشل الإرسال. تأكد من الرصيد والصلاحيات.", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }


    private fun getLocationAndUpdateExplorerCard() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        fusedLocationClient.lastLocation.addOnSuccessListener { currentLocation ->
            val tvExplorerStatus: TextView? = findViewById(R.id.tvExplorerStatus)
            val btnViewDetails: Button? = findViewById(R.id.btnViewDetails)

            if (currentLocation != null) {
                var nearestLandmark: Landmark? = null
                var minDistance = Float.MAX_VALUE


                for (landmark in landmarksList) {
                    val targetLocation = Location("Target").apply {
                        latitude = landmark.lat
                        longitude = landmark.lon
                    }
                    val distance = currentLocation.distanceTo(targetLocation)

                    if (distance < minDistance) {
                        minDistance = distance
                        nearestLandmark = landmark
                    }
                }


                if (nearestLandmark != null) {
                    if (minDistance <= GEOFENCE_RADIUS_METERS) {
                        tvExplorerStatus?.text = "LANDMARK: ${nearestLandmark.name}\nDIST: ${minDistance.toInt()}m\n✨ NEW TREASURE FOUND!"
                        tvExplorerStatus?.setTextColor(Color.parseColor("#FFFFFF"))
                        btnViewDetails?.visibility = View.VISIBLE


                        btnViewDetails?.setOnClickListener {
                            val intent = Intent(this@MainActivity, LandmarkDetailsActivity::class.java)
                            intent.putExtra("LANDMARK_NAME", nearestLandmark.name)
                            startActivity(intent)
                        }
                    } else {
                        tvExplorerStatus?.text = "Nearest: ${nearestLandmark.name}\nDistance: ${minDistance.toInt()} meters away..."
                        btnViewDetails?.visibility = View.GONE
                    }
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) getLocationAndUpdateExplorerCard()
        else if (requestCode == SMS_PERMISSION_REQUEST_CODE && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) sendEmergencyAlert()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        lightSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]; val y = event.values[1]; val z = event.values[2]
            lastAcceleration = currentAcceleration
            currentAcceleration = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
            val delta: Float = currentAcceleration - lastAcceleration
            acceleration = acceleration * 0.9f + delta

            if (acceleration > shakeSensitivityThreshold) {
                findViewById<TextView>(R.id.tvSafetyStatus)?.text = "EMERGENCY: SHAKE DETECTED!"
            }
        }

        if (event.sensor.type == Sensor.TYPE_LIGHT) {
            val lightValue = event.values[0]
            val tvSilentStatus: TextView? = findViewById(R.id.tvSilentStatus)

            if (lightValue < lightSensitivityThreshold) {
                tvSilentStatus?.text = "STATUS: SILENT (Pocket: Light=$lightValue)"
                smartSilentManager.activateSilentMode()
            } else {
                tvSilentStatus?.text = "STATUS: NORMAL (Light=$lightValue)"
                smartSilentManager.deactivateSilentMode()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}