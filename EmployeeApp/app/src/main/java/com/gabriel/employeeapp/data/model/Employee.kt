package com.gabriel.employeeapp.data.model

data class Employee(
    val id: Int = 0,
    val name: String = "",
    val description: String? = "",
    val position: String? = "",
    val email: String? = "",
    val imageUrl: String? = ""
)
