package com.king.mycompleterwandanfirebaseapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.FirebaseDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RwandanPortalTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RwandanPortalApp()
                }
            }
        }
    }
}

@Composable
private fun RwandanPortalApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    val students = remember {
        FirebaseDatabase.getInstance().reference.child("Students")
    }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var authRoute by rememberSaveable { mutableStateOf(AuthRoute.SIGN_IN) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            auth = auth,
            route = authRoute,
            onRouteChange = { authRoute = it }
        )
    } else {
        StudentDashboard(
            user = signedInUser,
            auth = auth,
            studentsReference = students
        )
    }
}

internal enum class AuthRoute {
    SIGN_IN,
    REGISTER,
    RESET_PASSWORD
}
