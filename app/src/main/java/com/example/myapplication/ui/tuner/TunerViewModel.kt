package com.example.myapplication.ui.tuner

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.myapplication.data.TuningRepository
import com.example.myapplication.model.Tuning

class TunerViewModel(
    private val repository: TuningRepository
) : ViewModel() {

    val tunings = MutableLiveData<List<Tuning>>()
    val currentTuning = MutableLiveData<Tuning>()

    init {
        reload()
    }

    fun reload() {
        val list = repository.loadTunings()
        tunings.value = list

        val cur = currentTuning.value
        if (cur == null) {
            currentTuning.value = list.firstOrNull()
        } else {
            // если текущий строй был удалён — переключимся на первый
            if (list.none { it == cur }) {
                currentTuning.value = list.firstOrNull()
            }
        }
    }

    fun selectTuning(tuning: Tuning) {
        currentTuning.value = tuning
    }

    fun addTuning(tuning: Tuning) {
        val updated = tunings.value.orEmpty().toMutableList()
        updated.add(tuning)
        tunings.value = updated
        repository.saveTunings(updated)

        if (currentTuning.value == null) currentTuning.value = tuning
    }

    fun removeTuningAt(index: Int) {
        val updated = tunings.value.orEmpty().toMutableList()
        if (index !in updated.indices) return

        val removed = updated.removeAt(index)
        tunings.value = updated
        repository.saveTunings(updated)

        if (currentTuning.value == removed) {
            currentTuning.value = updated.firstOrNull()
        }
    }
}
