package com.gabriel.employeeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gabriel.employeeapp.data.model.Employee
import com.gabriel.employeeapp.ui.theme.EmployeeAppTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role.Companion.Image

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EmployeeAppTheme {
                EmployeeScreen()
            }
        }
    }
}

@Composable
fun EmployeeScreen(viewModel: EmployeeViewModel = viewModel()) {
    val Employees by viewModel.employees.collectAsState()

    if(Employees.isEmpty()){
        LoadingScreen()
    } else {
        EmployeeList(Employees = Employees)
    }

}



@Composable
fun EmployeeList(Employees: List<Employee>) {
    LazyColumn {
        items(Employees) { Employee ->
            EmployeeItem(Employee = Employee)
        }
    }
}



@Composable
fun EmployeeItem(Employee: Employee) {
    Row {
        Column {
        Text(text = Employee.id.toString())
        Text(text = Employee.name)
        }
    }
}
@Preview
@Composable
fun PreviewEmployeeItem() {
    Row {
        Image(
            painter = painterResource(R.drawable.lesson2_05),
            contentDescription = "Contact profile picture",
        )
        Column {
            Text(text = "0")
            Text(text = "HarryTruman")
        }
    }
}

@Composable
fun LoadingScreen() {
    Text("Loading...")
}

@Composable
fun ErrorScreen(message: String) {
    Text("Error: $message")
}

