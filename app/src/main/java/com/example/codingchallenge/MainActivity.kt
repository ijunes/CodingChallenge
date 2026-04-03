package com.example.codingchallenge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.codingchallenge.characters.ui.CharacterListScreen
import com.example.codingchallenge.details.CharacterDetailScreen
import com.example.codingchallenge.ui.LocalAnimatedVisibilityScope
import com.example.codingchallenge.ui.LocalSharedTransitionScope
import com.example.codingchallenge.ui.theme.CodingChallengeTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CodingChallengeTheme {
                val navController = rememberNavController()
                @OptIn(ExperimentalSharedTransitionApi::class)
                SharedTransitionLayout {
                    NavHost(navController = navController, startDestination = "characters") {
                        composable("characters") {
                            CompositionLocalProvider(
                                LocalSharedTransitionScope provides this@SharedTransitionLayout,
                                LocalAnimatedVisibilityScope provides this
                            ) {
                                val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
                                Scaffold(
                                    modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
                                    topBar = {
                                        TopAppBar(
                                            title = { Text("CodingChallenge") },
                                            scrollBehavior = scrollBehavior
                                        )
                                    }
                                ) { innerPadding ->
                                    CharacterListScreen(
                                        onCharacterClick = { character ->
                                            navController.navigate("details/${character.id}")
                                        },
                                        modifier = Modifier.padding(innerPadding)
                                    )
                                }
                            }
                        }
                        composable(
                            route = "details/{characterId}",
                            arguments = listOf(navArgument("characterId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val id = backStackEntry.arguments?.getInt("characterId") ?: return@composable
                            CompositionLocalProvider(
                                LocalSharedTransitionScope provides this@SharedTransitionLayout,
                                LocalAnimatedVisibilityScope provides this
                            ) {
                                CharacterDetailScreen(
                                    characterId = id,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}