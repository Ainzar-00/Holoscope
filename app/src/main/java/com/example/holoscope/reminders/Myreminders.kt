package com.example.holoscope.reminders

import NotificationHelper
import TaskAdapter
import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.LiveData
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.holoscope.Aihelper.geminiService
import com.example.holoscope.AnimationAndEvents.OnSwipeTouchListener
import com.example.holoscope.R
import com.example.holoscope.calendar.CalenderActivity
import com.example.holoscope.database.DatabaseBuilder
import com.example.holoscope.database.TaskDao
import com.example.holoscope.modals.ImportanceEnum
import com.example.holoscope.modals.Task
import com.example.holoscope.modals.TypesEnum
import com.example.holoscope.modals.enumconverter
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import pub.devrel.easypermissions.EasyPermissions
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume

class Myreminders : AppCompatActivity() {

    val geminiassistante = geminiService()
    private var selectedDay: Long = 0

    lateinit var pickedDate: LocalDate

    var pickedDeadline: Long = 0

    lateinit var calendarView: RecyclerView
    private lateinit var overlay: FrameLayout
    private lateinit var inputTitle: com.google.android.material.textfield.TextInputEditText
    private lateinit var inputCategory: AutoCompleteTextView
    private lateinit var inputImportance: AutoCompleteTextView
    private lateinit var inputDateTime: com.google.android.material.textfield.TextInputEditText
    private lateinit var inputContent: com.google.android.material.textfield.TextInputEditText
    private lateinit var btnSave: View
    private lateinit var btnCancel: View
    private lateinit var taskDao: TaskDao
    private lateinit var allTasksLive: LiveData<List<Task>>

    private var reminderList: MutableList<Task> = mutableListOf()
    lateinit var adapter: TaskAdapter

