package ir.moalemyar.app.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun MainMenuContent(
    menuIndex: Int,
    modifier: Modifier = Modifier,
    selectedClassId: Long? = null,
    onSelectClass: (Long) -> Unit = {},
    dataVersion: Int = 0,
    onDataChanged: () -> Unit = {},
    requestedModuleTable: String? = null,
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onOpenOnboarding: () -> Unit = {},
    onOpenMyClass: () -> Unit = {},
    onOpenDocumentVault: () -> Unit = {},
    onOpenContentStudio: () -> Unit = {},
    settingsTrigger: Int = 0,
    onMoreTabChanged: (Int) -> Unit = {},
    onNavigateToModule: (Int, String?) -> Unit = { _, _ -> }
) {
    when (menuIndex) {
        1 -> MyClassScreen(
            selectedClassId = selectedClassId,
            onSelectClass = onSelectClass,
            dataVersion = dataVersion,
            onDataChanged = onDataChanged,
            requestedModuleTable = requestedModuleTable,
            onNavigateToModule = onNavigateToModule,
            modifier = modifier
        )

        2 -> EducationScreen(
            selectedClassId = selectedClassId,
            onSelectClass = onSelectClass,
            dataVersion = dataVersion,
            onDataChanged = onDataChanged,
            requestedModuleTable = requestedModuleTable,
            onOpenMyClass = onOpenMyClass,
            onOpenContentStudio = onOpenContentStudio,
            modifier = modifier
        )

        3 -> ToolsScreen(
            selectedClassId = selectedClassId,
            onSelectClass = onSelectClass,
            dataVersion = dataVersion,
            onDataChanged = onDataChanged,
            requestedModuleTable = requestedModuleTable,
            modifier = modifier
        )

        4 -> MoreScreen(
            selectedClassId = selectedClassId,
            onSelectClass = onSelectClass,
            dataVersion = dataVersion,
            onDataChanged = onDataChanged,
            requestedModuleTable = requestedModuleTable,
            isDarkTheme = isDarkTheme,
            onToggleDarkTheme = onToggleDarkTheme,
            onOpenOnboarding = onOpenOnboarding,
            onOpenMyClass = onOpenMyClass,
            onOpenDocumentVault = onOpenDocumentVault,
            settingsTrigger = settingsTrigger,
            onActiveTabChanged = onMoreTabChanged,
            modifier = modifier
        )

        else -> RemindersScreen(
            selectedClassId = selectedClassId,
            onSelectClass = onSelectClass,
            dataVersion = dataVersion,
            onDataChanged = onDataChanged,
            requestedModuleTable = requestedModuleTable,
            onNavigateToModule = onNavigateToModule,
            modifier = modifier
        )
    }
}
