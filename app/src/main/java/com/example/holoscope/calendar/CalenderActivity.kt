package com.example.holoscope.calendar

import NotificationHelper
import TaskAdapter
import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.health.connect.datatypes.units.Length
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Adapter
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.collection.emptyLongSet
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.LiveData
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.holoscope.R
import com.example.holoscope.database.DatabaseBuilder
import com.example.holoscope.database.HeloScopeDb
import com.example.holoscope.database.TaskDao
import com.example.holoscope.modals.Task
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.view.CalendarView
import com.kizitonwose.calendar.view.MonthDayBinder
import com.kizitonwose.calendar.view.ViewContainer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import androidx.lifecycle.lifecycleScope
import com.example.holoscope.Aihelper.geminiService
import com.example.holoscope.AnimationAndEvents.OnSwipeTouchListener
import com.example.holoscope.modals.ImportanceEnum
import com.example.holoscope.modals.TypesEnum
import com.example.holoscope.modals.enumconverter
import com.example.holoscope.reminders.Myreminders
import com.example.holoscope.usedconstants
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import kotlin.reflect.full.memberProperties
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class CalenderActivity : AppCompatActivity() {

    val geminiassistante = geminiService()
    private var selectedDay: Long = 0

    lateinit var pickedDate: LocalDate

    var pickedDeadline: Long = 0

    private var editingTask: Task? = null

    lateinit var calendarView: CalendarView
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

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    @SuppressLint("SuspiciousIndentation", "ClickableViewAccessibility")
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calender)

        val rootlayout = findViewById<ConstraintLayout>(R.id.rootLayout)

        rootlayout.setOnTouchListener(object: OnSwipeTouchListener(this@CalenderActivity) {
            override fun onSwipeLeft(): Boolean {
                val i = Intent(this@CalenderActivity, Myreminders::class.java)
                startActivity(i)
                return true;
            }
        })

        val db = DatabaseBuilder.getDatabase(applicationContext)
        taskDao = db.taskDao

        allTasksLive = taskDao.getAllTasks()

        overlay = findViewById<FrameLayout>(R.id.overlayContainer)
        val fab = findViewById<View>(R.id.btnAddTask)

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

        fab.setOnClickListener {
            // Reset to add mode
            editingTask = null
            clearInputFields()
            overlay.visibility = View.VISIBLE
        }

        btnCancel.setOnClickListener {
            editingTask = null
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

                lifecycleScope.launch {
                    try {
                        if (editingTask != null) {
                            // Update existing task
                            val updatedTask = editingTask!!.copy(
                                title = title,
                                content = content,
                                category = category,
                                importance = importance,
                                deadline = deadline
                            )
                            taskDao.addtask(updatedTask)
                            runOnUiThread {
                                Toast.makeText(this@CalenderActivity, "Task updated", Toast.LENGTH_SHORT).show()
                                calendarView.notifyCalendarChanged()
                                overlay.visibility = View.GONE
                                editingTask = null
                            }
                        } else {
                            var task = Task(
                                title = title,
                                type = TypesEnum.CALENDER.name,
                                content = content,
                                importance = importance,
                                category = category,
                                date = System.currentTimeMillis(),
                                deadline = deadline
                            )

                            if (hasEmptyFields(task)) {
                                task = getAICompletedTask(task)
                            }

                            taskDao.addtask(task)
                            runOnUiThread {
                                Toast.makeText(this@CalenderActivity, "Saved", Toast.LENGTH_SHORT).show()
                                calendarView.notifyCalendarChanged()
                                overlay.visibility = View.GONE
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        runOnUiThread {
                            Toast.makeText(
                                this@CalenderActivity,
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

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.setHasFixedSize(true)

        val adapter = TaskAdapter(
            onEdit = { task -> updateTask(task) },
            onDelete = { task ->
                showDeleteDialog {
                    lifecycleScope.launch {
                        taskDao.deleteTask(task.id)
                        calendarView.notifyCalendarChanged()
                    }
                    Toast.makeText(this, "Task deleted", Toast.LENGTH_SHORT).show()
                }
            }
        )

        recyclerView.adapter = adapter

        allTasksLive.observe(this) { list ->
            adapter.submitList(list)
            calendarView.notifyCalendarChanged()
        }

        calendarView = findViewById(R.id.calendarView)
        val currentMonth = YearMonth.now()
        val startMonth = currentMonth.minusMonths(12)
        val endMonth = currentMonth.plusMonths(12)
        calendarView.setup(startMonth, endMonth, DayOfWeek.MONDAY)
        calendarView.scrollToMonth(currentMonth)

        calendarView.dayBinder = object : MonthDayBinder<DayViewContainer> {
            override fun create(view: View) = DayViewContainer(view)

            @SuppressLint("SuspiciousIndentation")
            override fun bind(container: DayViewContainer, data: CalendarDay) {
                container.textView.text = data.date.dayOfMonth.toString()

                val millis: Long = data.date
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()

                val tasksofday = taskDao.getTasksByDay(millis, millis + 86400000)

                tasksofday.observe(this@CalenderActivity) { list ->

                    val hasImportants = list.filter { task ->
                        task.importance == usedconstants.importantstring || task.importance == usedconstants.veryimportantstring
                    }.size

                    val hasinsisting = list.filter { task ->
                        task.importance == usedconstants.insistingstring
                    }.size

                    val others = list.filter { task ->
                        task.importance == usedconstants.canbedelayedstring || task.importance == usedconstants.notimportantstring
                    }.size

                    val redindicator: LinearLayout = container.view.findViewById(R.id.circle1)
                    val yellowindicator: LinearLayout = container.view.findViewById(R.id.circle2)
                    val grayindicator: LinearLayout = container.view.findViewById(R.id.circle3)

                    val redindicatortxt: TextView = container.view.findViewById(R.id.circle1txt)
                    val yellowindicatortxt: TextView = container.view.findViewById(R.id.circle2txt)
                    val grayindicatortxt: TextView = container.view.findViewById(R.id.circle3txt)

                    if (hasImportants > 0) {
                        redindicator.visibility = View.VISIBLE
                        redindicatortxt.text = hasImportants.toString()
                    } else {
                        redindicator.visibility = View.GONE
                    }
                    if (hasinsisting > 0) {
                        yellowindicator.visibility = View.VISIBLE
                        yellowindicatortxt.text = hasinsisting.toString()
                    } else {
                        yellowindicator.visibility = View.GONE
                    }

                    if (others > 0) {
                        grayindicator.visibility = View.VISIBLE
                        grayindicatortxt.text = others.toString()
                    } else {
                        grayindicator.visibility = View.GONE
                    }
                }

                container.textView.alpha = if (data.position == DayPosition.MonthDate) {
                    1f
                } else {
                    0.3f
                }

                container.view.setOnClickListener {
                    onDateSelected(data.date, taskDao, adapter)
                }
            }
        }
    }

    private fun clearInputFields() {
        inputTitle.setText("")
        inputCategory.setText("")
        inputImportance.setText("")
        inputDateTime.setText("Select Date...")
        inputContent.setText("")
        pickedDeadline = 0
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
        // Set edit mode
        editingTask = task

        overlay.visibility = View.VISIBLE
        inputTitle.setText(task.title)
        inputCategory.setText(task.category ?: "")
        inputImportance.setText(task.importance ?: "")
        inputContent.setText(task.content)
        inputDateTime.setText(SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(task.deadline))
        pickedDeadline = task.deadline

    }

    fun hasEmptyFields(task: Task): Boolean {
        return task.title.isNullOrBlank() ||
                task.content.isBlank() ||
                task.importance.isNullOrBlank() ||
                task.category.isNullOrBlank()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun onDateSelected(date: LocalDate, taskDao: TaskDao, adapter: TaskAdapter) {
        val localDate: LocalDate = date

        val millis: Long = localDate
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        selectedDay = millis

        allTasksLive = taskDao.getTasksByDay(millis, millis + 86400000)

        allTasksLive.observe(this) { list ->
            adapter.submitList(list)
        }

        Toast.makeText(this, "Selected: $date ", Toast.LENGTH_SHORT).show()
    }
}