    val NOTIFICATION_PERMISSION=1001

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    @RequiresApi(Build.VERSION_CODES.O)
    @SuppressLint("MissingInflatedId", "ClickableViewAccessibility", "WrongViewCast")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_myreminders)






        val recyclerView = findViewById<RecyclerView>(R.id.rvReminders)
        calendarView = recyclerView

        val btnFilter = findViewById<ImageView>(R.id.btnFilter)
        val tvCurrentFilter = findViewById<TextView>(R.id.tvCurrentFilter)

        btnFilter.setOnClickListener { view ->
            showFilterMenu(view, tvCurrentFilter)
        }

        val mainlayout = findViewById<ConstraintLayout>(R.id.myreminder)

        mainlayout.setOnTouchListener(
            object : OnSwipeTouchListener(this@Myreminders) {
                override fun onSwipeRight(): Boolean {
                    val i = Intent(this@Myreminders, CalenderActivity::class.java)
                    startActivity(i)
                    return true
                }
            })

        val db = DatabaseBuilder.getDatabase(applicationContext)
        taskDao = db.taskDao

        allTasksLive = taskDao.getAllTasks()

        overlay = findViewById<FrameLayout>(R.id.overlayContainer)

        val cardRoot = findViewById<View>(R.id.newNoteCard)
        inputTitle = cardRoot.findViewById(R.id.inputTitle)
        inputCategory = cardRoot.findViewById(R.id.inputCategory)
        inputImportance = cardRoot.findViewById(R.id.inputImportance)
        inputDateTime = cardRoot.findViewById(R.id.inputDateTime)
        inputContent = cardRoot.findViewById(R.id.inputContent)
        btnCancel = cardRoot.findViewById(R.id.btnCancel)
        btnSave = cardRoot.findViewById(R.id.btnSave)

        val importanceList = ImportanceEnum.values().map {
            enumconverter.importanceconverter(it.name)
        }

        val importanceadapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, importanceList)
        inputImportance.setAdapter(importanceadapter)

        inputCategory.setOnClickListener {
            inputCategory.showDropDown()
        }

        val categories = listOf(
            "Work",
            "Personal",
            "Shopping",
            "Health",
            "Study",
            "Finance"
        )

        val adapterautotext = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            categories
        )

        inputCategory.setAdapter(adapterautotext)
        inputCategory.threshold = 1

        btnCancel.setOnClickListener {
            overlay.visibility = View.GONE
        }

        btnSave.setOnClickListener {
            if (pickedDeadline < System.currentTimeMillis()) {
                Toast.makeText(this, "choose a correct date", Toast.LENGTH_LONG).show()
            } else {
                val title = inputTitle.text?.toString()?.trim().orEmpty()
                val content = inputContent.text?.toString()?.trim().orEmpty()
                val category = inputCategory.text?.toString()?.trim()
                val importance = inputImportance.text?.toString()?.trim().orEmpty()
                val deadline = pickedDeadline

                var task = Task(
                    title = title,
                    type = TypesEnum.CALENDER.name,
                    content = content,
                    importance = importance,
                    category = category,
                    date = System.currentTimeMillis(),
                    deadline = deadline
                )

                lifecycleScope.launch {
                    try {
                        if (hasEmptyFields(task)) {
                            task = getAICompletedTask(task)
                        }

                        taskDao.addtask(task)
                        runOnUiThread {
                            Toast.makeText(this@Myreminders, "Saved", Toast.LENGTH_SHORT).show()
                            overlay.visibility = View.GONE
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        runOnUiThread {
                            Toast.makeText(
                                this@Myreminders,
                                "Save failed: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        }

        inputDateTime.setOnClickListener {
            showDatePicker()
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.setHasFixedSize(true)

        adapter = TaskAdapter(
            onEdit = { task -> updateTask(task) },
            onDelete = { task ->
                showDeleteDialog {
                    lifecycleScope.launch {
                        taskDao.deleteTask(task.id)
                        calendarView.adapter?.notifyDataSetChanged()
                    }
                    Toast.makeText(this, "Task deleted", Toast.LENGTH_SHORT).show()
                }
            }
        )

        recyclerView.adapter = adapter

        allTasksLive.observe(this) { list ->
            reminderList = list?.toMutableList() ?: mutableListOf()
            adapter.submitList(list)
        }
    }


    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun getAICompletedTask(task: Task): Task = suspendCancellableCoroutine { continuation ->
        Log.d("CalendarActivity", "=== Requesting AI completion ===")
        Log.d("CalendarActivity", "Original task: $task")

        geminiassistante.extractTasksFromText(
            task,
            onResult = { aiTask ->
                Log.d("CalendarActivity", "=== AI Response Received ===")
                Log.d("CalendarActivity", "AI completed task: $aiTask")
                continuation.resume(aiTask)
            },
            onError = { error ->
                Log.e("CalendarActivity", "=== AI Error ===")
                Log.e("CalendarActivity", "Error: $error")
                continuation.resume(task)
            }
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun showDatePicker() {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH)
        val day = now.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                pickedDate = LocalDate.of(
                    selectedYear,
                    selectedMonth + 1,
                    selectedDay
                )
                showTimePicker()
            },
            year, month, day
        )

        datePicker.show()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun showTimePicker() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(12)
            .setMinute(0)
            .setTitleText("Select time")
            .build()

        picker.show(supportFragmentManager, "timePicker")

        picker.addOnPositiveButtonClickListener {
            val hour = picker.hour
            val minute = picker.minute

            val dateTime = pickedDate.atTime(hour, minute)

            val millis = dateTime
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            pickedDeadline = millis

            inputDateTime.setText(
                "%02d/%02d/%04d %02d:%02d".format(
                    pickedDate.dayOfMonth,
                    pickedDate.monthValue,
                    pickedDate.year,
                    hour,
                    minute
                )
            )
        }
    }

    private fun showDeleteDialog(onConfirm: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("Delete task")
            .setMessage("Are you sure you want to delete this task?")
            .setPositiveButton("Delete") { _, _ -> onConfirm() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun updateTask(task: Task) {
        overlay.visibility = View.VISIBLE
        inputTitle.setText(task.title)
        inputCategory.setText(task.category ?: "")
        inputImportance.setText(task.importance ?: "")
        inputContent.setText(task.content)
        inputDateTime.setText(SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(task.deadline))
        pickedDeadline = task.deadline

        btnSave.setOnClickListener {
            val title = inputTitle.text?.toString()?.trim().orEmpty()
            val content = inputContent.text?.toString()?.trim().orEmpty()
            val category = inputCategory.text?.toString()?.trim()
            val importance = inputImportance.text?.toString()?.trim().orEmpty()
            val deadline = pickedDeadline

            val updatedTask = task.copy(
                id = task.id,
                title = title,
                content = content,
                category = category,
                importance = importance,
                deadline = deadline
            )

            lifecycleScope.launch {
                taskDao.addtask(updatedTask)
                runOnUiThread {
                    Toast.makeText(this@Myreminders, "Task updated", Toast.LENGTH_SHORT).show()
                    overlay.visibility = View.GONE
                }
            }
        }
    }

    fun hasEmptyFields(task: Task): Boolean {
        return task.title.isNullOrBlank() ||
                task.content.isBlank() ||
                task.importance.isNullOrBlank() ||
                task.category.isNullOrBlank()
    }

    private fun showFilterMenu(view1: View, statusText: TextView) {
        val dialog = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.layout_filter_sheet, null)
        dialog.setContentView(view)

        view.findViewById<LinearLayout>(R.id.sortDateNew).setOnClickListener {
            val sortedList = reminderList.sortedByDescending { it.date }
            adapter.submitList(sortedList)
            statusText.text = "Sorted by: Date (Newest)"
            dialog.dismiss()
        }

        view.findViewById<LinearLayout>(R.id.sortDateOld).setOnClickListener {
            val sortedList = reminderList.sortedBy { it.date }
            adapter.submitList(sortedList)
            statusText.text = "Sorted by: Date (Oldest)"
            dialog.dismiss()
        }

        view.findViewById<LinearLayout>(R.id.sortImpHigh).setOnClickListener {
            val sortedList = reminderList.sortedByDescending { it.importance }
            adapter.submitList(sortedList)
            statusText.text = "Sorted by: Importance"
            dialog.dismiss()
        }

        dialog.show()
    }
}