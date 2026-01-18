package com.example.holoscope.calendar

import android.view.View
import android.widget.TextView
import com.example.holoscope.R
import com.kizitonwose.calendar.view.ViewContainer

class DayViewContainer(view: View) : ViewContainer(view) {
    val textView: TextView = view.findViewById(R.id.dayText)
}
