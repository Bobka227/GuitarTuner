package com.example.myapplication.data

import android.content.Context
import com.example.myapplication.model.Tuning
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class TuningRepository(private val context: Context) {

    private val gson = Gson()
    private val type = object : TypeToken<List<Tuning>>() {}.type

    private val fileName = "tunings_user.json"

    fun loadTunings(): List<Tuning> {
        val file = File(context.filesDir, fileName)

        val json = if (file.exists()) {
            file.readText()
        } else {
            // берём дефолт из assets и копируем в filesDir (чтобы дальше можно было сохранять)
            val assetJson = context.assets.open("tunings.json")
                .bufferedReader()
                .use { it.readText() }

            file.writeText(assetJson)
            assetJson
        }

        return try {
            gson.fromJson<List<Tuning>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveTunings(tunings: List<Tuning>) {
        val file = File(context.filesDir, fileName)
        val json = gson.toJson(tunings, type)
        file.writeText(json)
    }
}
