package vn.sochitieu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import vn.sochitieu.reminder.ReminderScheduler
import vn.sochitieu.ui.screens.BudgetScreen
import vn.sochitieu.ui.screens.CategoriesScreen
import vn.sochitieu.ui.screens.EditScreen
import vn.sochitieu.ui.screens.HomeScreen
import vn.sochitieu.ui.screens.RecurringEditScreen
import vn.sochitieu.ui.screens.RecurringScreen
import vn.sochitieu.ui.screens.SearchScreen
import vn.sochitieu.ui.screens.SettingsScreen
import vn.sochitieu.ui.screens.SummaryScreen
import vn.sochitieu.ui.screens.SyncScreen
import vn.sochitieu.ui.screens.WalletsScreen
import vn.sochitieu.ui.theme.SoChiTieuTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Căn lại lịch nhắc nhở mỗi lần mở app (không làm gì nếu nhắc nhở đang tắt).
        ReminderScheduler.apply(this)
        setContent {
            SoChiTieuTheme {
                AppNavigation(viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Tự ghi các giao dịch định kỳ đã đến hạn.
        viewModel.generateRecurring()
    }
}

@Composable
private fun AppNavigation(vm: MainViewModel) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                vm = vm,
                onAdd = { nav.navigate("edit/0") },
                onEdit = { id -> nav.navigate("edit/$id") },
                onSearch = {
                    vm.clearSearchFilter()
                    nav.navigate("search")
                },
                onSummary = {
                    vm.syncSummaryToHome()
                    nav.navigate("summary")
                },
                onBudget = {
                    vm.syncSummaryToHome()
                    nav.navigate("budget")
                },
                onRecurring = { nav.navigate("recurring") },
                onWallets = { nav.navigate("wallets") },
                onSync = { nav.navigate("sync") },
                onSettings = { nav.navigate("settings") },
                onCategories = { nav.navigate("categories") }
            )
        }
        composable(
            route = "edit/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            EditScreen(
                vm = vm,
                id = entry.arguments?.getLong("id") ?: 0L,
                onDone = { nav.popBackStack() }
            )
        }
        composable("search") {
            SearchScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onEdit = { id -> nav.navigate("edit/$id") }
            )
        }
        composable("summary") {
            SummaryScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable("budget") {
            BudgetScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable("recurring") {
            RecurringScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onAdd = { nav.navigate("recurring_edit/0") },
                onEdit = { id -> nav.navigate("recurring_edit/$id") }
            )
        }
        composable(
            route = "recurring_edit/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            RecurringEditScreen(
                vm = vm,
                id = entry.arguments?.getLong("id") ?: 0L,
                onDone = { nav.popBackStack() }
            )
        }
        composable("sync") {
            SyncScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable("wallets") {
            WalletsScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable("categories") {
            CategoriesScreen(vm = vm, onBack = { nav.popBackStack() })
        }
    }
}
