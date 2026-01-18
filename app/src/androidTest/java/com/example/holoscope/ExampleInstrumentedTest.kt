package com.example.holoscope.reminders


import android.Manifest
import android.os.Build
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.test.uiautomator.UiDevice
import com.example.holoscope.R
import org.hamcrest.Matchers.not
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MyremindersEspressoTest {

    private lateinit var scenario: ActivityScenario<Myreminders>
    private lateinit var device: UiDevice

    @get:Rule
    val permissionRule: GrantPermissionRule = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        GrantPermissionRule.grant()
    }

    @Before
    fun setup() {
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

        disableAnimations()

        scenario = ActivityScenario.launch(Myreminders::class.java)

        waitFor(1000)
    }

    @After
    fun tearDown() {
        enableAnimations()
        scenario.close()
    }

    @Test
    fun testAddFourTasks() {
        addTask(
            title = "Complete Project Report",
            category = "Work",
            importance = "Important",
            content = "Finish the Q4 project report and submit to manager"
        )
        waitFor(500)

        addTask(
            title = "Buy Groceries",
            category = "Personal",
            importance = "Normal",
            content = "Milk, eggs, bread, and vegetables"
        )
        waitFor(500)

        addTask(
            title = "Prepare for Exam",
            category = "Study",
            importance = "Important",
            content = "Review chapters 5-8 for math exam"
        )
        waitFor(500)

        addTask(
            title = "Doctor Appointment",
            category = "Health",
            importance = "Not important",
            content = "Annual checkup at 3 PM"
        )
        waitFor(500)

        onView(withId(R.id.rvReminders))
            .check(matches(isDisplayed()))
    }

    @Test
    fun testEditTask() {
        addTask(
            title = "Original Task",
            category = "Work",
            importance = "Normal",
            content = "Original content"
        )
        waitFor(1000)

        onView(withId(R.id.rvReminders))
            .perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnEdit)
            ))
        waitFor(800)

        onView(withId(R.id.overlayContainer))
            .check(matches(isDisplayed()))

        closeSoftKeyboard()
        waitFor(300)

        onView(withId(R.id.inputTitle))
            .perform(scrollTo())

        waitFor(200)

        onView(withId(R.id.inputTitle))
            .perform(replaceText("Updated Task Title"))

        closeSoftKeyboard()
        waitFor(500)

        onView(withId(R.id.inputContent))
            .perform(scrollTo())

        waitFor(300)

        onView(withId(R.id.inputContent))
            .perform(replaceText("Updated task content with new information"))

        closeSoftKeyboard()
        waitFor(500)

        onView(withId(R.id.btnSave))
            .perform(scrollTo())

        waitFor(200)

        onView(withId(R.id.btnSave))
            .perform(click())

        waitFor(1000)

        onView(withId(R.id.overlayContainer))
            .check(matches(not(isDisplayed())))
    }

    @Test
    fun testDeleteTask() {
        addTask(
            title = "Task to Delete",
            category = "Personal",
            importance = "Not important",
            content = "This task will be deleted"
        )
        waitFor(1000)

        onView(withId(R.id.rvReminders))
            .perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnDelete)
            ))
        waitFor(500)

        onView(withText("Delete"))
            .perform(click())
        waitFor(500)
    }

    @Test
    fun testDeleteMultipleTasks() {
        addTask("Task 1", "Work", "Normal", "Content 1")
        waitFor(500)
        addTask("Task 2", "Personal", "Important", "Content 2")
        waitFor(500)
        addTask("Task 3", "Study", "Not important", "Content 3")
        waitFor(1000)

        onView(withId(R.id.rvReminders))
            .perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnDelete)
            ))
        waitFor(300)
        onView(withText("Delete")).perform(click())
        waitFor(500)

        onView(withId(R.id.rvReminders))
            .perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnDelete)
            ))
        waitFor(300)
        onView(withText("Delete")).perform(click())
        waitFor(500)
    }

    @Test
    fun testCompleteWorkflow_AddEditDelete() {
        addTask(
            title = "Workflow Test Task",
            category = "Work",
            importance = "Important",
            content = "Testing complete workflow"
        )
        waitFor(1000)

        onView(withId(R.id.rvReminders))
            .perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnEdit)
            ))
        waitFor(500)

        closeSoftKeyboard()
        waitFor(300)

        onView(withId(R.id.inputTitle))
            .perform(scrollTo(), replaceText("Edited Workflow Task"))

        closeSoftKeyboard()
        waitFor(300)

        onView(withId(R.id.btnSave))
            .perform(scrollTo(), click())

        waitFor(1000)

        // 3. Delete the task
        onView(withId(R.id.rvReminders))
            .perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnDelete)
            ))
        waitFor(300)

        onView(withText("Delete"))
            .perform(click())
        waitFor(500)
    }

    @Test
    fun testAutoFillWhenFieldsEmpty() {
        addTask(
            title = "",
            category = "",
            importance = "",
            content = "Content for autofill test"
        )
        waitFor(2000)

        onView(withId(R.id.rvReminders))
            .perform(RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                0,
                clickChildViewWithId(R.id.btnEdit)
            ))
        waitFor(800)

        onView(withId(R.id.overlayContainer))
            .check(matches(isDisplayed()))

        onView(withId(R.id.inputTitle))
            .check(matches(not(withText(""))))

        onView(withId(R.id.inputCategory))
            .check(matches(not(withText(""))))

        onView(withId(R.id.inputImportance))
            .check(matches(not(withText(""))))

        closeSoftKeyboard()
        waitFor(300)
        onView(withId(R.id.btnSave))
            .perform(scrollTo(), click())
        waitFor(500)
    }

    private fun addTask(
        title: String,
        category: String,
        importance: String,
        content: String
    ) {
        scenario.onActivity { activity ->
            activity.runOnUiThread {
                activity.findViewById<android.widget.FrameLayout>(R.id.overlayContainer).visibility =
                    android.view.View.VISIBLE
            }
        }
        waitFor(500)

        closeSoftKeyboard()
        waitFor(200)

        if (title.isNotEmpty()) {
            onView(withId(R.id.inputTitle))
                .perform(scrollTo(), replaceText(title))
            closeSoftKeyboard()
            waitFor(300)
        } else {
            onView(withId(R.id.inputTitle))
                .perform(scrollTo())
            waitFor(200)
        }

        if (category.isNotEmpty()) {
            onView(withId(R.id.inputCategory))
                .perform(scrollTo(), replaceText(category))
            closeSoftKeyboard()
            waitFor(300)
        } else {
            onView(withId(R.id.inputCategory))
                .perform(scrollTo())
            waitFor(200)
        }

        if (importance.isNotEmpty()) {
            onView(withId(R.id.inputImportance))
                .perform(scrollTo(), replaceText(importance))
            closeSoftKeyboard()
            waitFor(300)
        } else {
            onView(withId(R.id.inputImportance))
                .perform(scrollTo())
            waitFor(200)
        }

        scenario.onActivity { activity ->
            activity.runOnUiThread {
                val calendar = java.util.Calendar.getInstance()
                calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
                calendar.set(java.util.Calendar.HOUR_OF_DAY, 12)
                calendar.set(java.util.Calendar.MINUTE, 0)

                activity.pickedDeadline = calendar.timeInMillis

                val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                activity.findViewById<com.google.android.material.textfield.TextInputEditText>(
                    R.id.inputDateTime
                ).setText(dateFormat.format(calendar.time))
            }
        }
        waitFor(300)

        closeSoftKeyboard()
        waitFor(300)

        onView(withId(R.id.inputContent))
            .perform(scrollTo())

        waitFor(300)

        onView(withId(R.id.inputContent))
            .perform(replaceText(content))

        closeSoftKeyboard()
        waitFor(500)

        onView(withId(R.id.btnSave))
            .perform(scrollTo())

        waitFor(200)

        onView(withId(R.id.btnSave))
            .perform(click())

        waitFor(1000)
    }

    private fun clickChildViewWithId(id: Int): ViewAction {
        return object : ViewAction {
            override fun getConstraints() = null

            override fun getDescription() = "Click on a child view with specified id."

            override fun perform(uiController: UiController, view: View) {
                val v = view.findViewById<View>(id)
                v.performClick()
            }
        }
    }

    private fun waitFor(millis: Long) {
        Thread.sleep(millis)
    }

    private fun disableAnimations() {
        device.executeShellCommand("settings put global window_animation_scale 0")
        device.executeShellCommand("settings put global transition_animation_scale 0")
        device.executeShellCommand("settings put global animator_duration_scale 0")
    }

    private fun enableAnimations() {
        device.executeShellCommand("settings put global window_animation_scale 1")
        device.executeShellCommand("settings put global transition_animation_scale 1")
        device.executeShellCommand("settings put global animator_duration_scale 1")
    }
}
