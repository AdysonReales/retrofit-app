package com.gabriel.employeeapp

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gabriel.employeeapp.data.model.Employee
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val Navy = Color(0xFF183451)
private val Blue = Color(0xFF315E7C)
private val Background = Color(0xFFF6F6F0)
private val Muted = Color(0xFF617283)
private val PaleBlue = Color(0xFFE1EDF0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Background, surface = Color.White, onSurface = Navy)) {
                EmployeeDirectory()
            }
        }
    }
}

private enum class Screen { LIST, DETAIL, FORM }

@Composable
fun EmployeeDirectory(viewModel: EmployeeViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    var screen by rememberSaveable { mutableStateOf(Screen.LIST) }
    var selectedId by rememberSaveable { mutableIntStateOf(0) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val selected = state.employees.find { it.id == selectedId }

    fun back() {
        viewModel.clearError()
        screen = if (screen == Screen.FORM && editing && selected != null) Screen.DETAIL else Screen.LIST
    }
    BackHandler(enabled = screen != Screen.LIST) { back() }

    Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        when (screen) {
            Screen.LIST -> EmployeeListScreen(
                state = state,
                onRefresh = viewModel::refresh,
                onAdd = { viewModel.clearError(); editing = false; selectedId = 0; screen = Screen.FORM },
                onSelect = { selectedId = it.id; screen = Screen.DETAIL }
            )
            Screen.DETAIL -> {
                if (selected != null) EmployeeDetailScreen(selected, onBack = ::back, onEdit = {
                    viewModel.clearError(); editing = true; screen = Screen.FORM
                }) else LaunchedEffect(Unit) { screen = Screen.LIST }
            }
            Screen.FORM -> EmployeeFormScreen(
                employee = if (editing) selected else null,
                saving = state.saving,
                error = state.error,
                onBack = ::back,
                onSave = { employee -> viewModel.save(employee) { saved ->
                    selectedId = saved.id
                    // The refreshed list is loaded after the save; return to it immediately.
                    screen = Screen.LIST
                } }
            )
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String, action: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(subtitle.uppercase(), color = Blue, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.height(4.dp))
            Text(title, color = Navy, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        }
        action()
    }
}

@Composable
private fun EmployeeListScreen(state: EmployeeState, onRefresh: () -> Unit, onAdd: () -> Unit, onSelect: (Employee) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Header("Employees", "People directory") {
            TextButton(onClick = onRefresh, enabled = !state.loading) { Text("Refresh") }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("YOUR TEAM", color = Muted, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${state.employees.size} people", color = Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))
        when {
            state.loading && state.employees.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.error != null && state.employees.isEmpty() -> Column(Modifier.weight(1f).fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text(state.error, color = Muted); Spacer(Modifier.height(12.dp)); OutlinedButton(onClick = onRefresh) { Text("Try again") }
            }
            state.employees.isEmpty() -> Column(Modifier.weight(1f).fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("Your directory is empty", color = Navy, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Spacer(Modifier.height(8.dp)); Text("Add your first employee to get started.", color = Muted)
            }
            else -> LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.error != null) item { Text(state.error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(4.dp)) }
                items(state.employees, key = { it.id }) { employee -> EmployeeCard(employee) { onSelect(employee) } }
            }
        }
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp).height(54.dp), shape = RoundedCornerShape(16.dp)) {
            Text("+  Add employee", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmployeeCard(employee: Employee, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color.White, shape = RoundedCornerShape(18.dp), shadowElevation = 2.dp) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            EmployeeAvatar(employee, 60)
            Spacer(Modifier.width(15.dp))
            Column(Modifier.weight(1f)) {
                Text(employee.name, color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(employee.position?.takeIf { it.isNotBlank() } ?: "Team member", color = Blue, fontSize = 13.sp, maxLines = 1)
                Text("ID  ${employee.id}", color = Muted, fontSize = 12.sp)
            }
            Text("›", color = Blue, fontSize = 26.sp)
        }
    }
}

@Composable
private fun EmployeeAvatar(employee: Employee, size: Int) {
    val imageUrl = employee.imageUrl.orEmpty().trim()
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = imageUrl) {
        value = null
        if (imageUrl.startsWith("https://") || imageUrl.startsWith("http://")) {
            value = withContext(Dispatchers.IO) {
                var connection: HttpURLConnection? = null
                try {
                    connection = URL(imageUrl).openConnection() as HttpURLConnection
                    connection.connectTimeout = 8000; connection.readTimeout = 8000
                    connection.inputStream.use { BitmapFactory.decodeStream(it) }
                } catch (_: Exception) { null } finally { connection?.disconnect() }
            }
        }
    }
    Box(Modifier.size(size.dp).clip(CircleShape).background(PaleBlue), contentAlignment = Alignment.Center) {
        if (bitmap != null) Image(bitmap!!.asImageBitmap(), contentDescription = "Photo of ${employee.name}", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(employee.name.trim().firstOrNull()?.uppercase() ?: "?", color = Blue, fontSize = (size / 3).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmployeeDetailScreen(employee: Employee, onBack: () -> Unit, onEdit: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Header("Employee details", "Directory") { TextButton(onClick = onBack) { Text("Back") } }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp)); EmployeeAvatar(employee, 112); Spacer(Modifier.height(16.dp))
            Text(employee.name, color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Text(employee.position?.takeIf { it.isNotBlank() } ?: "Team member", color = Blue)
            Spacer(Modifier.height(24.dp))
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    DetailRow("EMPLOYEE ID", "#${employee.id}")
                    DetailRow("EMAIL", employee.email)
                    DetailRow("ABOUT", employee.description)
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(onClick = onEdit, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text("Edit employee") }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String?) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(label, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(5.dp)); Text(value?.takeIf { it.isNotBlank() } ?: "Not provided", color = Navy, fontSize = 16.sp)
    }
}

@Composable
private fun EmployeeFormScreen(employee: Employee?, saving: Boolean, error: String?, onBack: () -> Unit, onSave: (Employee) -> Unit) {
    var name by rememberSaveable(employee?.id) { mutableStateOf(employee?.name.orEmpty()) }
    var position by rememberSaveable(employee?.id) { mutableStateOf(employee?.position.orEmpty()) }
    var email by rememberSaveable(employee?.id) { mutableStateOf(employee?.email.orEmpty()) }
    var description by rememberSaveable(employee?.id) { mutableStateOf(employee?.description.orEmpty()) }
    var imageUrl by rememberSaveable(employee?.id) { mutableStateOf(employee?.imageUrl.orEmpty()) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val urlInvalid = imageUrl.isNotBlank() && !imageUrl.trim().startsWith("http://") && !imageUrl.trim().startsWith("https://")
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState())) {
        Header(if (employee == null) "Add employee" else "Edit employee", "People directory") { TextButton(onClick = onBack, enabled = !saving) { Text("Cancel") } }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("Fill in the details below. Only the name is required.", color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name *") }, isError = attempted && name.isBlank(), singleLine = true, modifier = Modifier.fillMaxWidth())
            if (attempted && name.isBlank()) Text("Please enter a name.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = position, onValueChange = { position = it }, label = { Text("Position") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Additional details") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Photo URL") }, placeholder = { Text("https://example.com/photo.jpg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), isError = attempted && urlInvalid, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text(if (attempted && urlInvalid) "Enter an http or https URL." else "Paste a link to an image, or leave blank.", color = if (attempted && urlInvalid) MaterialTheme.colorScheme.error else Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(24.dp))
            Button(onClick = {
                attempted = true
                if (name.isNotBlank() && !urlInvalid) onSave(Employee(id = employee?.id ?: 0, name = name.trim(), position = position.trim(), email = email.trim(), description = description.trim(), imageUrl = imageUrl.trim()))
            }, enabled = !saving, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(16.dp)) { Text(if (saving) "Saving…" else "Save employee") }
            Spacer(Modifier.navigationBarsPadding().height(24.dp))
        }
    }
}
