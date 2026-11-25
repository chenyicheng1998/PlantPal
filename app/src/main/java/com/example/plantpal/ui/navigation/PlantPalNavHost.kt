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
import com.example.plantpal.ui.edit.EditPlantScreen
import com.example.plantpal.ui.edit.EditPlantViewModel
import com.example.plantpal.ui.light.LightCheckScreen
import com.example.plantpal.ui.list.PlantListScreen
import kotlinx.coroutines.flow.filterNotNull

object Routes {
    const val ARG_PLANT_ID = "plantId"
    const val LIST = "plants"
    const val ADD = "plants/add"
    const val EDIT = "plants/edit/{$ARG_PLANT_ID}"
    const val LIGHT = "light"
    const val CAMERA = "camera"

    /** Key used to send the new photo path from the camera screen back to the form. */
    const val RESULT_PHOTO_PATH = "photoPath"

    fun edit(plantId: Long) = "plants/edit/$plantId"
}

@Composable
fun PlantPalNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            PlantListScreen(
                onAddPlant = { navController.navigate(Routes.ADD) },
                onPlantClick = { plantId -> navController.navigate(Routes.edit(plantId)) },
                onOpenLightCheck = { navController.navigate(Routes.LIGHT) }
            )
        }
        composable(Routes.ADD) { entry ->
            EditPlantRoute(entry = entry, navController = navController)
        }
        composable(
            route = Routes.EDIT,
            arguments = listOf(navArgument(Routes.ARG_PLANT_ID) { type = NavType.LongType })
        ) { entry ->
            EditPlantRoute(entry = entry, navController = navController)
        }
        composable(Routes.LIGHT) {
            LightCheckScreen(onNavigateBack = { navController.popBackStack() })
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