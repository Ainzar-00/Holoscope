package com.example.holoscope.modals

import kotlin.text.replace

object enumconverter {
    fun importanceconverter(value:String): String{
        return value.replace("_", " ").lowercase().replaceFirstChar { c -> c.uppercase() }
    }
}