package com.lucirte.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth
import com.lucirte.admin.data.FirebaseConfigManager
import com.lucirte.admin.ui.screens.ProductFormScreen
import com.lucirte.admin.ui.screens.ProductListScreen
import com.lucirte.admin.ui.screens.SaleFormScreen
import com.lucirte.admin.ui.screens.SalesScreen
import com.lucirte.admin.ui.screens.UpdateChecker
import com.lucirte.admin.ui.theme.FloatingCirclesBackground
import com.lucirte.admin.ui.theme.InkEspresso
import com.lucirte.admin.ui.theme.LucirteTheme
import com.lucirte.admin.ui.theme.RosewoodPrimary
import com.lucirte.admin.ui.theme.SoftInkPlum
import com.lucirte.admin.ui.viewmodel.ProductViewModel
import com.lucirte.admin.ui.viewmodel.SaleViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        FirebaseConfigManager.initializeFirebase(this)

        // Inicio de sesión silencioso en segundo plano para habilitar escrituras en Firestore
        try {
            if (BuildConfig.ADMIN_EMAIL.isBlank() || BuildConfig.ADMIN_PASSWORD.isBlank()) {
                android.util.Log.w(
                    "MainActivity",
                    "Faltan LUCIRTE_ADMIN_EMAIL / LUCIRTE_ADMIN_PASSWORD en .env: no hay sesión silenciosa."
                )
            } else {
                val auth = FirebaseAuth.getInstance()
                auth.signInWithEmailAndPassword(
                    BuildConfig.ADMIN_EMAIL,
                    BuildConfig.ADMIN_PASSWORD
                )
                    .addOnSuccessListener {
                        android.util.Log.d("MainActivity", "Autenticación silenciosa exitosa")
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.e("MainActivity", "Fallo de autenticación silenciosa", e)
                    }
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error al iniciar sesión en Firebase", e)
        }

        setContent {
            // Las pantallas usan paleta porcelana clara fija para consistencia editorial con la web
            LucirteTheme(darkTheme = false) {
                val productViewModel: ProductViewModel = viewModel()
                val saleViewModel: SaleViewModel = viewModel()
                val navController = rememberNavController()

                val navigateRootTab: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo("product_list") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FloatingCirclesBackground()
                    UpdateChecker()
                    NavHost(
                        navController = navController,
                        startDestination = "product_list",
                        enterTransition = {
                            slideInHorizontally(initialOffsetX = { it }) + fadeIn()
                        },
                        exitTransition = {
                            slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
                        },
                        popEnterTransition = {
                            slideInHorizontally(initialOffsetX = { -it }) + fadeIn()
                        },
                        popExitTransition = {
                            slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
                        }
                    ) {
                        composable(
                            route = "product_list",
                            enterTransition = { fadeIn() },
                            exitTransition = { fadeOut() }
                        ) {
                            ProductListScreen(
                                viewModel = productViewModel,
                                onAddProduct = {
                                    navController.navigate("product_form") {
                                        launchSingleTop = true
                                    }
                                },
                                onEditProduct = { id ->
                                    navController.navigate("product_form?productId=$id") {
                                        launchSingleTop = true
                                    }
                                },
                                bottomBar = {
                                    LucirteBottomBar(
                                        currentRoute = "product_list",
                                        onSelectRoute = navigateRootTab
                                    )
                                }
                            )
                        }

                        composable(
                            route = "sales_list",
                            enterTransition = { fadeIn() },
                            exitTransition = { fadeOut() }
                        ) {
                            SalesScreen(
                                saleViewModel = saleViewModel,
                                onAddSale = {
                                    navController.navigate("sale_form") {
                                        launchSingleTop = true
                                    }
                                },
                                onEditSale = { id ->
                                    navController.navigate("sale_form?saleId=$id") {
                                        launchSingleTop = true
                                    }
                                },
                                bottomBar = {
                                    LucirteBottomBar(
                                        currentRoute = "sales_list",
                                        onSelectRoute = navigateRootTab
                                    )
                                }
                            )
                        }

                        composable(
                            route = "product_form?productId={productId}",
                            arguments = listOf(
                                navArgument("productId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            val productId = backStackEntry.arguments?.getString("productId")
                            ProductFormScreen(
                                viewModel = productViewModel,
                                productId = productId,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(
                            route = "sale_form?saleId={saleId}",
                            arguments = listOf(
                                navArgument("saleId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { backStackEntry ->
                            val saleId = backStackEntry.arguments?.getString("saleId")
                            SaleFormScreen(
                                saleViewModel = saleViewModel,
                                productViewModel = productViewModel,
                                saleId = saleId,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LucirteBottomBar(
    currentRoute: String,
    onSelectRoute: (String) -> Unit
) {
    NavigationBar(
        containerColor = Color.White.copy(alpha = 0.96f),
        contentColor = InkEspresso
    ) {
        NavigationBarItem(
            selected = currentRoute == "product_list",
            onClick = { onSelectRoute("product_list") },
            icon = { Icon(Icons.Default.Home, contentDescription = "Catálogo") },
            label = {
                Text(
                    text = "Catálogo",
                    fontWeight = if (currentRoute == "product_list") FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = RosewoodPrimary,
                selectedTextColor = InkEspresso,
                indicatorColor = RosewoodPrimary.copy(alpha = 0.14f),
                unselectedIconColor = SoftInkPlum.copy(alpha = 0.65f),
                unselectedTextColor = SoftInkPlum.copy(alpha = 0.65f)
            )
        )
        NavigationBarItem(
            selected = currentRoute == "sales_list",
            onClick = { onSelectRoute("sales_list") },
            icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Ventas") },
            label = {
                Text(
                    text = "Ventas",
                    fontWeight = if (currentRoute == "sales_list") FontWeight.Bold else FontWeight.Medium
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = RosewoodPrimary,
                selectedTextColor = InkEspresso,
                indicatorColor = RosewoodPrimary.copy(alpha = 0.14f),
                unselectedIconColor = SoftInkPlum.copy(alpha = 0.65f),
                unselectedTextColor = SoftInkPlum.copy(alpha = 0.65f)
            )
        )
    }
}
