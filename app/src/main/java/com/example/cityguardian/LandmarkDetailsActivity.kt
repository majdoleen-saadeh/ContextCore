package com.example.cityguardian

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class LandmarkDetailsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_landmark_details)


        val incomingName = intent.getStringExtra("LANDMARK_NAME") ?: "Unknown Treasure"


        val tvLandmarkTitle: TextView = findViewById(R.id.tvLandmarkTitle)
        val tvLandmarkDescription: TextView = findViewById(R.id.tvLandmarkDescription)

        tvLandmarkTitle.text = incomingName


        tvLandmarkDescription.text = "لقد قمت باكتشاف $incomingName! تم تسجيل هذا الإنجاز في سجل مستكشف المدينة. استمتع بوقتك ولا تنسَ التقاط الصور."

        // برمجة زر الرجوع
        val btnBack: Button = findViewById(R.id.btnBack)
        btnBack.setOnClickListener {
            finish()
        }
    }
}