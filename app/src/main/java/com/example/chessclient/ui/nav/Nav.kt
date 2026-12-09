package com.example.chessclient.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.NavType
import androidx.navigation.compose.rememberNavController
import com.example.chessclient.ui.screens.*

object Routes {
    const val HOME = "home"
    const val SETUP = "setup"
    const val LOBBY = "lobby/{gameId}"
    const val BOARD = "board/{gameId}?mode={mode}"
    const val RESULT = "result/{gameId}?pgn={pgn}&reason={reason}&winner={winner}"
    const val CHATS = "chats"
    const val CHAT = "chat/{chatId}"
    const val AUTH = "auth"
    const val SETTINGS = "settings"

    fun lobby(gameId: String) = "lobby/$gameId"
    fun board(gameId: String, mode: String) = "board/$gameId?mode=$mode"
    fun result(gameId: String, pgn: String, reason: String, winner: String?) =
        "result/$gameId?pgn=$pgn&reason=$reason&winner=${winner ?: ""}"
    fun chat(chatId: String) = "chat/$chatId"
}

@Composable
fun AppNav(controller: NavHostController = rememberNavController()) {
    NavHost(navController = controller, startDestination = Routes.HOME) {
        composable(Routes.HOME) { HomeScreen(controller) }
        composable(Routes.SETUP) { GameSetupScreen(controller) }
        composable(Routes.LOBBY) { back -> LobbyScreen(controller, back.arguments?.getString("gameId")!!) }
        composable(
            Routes.BOARD,
            arguments = listOf(
                navArgument("gameId") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType; defaultValue = "NETWORK" }
            )
        ) { back ->
            BoardScreen(
                controller,
                back.arguments?.getString("gameId")!!,
                back.arguments?.getString("mode") ?: "NETWORK"
            )
        }
        composable(
            Routes.RESULT,
            arguments = listOf(
                navArgument("gameId") { type = NavType.StringType },
                navArgument("pgn") { type = NavType.StringType },
                navArgument("reason") { type = NavType.StringType },
                navArgument("winner") { type = NavType.StringType; nullable = true }
            )
        ) { back ->
            ResultScreen(
                controller,
                back.arguments?.getString("pgn") ?: "",
                back.arguments?.getString("reason") ?: "",
                back.arguments?.getString("winner")
            )
        }
        composable(Routes.CHATS) { ChatListScreen(controller) }
        composable(Routes.CHAT, arguments = listOf(navArgument("chatId") { type = NavType.StringType })) { back ->
            ChatScreen(controller, back.arguments?.getString("chatId")!!)
        }
        composable(Routes.AUTH) { AuthScreen(controller) }
        composable(Routes.SETTINGS) { SettingsScreen(controller) }
    }
}