package ee.ut.connect.ui

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.analytics.FirebaseAnalytics
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.google.firebase.auth.FirebaseAuth
import ee.ut.connect.ui.chat.ChatRoute
import ee.ut.connect.ui.login.LoginRoute
import ee.ut.connect.ui.profile.ProfileRoute
import ee.ut.connect.ui.users.UsersRoute
import ee.ut.connect.data.repository.ConnectGroup
import ee.ut.connect.data.repository.PushInstallationRepository
import ee.ut.connect.ui.theme.ConnectThemeStyle
import kotlinx.serialization.Serializable

@Serializable data object LoginDestination
@Serializable data object UsersDestination
@Serializable data object ProfileDestination
@Serializable data class ChatDestination(val userId: String, val displayName: String, val username: String = "")
@Serializable data class GroupChatDestination(val groupId: String, val groupName: String)

@Composable
fun ConnectApp(onThemeChange: (ConnectThemeStyle) -> Unit = {}) {
    val navController = rememberNavController()
    val context = LocalContext.current.applicationContext
    val analytics = remember(context) { FirebaseAnalytics.getInstance(context) }
    val auth = FirebaseAuth.getInstance()
    val startDestination = remember {
        if (auth.currentUser?.isEmailVerified == true) UsersDestination else LoginDestination
    }
    NavHost(navController = navController, startDestination = startDestination) {
        composable<LoginDestination> {
            LoginRoute {
                navController.navigate(UsersDestination) {
                    popUpTo(LoginDestination) { inclusive = true }
                }
            }
        }
        composable<UsersDestination> {
            UsersRoute(
                onOpenProfile = { navController.navigate(ProfileDestination) },
                onSignOut = {
                    val finishSignOut = {
                        auth.signOut()
                        navController.navigate(LoginDestination) {
                            popUpTo(UsersDestination) { inclusive = true }
                        }
                    }
                    val uid = auth.currentUser?.uid
                    if (uid == null) finishSignOut()
                    else PushInstallationRepository.removeCurrentInstallation(uid, finishSignOut)
                },
                onUserSelected = { user ->
                    analytics.logEvent("chat_opened", Bundle().apply { putString("chat_type", "direct") })
                    navController.navigate(
                        ChatDestination(
                            userId = user.id,
                            displayName = user.displayName,
                            username = user.username,
                        )
                    )
                },
                onGroupSelected = { group ->
                    analytics.logEvent("chat_opened", Bundle().apply { putString("chat_type", "group") })
                    navController.navigate(GroupChatDestination(group.id, group.name))
                },
            )
        }
        composable<ProfileDestination> {
            ProfileRoute(onBack = navController::navigateUp, onThemeChange = onThemeChange)
        }
        composable<ChatDestination> { entry ->
            val destination = entry.toRoute<ChatDestination>()
            ChatRoute(destination.userId, destination.displayName, navController::navigateUp, username = destination.username)
        }
        composable<GroupChatDestination> { entry ->
            val destination = entry.toRoute<GroupChatDestination>()
            ChatRoute(destination.groupId, destination.groupName, navController::navigateUp, isGroup = true)
        }
    }
}
