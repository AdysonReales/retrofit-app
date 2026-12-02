package com.gabriel.employeeapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gabriel.employeeapp.data.model.Employee
import com.gabriel.employeeapp.data.remote.EmployeeApi
import com.gabriel.employeeapp.di.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EmployeeState(
    val employees: List<Employee> = emptyList(),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null
)

class EmployeeViewModel : ViewModel() {
    private val api = RetrofitClient.instance.create(EmployeeApi::class.java)
    private val _state = MutableStateFlow(EmployeeState())
    val state: StateFlow<EmployeeState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val employees = api.getEmployees()
                _state.value = _state.value.copy(employees = employees, loading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = "Couldn't load employees. Check that the backend is running, then try again.")
            }
        }
    }

    fun save(employee: Employee, onSaved: (Employee) -> Unit) {
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)
            try {
                val saved = if (employee.id == 0) api.createEmployee(employee) else api.updateEmployee(employee)
                _state.value = _state.value.copy(saving = false)
                onSaved(saved)
                refresh()
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = false, error = "Couldn't save this employee. Check your connection and try again.")
            }
        }
    }
    fun clearError() { _state.value = _state.value.copy(error = null) }
}
