package com.example.cityguardian

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)


        val etName = findViewById<TextInputEditText>(R.id.etName)
        val etTitle = findViewById<TextInputEditText>(R.id.etTitle)
        val etEmergencyNumber = findViewById<TextInputEditText>(R.id.etEmergencyNumber)
        val etShakeSensitivity = findViewById<TextInputEditText>(R.id.etShakeSensitivity)
        val etLightSensitivity = findViewById<TextInputEditText>(R.id.etLightSensitivity)
        val btnSaveSettings = findViewById<Button>(R.id.btnSaveSettings)
        val switchDarkMode = findViewById<SwitchMaterial>(R.id.switchDarkMode)

        val sharedPref = getSharedPreferences("CityGuardianPrefs", Context.MODE_PRIVATE)


        etName.setText(sharedPref.getString("USER_NAME", "H_Majdoleen"))
        etTitle.setText(sharedPref.getString("USER_TITLE", "Software Engineer"))
        etEmergencyNumber.setText(sharedPref.getString("EMERGENCY_NUMBER", "0780733406"))
        etShakeSensitivity.setText(sharedPref.getString("SHAKE_SENSITIVITY", "12.0"))
        etLightSensitivity.setText(sharedPref.getString("LIGHT_SENSITIVITY", "2.0"))


        val isDarkMode = sharedPref.getBoolean("DARK_MODE", false)
        switchDarkMode.isChecked = isDarkMode


        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->

            sharedPref.edit().putBoolean("DARK_MODE", isChecked).apply()

            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        btnSaveSettings.setOnClickListener {
            val editor = sharedPref.edit()
            editor.putString("USER_NAME", etName.text.toString())
            editor.putString("USER_TITLE", etTitle.text.toString())
            editor.putString("EMERGENCY_NUMBER", etEmergencyNumber.text.toString())
            editor.putString("SHAKE_SENSITIVITY", etShakeSensitivity.text.toString())
            editor.putString("LIGHT_SENSITIVITY", etLightSensitivity.text.toString())
            editor.apply()

            Toast.makeText(this, "saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}