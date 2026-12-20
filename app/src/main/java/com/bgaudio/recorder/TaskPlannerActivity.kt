package com.bgaudio.recorder

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.net.Uri
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TaskPlannerActivity : AppCompatActivity() {
    private lateinit var root: LinearLayout
    private lateinit var list: LinearLayout
    private var tasks = mutableListOf<PlannerTask>()
    private var showedExactAlarmPrompt = false
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                this,
                "Enable notifications so task alarms can ring and appear on your device.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tasks = TaskStore.load(this)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#10162C"))
            setPadding(20, 20, 20, 20)
        }
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                20 + bars.left, 20 + bars.top, 20 + bars.right, 20 + bars.bottom
            )
            insets
        }
        supportActionBar?.title = "Task Planner & Alarms"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val title = TextView(this).apply {
            text = "📅 Task Planner"
            setTextColor(Color.WHITE)
            textSize = 28f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val add = TextView(this).apply {
            text = "+ Add Task"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1565C0"))
            gravity = Gravity.CENTER
            textSize = 18f
            setPadding(16, 18, 16, 18)
            setOnClickListener { showTaskEditor(null) }
        }
        val scroll = android.widget.ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(title)
        root.addView(add)
        val spacer = TextView(this).apply { setPadding(0, 8, 0, 8) }
        root.addView(spacer)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))
        render()
    }

    private fun showTaskEditor(existing: PlannerTask?) {
        val cal = Calendar.getInstance().apply {
            if (existing != null) timeInMillis = existing.dueAtMs
            add(Calendar.MINUTE, if (existing == null) 30 else 0)
        }

        val titleInput = EditText(this).apply {
            hint = "Task title"
            textSize = 18f
            setText(existing?.title ?: "")
        }
        val notesInput = EditText(this).apply {
            hint = "Notes"
            textSize = 18f
            setText(existing?.notes ?: "")
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
            addView(titleInput)
            addView(notesInput)
        }
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "New Task" else "Edit Task")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val title = titleInput.text.toString().trim()
                if (title.isEmpty()) {
                    Toast.makeText(this, "Enter a task title", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                DatePickerDialog(this, { _, y, m, d ->
                    cal.set(y, m, d)
                    TimePickerDialog(this, { _, h, minute ->
                        cal.set(Calendar.HOUR_OF_DAY, h)
                        cal.set(Calendar.MINUTE, minute)
                        cal.set(Calendar.SECOND, 0)
                        val task = PlannerTask(
                            existing?.id ?: System.currentTimeMillis(),
                            title,
                            notesInput.text.toString().trim(),
                            cal.timeInMillis,
                            existing?.done ?: false
                        )
                        if (existing == null) tasks += task else {
                            val index = tasks.indexOfFirst { it.id == existing.id }
                            if (index >= 0) tasks[index] = task
                        }
                        tasks.sortByDescending { it.dueAtMs }
                        TaskStore.save(this, tasks)
                        if (!task.done) scheduleAlarm(task) else cancelAlarm(task)
                        render()
                    }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (!::list.isInitialized) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (am.canScheduleExactAlarms()) {
            TaskStore.load(this)
                .filter { !it.done && it.dueAtMs > System.currentTimeMillis() }
                .forEach { scheduleAlarm(it) }
        }
    }

    private fun scheduleAlarm(task: PlannerTask) {
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = TaskAlarmReceiver.taskPendingIntent(this, task.id, task.title)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
            !am.canScheduleExactAlarms()
        ) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.dueAtMs, pi)
            if (!showedExactAlarmPrompt) {
                showedExactAlarmPrompt = true
                AlertDialog.Builder(this)
                    .setTitle("Improve reminder timing")
                    .setMessage("A reminder is set, but Android may delay it. Allow exact alarms for reminders to ring closer to the selected time.")
                    .setPositiveButton("Open alarm settings") { _, _ ->
                        startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:$packageName")
                            )
                        )
                    }
                    .setNegativeButton("Keep flexible reminders", null)
                    .show()
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.dueAtMs, pi)
        }
    }

    private fun cancelAlarm(task: PlannerTask) {
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(TaskAlarmReceiver.taskPendingIntent(this, task.id, task.title))
    }

    private fun render() {
        list.removeAllViews()
        if (tasks.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "No tasks yet"
                setTextColor(Color.parseColor("#B0BEC5"))
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(20, 40, 20, 40)
            })
            return
        }
        val format = SimpleDateFormat("EEE, dd MMM yyyy • HH:mm", Locale.getDefault())
        for (task in tasks) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(if (task.done) Color.parseColor("#294A3A") else Color.parseColor("#222D4D"))
                setPadding(18, 14, 18, 14)
            }
            val title = TextView(this).apply {
                text = if (task.done) "✓ ${task.title}" else task.title
                setTextColor(Color.WHITE)
                textSize = 20f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            val due = TextView(this).apply {
                text = format.format(Date(task.dueAtMs))
                setTextColor(Color.parseColor("#FFE082"))
                textSize = 16f
            }
            val notes = TextView(this).apply {
                text = task.notes
                setTextColor(Color.parseColor("#D0D8FF"))
                textSize = 16f
            }
            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 10, 0, 0)
            }
            fun action(label: String, listener: () -> Unit): TextView =
                TextView(this).apply {
                    text = label
                    setTextColor(Color.parseColor("#80D8FF"))
                    textSize = 16f
                    setPadding(12, 8, 12, 8)
                    setOnClickListener { listener() }
                }
            actions.addView(action(if (task.done) "Not Done" else "Done") {
                val i = tasks.indexOfFirst { it.id == task.id }
                if (i >= 0) {
                    val updated = task.copy(done = !task.done)
                    tasks[i] = updated
                    if (updated.done) {
                        cancelAlarm(task)
                        val notificationManager =
                            getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                        notificationManager.cancel(task.id.toInt())
                    } else {
                        scheduleAlarm(updated)
                    }
                }
                TaskStore.save(this, tasks)
                render()
            })
            actions.addView(action("+1 Hour") {
                moveTask(task, 60 * 60 * 1000L)
            })
            actions.addView(action("Next Day") {
                moveTask(task, 24 * 60 * 60 * 1000L)
            })
            actions.addView(action("Edit") { showTaskEditor(task) })
            actions.addView(action("Delete") {
                cancelAlarm(task)
                tasks.removeAll { it.id == task.id }
                TaskStore.save(this, tasks)
                render()
            })
            card.addView(title)
            card.addView(due)
            if (task.notes.isNotEmpty()) card.addView(notes)
            card.addView(android.widget.HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(actions)
            })
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 12 }
            list.addView(card, params)
        }
    }

    private fun moveTask(task: PlannerTask, delta: Long) {
        val i = tasks.indexOfFirst { it.id == task.id }
        if (i >= 0) {
            val moved = task.copy(dueAtMs = task.dueAtMs + delta)
            tasks[i] = moved
            TaskStore.save(this, tasks)
            scheduleAlarm(moved)
            render()
        }
    }
}
