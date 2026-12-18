package com.example.stockflow

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.stockflow.data.RoomProductRepository
import com.example.stockflow.data.RoomUserRepository
import com.example.stockflow.data.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.getDatabase(this).appDao()
        val productRepo = RoomProductRepository(dao)
        val userRepo = RoomUserRepository(dao)
        val session = SessionManager(this)

        lifecycleScope.launch(Dispatchers.IO) {
            if (productRepo.getCountOnce() == 0) {
                productRepo.seedDefaults()
            }
        }

        if (session.isLoggedIn()) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        setContent {
            StockFlowTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LoginScreen(userRepo) { email ->
                        session.saveLoginSession(email)
                        startActivity(Intent(this, HomeActivity::class.java))
                        finish()
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(userRepo: UserRepository, onLoginSuccess: (String) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegistering by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "StockFlow",
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1565C0)
        )
        Text(
            text = "Clothing Inventory",
            fontSize = 16.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 48.dp)
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                scope.launch {
                    val trimmedEmail = email.trim()
                    if (isRegistering) {
                        val emailError = Validators.validateEmail(trimmedEmail)
                        val passwordError = Validators.validatePassword(password)
                        val firstError = emailError ?: passwordError
                        if (firstError != null) {
                            Toast.makeText(context, firstError, Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        val existing = userRepo.getUser(trimmedEmail)
                        if (existing != null) {
                            Toast.makeText(context, "User already exists!", Toast.LENGTH_SHORT).show()
                        } else {
                            userRepo.insertUser(
                                User(
                                    email = trimmedEmail,
                                    password = PasswordHasher.hash(password)
                                )
                            )
                            Toast.makeText(context, "Account created! Please log in.", Toast.LENGTH_SHORT).show()
                            isRegistering = false
                        }
                    } else {
                        if (trimmedEmail.isEmpty() || password.isEmpty()) {
                            Toast.makeText(context, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        val user = userRepo.getUser(trimmedEmail)
                        if (user != null && PasswordHasher.verify(password, user.password)) {
                            if (!PasswordHasher.isHashed(user.password)) {
                                userRepo.updateUser(user.copy(password = PasswordHasher.hash(password)))
                            }
                            onLoginSuccess(user.email)
                        } else {
                            Toast.makeText(context, "Invalid credentials", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
        ) {
            Text(
                text = if (isRegistering) "Sign Up" else "Login",
                fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        TextButton(onClick = { isRegistering = !isRegistering }) {
            Text(
                text = if (isRegistering) "Back to Login" else "Create New Account",
                color = Color(0xFF1565C0)
            )
        }
    }
}

@Composable
fun StockFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF1565C0),
            onPrimary = Color.White,
            background = Color(0xFFF4F6FA),
            onBackground = Color(0xFF1F2937),
            surface = Color.White,
            onSurface = Color(0xFF1F2937),
            onSurfaceVariant = Color(0xFF6B7280)
        ),
        content = content
    )
}
