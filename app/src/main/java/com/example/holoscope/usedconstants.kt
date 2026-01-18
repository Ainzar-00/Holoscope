package com.example.holoscope

import com.example.holoscope.modals.ImportanceEnum
import com.example.holoscope.modals.enumconverter

object usedconstants {
    val veryimportantstring= enumconverter.importanceconverter(ImportanceEnum.VERY_IMPORTANT.name)
    val importantstring= enumconverter.importanceconverter(ImportanceEnum.IMPORTANT.name)
    val insistingstring=enumconverter.importanceconverter(ImportanceEnum.INSISTING.name)

    val canbedelayedstring=enumconverter.importanceconverter(ImportanceEnum.CAN_BE_DELAYED.name)
    val notimportantstring=enumconverter.importanceconverter(ImportanceEnum.NOT_IMPORTANT.name)

    val listImportance=listOf<String>(
        veryimportantstring,importantstring,insistingstring,canbedelayedstring,notimportantstring
    )
}