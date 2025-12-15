package com.example.myapplication.ui.tuner

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.R
import com.example.myapplication.data.TuningRepository
import com.example.myapplication.model.Tuning
import com.google.android.material.floatingactionbutton.FloatingActionButton

class TuningListActivity : AppCompatActivity() {

    private lateinit var viewModel: TunerViewModel
    private lateinit var adapter: TuningListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tuning_list)

        val repo = TuningRepository(applicationContext)
        val factory = TunerViewModelFactory(repo)

        // ВАЖНО: используй .get(...) (так работает на любых версиях)
        viewModel = ViewModelProvider(this, factory).get(TunerViewModel::class.java)

        val recycler = findViewById<RecyclerView>(R.id.recyclerViewTunings)
        recycler.layoutManager = LinearLayoutManager(this)

        adapter = TuningListAdapter(
            emptyList(),
            onClick = { tuning ->
                val data = Intent()
                data.putExtra("selected_tuning", tuning)
                setResult(Activity.RESULT_OK, data)
                finish()
            },
            onLongClick = { index ->
                AlertDialog.Builder(this)
                    .setTitle("Удалить строй?")
                    .setMessage("Удалить выбранный строй из списка?")
                    .setPositiveButton("Удалить") { _, _ ->
                        viewModel.removeTuningAt(index)
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
        )

        recycler.adapter = adapter

        viewModel.tunings.observe(this) { list ->
            adapter.submitList(list ?: emptyList())
        }

        findViewById<FloatingActionButton>(R.id.fabAddTuning).setOnClickListener {
            showAddDialog()
        }
    }

    private fun showAddDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_add_tuning, null)

        val editInstrument = view.findViewById<EditText>(R.id.editInstrument)
        val editName = view.findViewById<EditText>(R.id.editName)
        val editStrings = view.findViewById<EditText>(R.id.editStrings)

        AlertDialog.Builder(this)
            .setTitle("Добавить строй")
            .setView(view)
            .setPositiveButton("Добавить") { _, _ ->
                val instrument = editInstrument.text.toString().trim()
                val name = editName.text.toString().trim()
                val stringsText = editStrings.text.toString().trim()

                val strings = stringsText.split(Regex("[,\\s]+")).filter { it.isNotBlank() }

                if (instrument.isNotBlank() && name.isNotBlank() && strings.isNotEmpty()) {
                    viewModel.addTuning(Tuning(instrument, name, strings))
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
