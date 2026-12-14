package com.king.mycompleterwandanfirebaseapp

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class Student(
    var name: String = "",
    var adm_no: String = "",
    var phone: String = "",
    var key: String = ""
)
