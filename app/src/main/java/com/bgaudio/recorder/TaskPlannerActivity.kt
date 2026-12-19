package com.bgaudio.recorder

import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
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

        val title = TextView(this).apply {
            text = "📅 Task Planner"
            setTextColor(Color.WHITE)
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val add = TextView(this).apply {
            text = "+ Add Task"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1565C0"))
            gravity = Gravity.CENTER
            textSize = 16f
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
            setText(existing?.title ?: "")
        }
        val notesInput = EditText(this).apply {
            hint = "Notes"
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
                        scheduleAlarm(task)
                        render()
                    }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun scheduleAlarm(task: PlannerTask) {
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, TaskAlarmReceiver::class.java).apply {
            putExtra("task_id", task.id)
            putExtra("task_title", task.title)
        }
        val pi = PendingIntent.getBroadcast(
            this,
            task.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
            !am.canScheduleExactAlarms()
        ) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.dueAtMs, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.dueAtMs, pi)
        }
    }

    private fun cancelAlarm(task: PlannerTask) {
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            this,
            task.id.toInt(),
            Intent(this, TaskAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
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
                textSize = 17f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            val due = TextView(this).apply {
                text = format.format(Date(task.dueAtMs))
                setTextColor(Color.parseColor("#FFE082"))
                textSize = 12f
            }
            val notes = TextView(this).apply {
                text = task.notes
                setTextColor(Color.parseColor("#D0D8FF"))
                textSize = 13f
            }
            val actions = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 10, 0, 0)
            }
            fun action(label: String, listener: () -> Unit): TextView =
                TextView(this).apply {
                    text = label
                    setTextColor(Color.parseColor("#80D8FF"))
                    textSize = 13f
                    setPadding(12, 8, 12, 8)
                    setOnClickListener { listener() }
                }
            actions.addView(action(if (task.done) "Not Done" else "Done") {
                val i = tasks.indexOfFirst { it.id == task.id }
                if (i >= 0) tasks[i] = task.copy(done = !task.done)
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
            card.addView(actions)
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
