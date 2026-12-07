package com.example.plantpal.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.plantpal.ui.camera.CameraScreen
import com.example.plantpal.ui.chat.ChatScreen
import com.example.plantpal.ui.detail.PlantDetailScreen
import com.example.plantpal.ui.doctor.PlantDoctorScreen
import com.example.plantpal.ui.edit.EditPlantScreen
import com.example.plantpal.ui.edit.EditPlantViewModel
import com.example.plantpal.ui.light.LightCheckScreen
import com.example.plantpal.ui.list.PlantListScreen
import com.example.plantpal.ui.settings.SettingsScreen
import kotlinx.coroutines.flow.filterNotNull

object Routes {
    const val ARG_PLANT_ID = "plantId"
    const val LIST = "plants"
    const val ADD = "plants/add"
    const val EDIT = "plants/edit/{$ARG_PLANT_ID}"
    const val DETAIL = "plants/detail/{$ARG_PLANT_ID}"
    const val DOCTOR = "plants/doctor/{$ARG_PLANT_ID}"
    const val CHAT = "plants/chat/{$ARG_PLANT_ID}"
    const val LIGHT = "light"
    const val CAMERA = "camera"
    const val SETTINGS = "settings"

    /** Key used to send the new photo path from the camera screen back to the form. */
    const val RESULT_PHOTO_PATH = "photoPath"

    fun edit(plantId: Long) = "plants/edit/$plantId"
    fun detail(plantId: Long) = "plants/detail/$plantId"
    fun doctor(plantId: Long) = "plants/doctor/$plantId"
    fun chat(plantId: Long) = "plants/chat/$plantId"
}

private val plantIdArgument = listOf(navArgument(Routes.ARG_PLANT_ID) { type = NavType.LongType })

@Composable
fun PlantPalNavHost(
    openPlantId: Long = -1L,
    onOpenPlantHandled: () -> Unit = {}
) {
    val navController = rememberNavController()

    // A tap on a reminder notification opens that plant's detail screen.
    LaunchedEffect(openPlantId) {
        if (openPlantId >= 0) {
            navController.navigate(Routes.detail(openPlantId)) { launchSingleTop = true }
            onOpenPlantHandled()
        }
    }

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            PlantListScreen(
                onAddPlant = { navController.navigate(Routes.ADD) },
                onPlantClick = { plantId -> navController.navigate(Routes.detail(plantId)) },
                onOpenLightCheck = { navController.navigate(Routes.LIGHT) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(route = Routes.DETAIL, arguments = plantIdArgument) {
            PlantDetailScreen(
                onNavigateBack = { navController.popBackStack() },
                onEdit = { plantId -> navController.navigate(Routes.edit(plantId)) },
                onOpenDoctor = { plantId -> navController.navigate(Routes.doctor(plantId)) },
                onOpenChat = { plantId -> navController.navigate(Routes.chat(plantId)) }
            )
        }
        composable(route = Routes.DOCTOR, arguments = plantIdArgument) { entry ->
            PlantDoctorScreen(
                onNavigateBack = { navController.popBackStack() },
                onAskAi = {
                    val plantId = entry.arguments?.getLong(Routes.ARG_PLANT_ID) ?: -1L
                    navController.navigate(Routes.chat(plantId))
                }
            )
        }
        composable(route = Routes.CHAT, arguments = plantIdArgument) {
            ChatScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Routes.ADD) { entry ->
            EditPlantRoute(entry = entry, navController = navController)
        }
        composable(route = Routes.EDIT, arguments = plantIdArgument) { entry ->
            EditPlantRoute(entry = entry, navController = navController)
        }
        composable(Routes.LIGHT) {
            LightCheckScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Routes.CAMERA) {
            CameraScreen(
                onPhotoSaved = { path ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(Routes.RESULT_PHOTO_PATH, path)
                    navController.popBackStack()
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

/**
 * Add/Edit form. The photo path sent back by the camera screen is read from this
 * screen's own back stack entry and handed to the ViewModel.
 */
@Composable
private fun EditPlantRoute(entry: NavBackStackEntry, navController: NavHostController) {
    val viewModel: EditPlantViewModel = viewModel()
    val photoResults = remember(entry) {
        entry.savedStateHandle.getStateFlow<String?>(Routes.RESULT_PHOTO_PATH, null)
    }
    LaunchedEffect(photoResults) {
        photoResults.filterNotNull().collect { path -> viewModel.onPhotoTaken(path) }
    }

    EditPlantScreen(
        onNavigateBack = { navController.popBackStack() },
        onTakePhoto = { navController.navigate(Routes.CAMERA) },
        viewModel = viewModel
    )
}