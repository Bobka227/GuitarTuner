package com.example.myapplication.model

import java.io.Serializable

data class Tuning(
    val instrument: String,
    val name: String,
    val strings: List<String>
) : Serializable
