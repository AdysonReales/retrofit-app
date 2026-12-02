package com.gabriel.employeeapp.data.remote

import com.gabriel.employeeapp.data.model.Employee
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

interface EmployeeApi {
    @GET("api/employee") suspend fun getEmployees(): List<Employee>
    // The sample backend uses PUT to create and POST to update.
    @PUT("api/employee") suspend fun createEmployee(@Body employee: Employee): Employee
    @POST("api/employee") suspend fun updateEmployee(@Body employee: Employee): Employee
}
