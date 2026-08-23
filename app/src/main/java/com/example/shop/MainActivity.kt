package com.example.shop

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.shop.data.repository.AuthRepository
import com.example.shop.data.repository.ShopRepository
import com.example.shop.model.ShopProfile
import com.example.shop.navigation.AppScreen
import com.example.shop.ui.screens.auth.SignInScreen
import com.example.shop.ui.screens.auth.SignUpScreen
import com.example.shop.ui.screens.customer.CustomerStoreScreen
import com.example.shop.ui.screens.onboarding.ShopOnboardingScreen
import com.example.shop.ui.screens.retailer.RetailerProductListingScreen
import com.example.shop.ui.theme.ShopTheme
import com.example.shop.ui.viewmodel.CustomerViewModel
import com.example.shop.ui.components.shimmer
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("shop_prefs", Context.MODE_PRIVATE) }
            var themePreference by remember { mutableStateOf(prefs.getString("theme_pref", "system") ?: "system") }

            val darkTheme = when (themePreference) {
                "light" -> false
                "dark" -> true
                else -> isSystemInDarkTheme()
            }

            ShopTheme(darkTheme = darkTheme) {
                ShopApp(
                    themePreference = themePreference,
                    onThemeChange = { newTheme ->
                        themePreference = newTheme
                        prefs.edit { putString("theme_pref", newTheme) }
                    }
                )
            }
        }
    }
}

@Composable
private fun ShopApp(themePreference: String, onThemeChange: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authRepository = remember { AuthRepository() }
    val shopRepository = remember { ShopRepository() }
    val customerViewModel: CustomerViewModel = viewModel()
    val prefs = remember { context.getSharedPreferences("shop_prefs", Context.MODE_PRIVATE) }

    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.SignIn) }
    var currentUserMobile by rememberSaveable { mutableStateOf("") }
    var shopProfile by rememberSaveable { mutableStateOf<ShopProfile?>(null) }
    var isSyncing by remember { mutableStateOf(true) }
    var lastBackPressedTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        try {
            val auth = FirebaseAuth.getInstance()
            val user = auth.currentUser
            if (user != null && user.email != null) {
                val mobile = user.email!!.substringBefore("@")
                currentUserMobile = mobile
                
                val cachedUserType = prefs.getString("user_type", null)
                if (cachedUserType == "Retailer") {
                    val profile = shopRepository.loadShopProfile(mobile)
                    shopProfile = profile
                    currentScreen = if (profile != null) AppScreen.RetailerDashboard else AppScreen.Onboarding
                } else {
                    currentScreen = AppScreen.CustomerStore
                }
            } else {
                currentScreen = AppScreen.SignIn
            }
        } catch (e: Exception) {
            currentScreen = AppScreen.SignIn
        } finally {
            isSyncing = false
        }
    }

    BackHandler(enabled = true) {
        when (currentScreen) {
            AppScreen.SignUp -> currentScreen = AppScreen.SignIn
            AppScreen.SignIn, AppScreen.CustomerStore, AppScreen.RetailerDashboard -> {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastBackPressedTime < 2000) {
                    (context as? android.app.Activity)?.finish()
                } else {
                    lastBackPressedTime = currentTime
                    Toast.makeText(context, "Press back again to exit", Toast.LENGTH_SHORT).show()
                }
            }
            else -> currentScreen = AppScreen.SignIn
        }
    }

    // Modern Splash/Shimmer Transition
    if (isSyncing) {
        Box(modifier = Modifier.fillMaxSize().shimmer())
        return
    }

    when (currentScreen) {
        AppScreen.SignIn -> SignInScreen(
            onSignUpClick = { currentScreen = AppScreen.SignUp },
            onSignInSuccess = { userType, mobile ->
                currentUserMobile = mobile
                prefs.edit { putString("user_type", userType) }
                if (userType == "Retailer") {
                    scope.launch {
                        val profile = shopRepository.loadShopProfile(mobile)
                        shopProfile = profile
                        currentScreen = if (profile != null) AppScreen.RetailerDashboard else AppScreen.Onboarding
                    }
                } else {
                    currentScreen = AppScreen.CustomerStore
                }
            }
        )

        AppScreen.SignUp -> SignUpScreen(
            onSignInClick = { currentScreen = AppScreen.SignIn },
            onSignUpSuccess = { userType, mobile ->
                currentUserMobile = mobile
                prefs.edit { putString("user_type", userType) }
                if (userType == "Retailer") currentScreen = AppScreen.Onboarding
                else currentScreen = AppScreen.CustomerStore
            }
        )

        AppScreen.Onboarding -> ShopOnboardingScreen(onComplete = { profile ->
            scope.launch {
                shopRepository.saveShopProfile(currentUserMobile, profile)
                shopProfile = profile
                currentScreen = AppScreen.RetailerDashboard
            }
        })

        AppScreen.RetailerDashboard -> shopProfile?.let {
            RetailerProductListingScreen(
                shopProfile = it,
                mobile = currentUserMobile,
                themePreference = themePreference,
                onThemeChange = onThemeChange,
                onLogout = {
                    scope.launch {
                        authRepository.signOut()
                        currentScreen = AppScreen.SignIn
                    }
                }
            )
        }

        AppScreen.CustomerStore -> CustomerStoreScreen(
            mobile = currentUserMobile,
            onLogout = {
                scope.launch {
                    authRepository.signOut()
                    customerViewModel.clearSession()
                    currentScreen = AppScreen.SignIn
                }
            },
            themePreference = themePreference,
            onThemeChange = onThemeChange,
            viewModel = customerViewModel
        )
    }
}
