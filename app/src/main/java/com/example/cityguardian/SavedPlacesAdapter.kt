package com.example.cityguardian

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import org.osmdroid.util.GeoPoint

class SavedPlacesAdapter(private var placesList: List<GeoPoint>) : RecyclerView.Adapter<SavedPlacesAdapter.PlaceViewHolder>() {

    class PlaceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvCoordinates: TextView = itemView.findViewById(R.id.tvCoordinates)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlaceViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_saved_place, parent, false)
        return PlaceViewHolder(view)
    }

    override fun onBindViewHolder(holder: PlaceViewHolder, position: Int) {
        val place = placesList[position]

        val lat = String.format("%.4f", place.latitude)
        val lon = String.format("%.4f", place.longitude)
        holder.tvCoordinates.text = "Lat: $lat,  Lon: $lon"
    }

    override fun getItemCount(): Int {
        return placesList.size
    }


    fun updateData(newList: List<GeoPoint>) {
        placesList = newList
        notifyDataSetChanged()
    }
}