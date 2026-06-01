package com.example.cityguardian

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar

class SavedPlacesActivity : AppCompatActivity() {

    private lateinit var adapter: SavedPlacesAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_saved_places)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarSavedPlaces)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerViewPlaces)
        val btnClearAll = findViewById<Button>(R.id.btnClearAll)


        toolbar.setNavigationOnClickListener {
            finish()
        }


        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = SavedPlacesAdapter(PlacesMemoryStorage.savedPlaces)
        recyclerView.adapter = adapter


        btnClearAll.setOnClickListener {
            PlacesMemoryStorage.clearPlaces()
            adapter.updateData(PlacesMemoryStorage.savedPlaces)
            Toast.makeText(this, "delete done", Toast.LENGTH_SHORT).show()
        }
    }
}