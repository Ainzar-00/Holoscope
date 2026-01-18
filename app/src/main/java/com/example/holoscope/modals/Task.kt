package com.example.holoscope.modals


import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id:Int=0 ,
    var title:String?,
    val type: String,
    var content:String,
    var importance:String? ,
    var category:String?,
    val date:Long,
    val deadline: Long
)

