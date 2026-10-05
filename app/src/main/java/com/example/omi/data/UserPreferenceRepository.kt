package com.example.omi.data

import android.content.Context
import com.example.omi.domain.TrackPreference
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File

// Reads/writes user preference to a json file
class UserPreferenceRepository(context: Context){

    private val file = File(context.filesDir, "user_preferences.json")
    // Address of where the file lives

    private val preferences = mutableMapOf<String, TrackPreference>()

    var usePreferences: Boolean = false //default preferences to be off. need to be toggled on.
        private set // any class outside can read usePreferences but only be changed here.

    init { //runs automatically when class is created
        load()
    }

    fun getPreference(label: String): TrackPreference? = preferences[label]
    //reads preference maps, returns null if there isn't one

    fun savePreference(label: String, volume: Float, isMuted: Boolean) {
        preferences[label] = TrackPreference(label, volume, isMuted)
        writeToDisk()
    }

    fun setUsePreferences(enabled: Boolean) {
        usePreferences = enabled
        writeToDisk()
    }
    //call this function with either true or false as attribute to set usePreferences on/off


    private fun load(){
        if (!file.exists()) return //first launch leaving map empty and usePreference = false
        //file created when savePreference or setUsePreferences is called
        try {
            val root = JSONObject(file.readText()) //read whole file as text and turns into JSON object

            usePreferences = root.optBoolean("usePreferences", false)
            //reads from use preference. Opt means optional so falls back to false if there isn't one

            val tracks = root.optJSONArray("tracks") ?: JSONArray()
            //retrieves tracks list out of file. if no list of tracks it creates a empty JSONArray

            //loads entries from file into a map
            for (i in 0 until tracks.length()) {
                val obj = tracks.getJSONObject(i)
                val label = obj.getString("label")
                preferences[label] = TrackPreference(
                    label = label,
                    volume = obj.getDouble("volume").toFloat(), //JSON nums are doubles, converts to float
                    isMuted = obj.optBoolean("isMuted",false)
                )
            }
        } catch (e: JSONException) {
            preferences.clear() //if file is corrupted just start fresh instead of crashing
        }
    }


    public fun getAllPreferences(): List<TrackPreference>{
        return preferences.values.toList()
    }


    private fun writeToDisk() {
        val tracks = JSONArray()
        for (pref in preferences.values) {
            tracks.put(JSONObject().apply {
                put("label", pref.label)
                put("volume", pref.volume.toDouble())
                put("isMuted", pref.isMuted)
            })
        }
        val root = JSONObject().apply {
            put("usePreferences", usePreferences)
            put("tracks", tracks)
        }
        file.writeText(root.toString(2))
    } //JSON file has two parts: usePreference = true/false and list of track preferences
}

