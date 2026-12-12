package vn.launcher.mobile.ui.model

import androidx.compose.runtime.Immutable

enum class VnLanguage {
    VI,
    EN
}

enum class VnTab {
    HOME,
    CONTENT,
    SERVERS,
    ACCOUNTS,
    CONTROLS,
    SETTINGS
}

enum class RendererType(
    val id: String,
    val displayName: String,
    val descriptionVi: String,
    val descriptionEn: String
) {
    HOLY_GL4ES(
        id = "holy_gl4es",
        displayName = "Holy GL4ES",
        descriptionVi = "Tương thích rộng, ổn định cho đa số GPU Adreno/Mali.",
        descriptionEn = "Broad compatibility, stable for most Adreno/Mali GPUs."
    ),
    MOBILE_GLUES(
        id = "mobile_glues",
        displayName = "MobileGlues",
        descriptionVi = "Hiệu năng OpenGL hiện đại tốt, hỗ trợ shader mới.",
        descriptionEn = "Modern OpenGL translation with strong shader support."
    ),
    ZINK(
        id = "zink",
        displayName = "Zink",
        descriptionVi = "OpenGL trên Vulkan, tối ưu cho thiết bị hỗ trợ Vulkan tốt.",
        descriptionEn = "OpenGL over Vulkan, best for capable Vulkan drivers."
    )
}

enum class ModLoaderType(
    val id: String,
    val displayName: String
) {
    VANILLA("vanilla", "Vanilla"),
    FABRIC("fabric", "Fabric"),
    FORGE("forge", "Forge"),
    NEOFORGE("neoforge", "NeoForge"),
    QUILT("quilt", "Quilt")
}

enum class AccountType {
    OFFLINE,
    MICROSOFT,
    ELY_BY
}

enum class ContentSource(val displayName: String) {
    MODRINTH("Modrinth"),
    CURSEFORGE("CurseForge")
}

enum class ContentKind {
    MOD,
    RESOURCE_PACK,
    SHADER
}

enum class ModpackFormat {
    MODRINTH_MRPACK,
    CURSEFORGE_ZIP,
    CUSTOM_ZIP
}

enum class LaunchPhase {
    IDLE,
    PREPARING,
    DOWNLOADING,
    LAUNCHING,
    RUNNING,
    ERROR
}

@Immutable
data class InstanceItem(
    val id: String,
    val name: String,
    val mcVersion: String,
    val loader: ModLoaderType,
    val loaderVersion: String? = null,
    val modCount: Int = 0,
    val sizeMb: Long = 0L,
    val lastPlayedLabel: String? = null,
    val iconText: String = "MC"
)

@Immutable
data class AccountItem(
    val id: String,
    val username: String,
    val type: AccountType,
    val uuid: String,
    val isActive: Boolean = false,
    val tokenExpiresAtLabel: String? = null
)

@Immutable
data class MicrosoftAuthSessionUi(
    val isInProgress: Boolean = false,
    val userCode: String? = null,
    val verificationUrl: String = "https://www.microsoft.com/link",
    val expiresInSeconds: Int = 0,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@Immutable
data class CatalogContentItem(
    val id: String,
    val title: String,
    val summary: String,
    val author: String,
    val source: ContentSource,
    val kind: ContentKind,
    val mcVersions: List<String> = emptyList(),
    val loaders: List<ModLoaderType> = emptyList(),
    val downloadsCount: Long = 0L,
    val isInstalled: Boolean = false,
    val isInstalling: Boolean = false,
    val iconUrl: String? = null
)

@Immutable
data class InstalledContentItem(
    val fileName: String,
    val filePath: String,
    val displayName: String,
    val version: String? = null,
    val isEnabled: Boolean = true,
    val sizeKb: Long = 0L,
    val kind: ContentKind = ContentKind.MOD,
    val iconPath: String? = null
)

@Immutable
data class MissingCfModUi(
    val projectId: String,
    val fileId: String,
    val name: String,
    val fileName: String,
    val downloadPageUrl: String,
    val localFilePickedName: String? = null,
    val isResolved: Boolean = false
)

@Immutable
data class ModpackCandidateUi(
    val candidateId: String,
    val format: ModpackFormat,
    val label: String,
    val detectedMcVersion: String? = null,
    val detectedLoader: ModLoaderType? = null
)

@Immutable
data class ModpackPreviewUi(
    val sessionId: String,
    val sourceFileName: String,
    val format: ModpackFormat,
    val packName: String,
    val packVersion: String? = null,
    val mcVersion: String? = null,
    val loader: ModLoaderType? = null,
    val loaderVersion: String? = null,
    val modCount: Int = 0,
    val requiredSpaceMb: Long = 0L,
    val securityWarnings: List<String> = emptyList(),
    val unrecognizedFiles: List<String> = emptyList(),
    val conflictingCandidates: List<ModpackCandidateUi> = emptyList(),
    val selectedCandidateId: String? = null,
    val requiresManualMcAndLoader: Boolean = false,
    val availableMcVersions: List<String> = listOf(
        "1.21.4",
        "1.21.1",
        "1.20.4",
        "1.20.1",
        "1.19.2",
        "1.18.2",
        "1.16.5",
        "1.12.2"
    ),
    val manualMcVersion: String = "1.20.1",
    val manualLoader: ModLoaderType = ModLoaderType.FABRIC,
    val targetInstanceName: String = "",
    val createNewInstance: Boolean = true,
    val missingCfMods: List<MissingCfModUi> = emptyList(),
    val isImporting: Boolean = false,
    val importProgress: Float = 0f,
    val importStatusText: String? = null,
    val errorMessage: String? = null,
    val canContinue: Boolean = true
)

@Immutable
data class ControlLayoutItem(
    val id: String,
    val name: String,
    val filePath: String,
    val author: String? = null,
    val buttonCount: Int = 0,
    val isSelected: Boolean = false
)

@Immutable
data class ServerItem(
    val name: String,
    val ip: String,
    val badge: String? = null,
    val isDefault: Boolean = false,
    val isFeatured: Boolean = false,
    val inGame: Boolean = true,
    val sticky: Boolean = true,
    val pingMs: Long? = null,
    val isPinging: Boolean = false
)

@Immutable
data class UpdateStatusUi(
    val isChecking: Boolean = false,
    val hasUpdate: Boolean = false,
    val latestVersion: String = "",
    val releaseNotes: String = "",
    val apkUrl: String = "",
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val statusMessage: String? = null
)

@Immutable
data class CreateVersionModalUi(
    val isLoadingVersions: Boolean = false,
    val releaseVersions: List<String> = emptyList(),
    val allVersions: List<String> = emptyList(),
    val showSnapshots: Boolean = false,
    val searchQuery: String = "",
    val selectedVersion: String = "1.21.4",
    val customName: String = "",
    val selectedLoader: ModLoaderType = ModLoaderType.FABRIC,
    val isInstalling: Boolean = false,
    val installStatus: String? = null,
    val errorMessage: String? = null
)

@Immutable
data class LaunchStatusUi(
    val phase: LaunchPhase = LaunchPhase.IDLE,
    val progress: Float = 0f,
    val statusText: String = "",
    val errorText: String? = null
)

@Immutable
data class VnUiState(
    val language: VnLanguage = VnLanguage.VI,
    val currentTab: VnTab = VnTab.HOME,
    val instances: List<InstanceItem> = emptyList(),
    val selectedInstanceId: String? = null,
    val accounts: List<AccountItem> = emptyList(),
    val activeAccountId: String? = null,
    val microsoftAuth: MicrosoftAuthSessionUi = MicrosoftAuthSessionUi(),
    val isElyByLoggingIn: Boolean = false,
    val elyByError: String? = null,
    val ramMb: Int = 2048,
    val minRamMb: Int = 512,
    val maxRamMb: Int = 8192,
    val renderer: RendererType = RendererType.MOBILE_GLUES,
    val resolutionPercent: Int = 100,
    val isApplyingOptimize: Boolean = false,
    val optimizeStatusMessage: String? = null,
    val jvmArgs: String = "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions",
    val launchStatus: LaunchStatusUi = LaunchStatusUi(),
    val contentSearchQuery: String = "",
    val contentSource: ContentSource = ContentSource.MODRINTH,
    val contentKind: ContentKind = ContentKind.MOD,
    val isSearchingContent: Boolean = false,
    val contentResults: List<CatalogContentItem> = emptyList(),
    val installedContent: List<InstalledContentItem> = emptyList(),
    val isLoadingInstalled: Boolean = false,
    val modpackPreview: ModpackPreviewUi? = null,
    val createVersionModal: CreateVersionModalUi? = null,
    val controlLayouts: List<ControlLayoutItem> = emptyList(),
    val selectedControlLayoutId: String? = null,
    val servers: List<ServerItem> = emptyList(),
    val isLoadingServers: Boolean = false,
    val newServerName: String = "",
    val newServerIp: String = "",
    val gameLogs: List<String> = emptyList(),
    val appVersion: String = "2.0.0",
    val lockNoBobAndFov: Boolean = true,
    val updateStatus: UpdateStatusUi = UpdateStatusUi()
)

@Immutable
data class VnUiActions(
    val onSelectTab: (VnTab) -> Unit = {},
    val onChangeLanguage: (VnLanguage) -> Unit = {},
    val onSelectInstance: (String) -> Unit = {},
    val onDeleteInstance: (String) -> Unit = {},
    val onPlayClick: () -> Unit = {},
    val onCancelLaunch: () -> Unit = {},
    val onChangeRamMb: (Int) -> Unit = {},
    val onSelectRenderer: (RendererType) -> Unit = {},
    val onChangeResolutionPercent: (Int) -> Unit = {},
    val onOptimizeLowEndDevice: () -> Unit = {},
    val onContentQueryChange: (String) -> Unit = {},
    val onContentSourceChange: (ContentSource) -> Unit = {},
    val onContentKindChange: (ContentKind) -> Unit = {},
    val onSearchContent: () -> Unit = {},
    val onInstallContent: (CatalogContentItem) -> Unit = {},
    val onRefreshInstalledContent: () -> Unit = {},
    val onToggleInstalledContent: (InstalledContentItem) -> Unit = {},
    val onDeleteInstalledContent: (InstalledContentItem) -> Unit = {},
    val onOpenModpackPicker: () -> Unit = {},
    val onOpenDownloadGame: () -> Unit = {},
    val onDismissCreateVersion: () -> Unit = {},
    val onCreateVersionNameChange: (String) -> Unit = {},
    val onCreateVersionSearchChange: (String) -> Unit = {},
    val onCreateVersionSelectMc: (String) -> Unit = {},
    val onCreateVersionToggleSnapshots: (Boolean) -> Unit = {},
    val onCreateVersionSelectLoader: (ModLoaderType) -> Unit = {},
    val onConfirmCreateVersion: () -> Unit = {},
    val onCancelCreateVersionInstall: () -> Unit = {},
    val onRefreshServers: () -> Unit = {},
    val onNewServerNameChange: (String) -> Unit = {},
    val onNewServerIpChange: (String) -> Unit = {},
    val onAddUserServer: () -> Unit = {},
    val onDeleteUserServer: (String) -> Unit = {},
    val onJoinServer: (ServerItem) -> Unit = {},
    val onSelectModpackCandidate: (String) -> Unit = {},
    val onModpackManualMcChange: (String) -> Unit = {},
    val onModpackManualLoaderChange: (ModLoaderType) -> Unit = {},
    val onModpackTargetNameChange: (String) -> Unit = {},
    val onModpackCreateNewInstanceChange: (Boolean) -> Unit = {},
    val onOpenMissingCfModPage: (MissingCfModUi) -> Unit = {},
    val onPickManualCfModFile: (MissingCfModUi) -> Unit = {},
    val onConfirmModpackImport: () -> Unit = {},
    val onCancelModpackImport: () -> Unit = {},
    val onCleanupModpackTemp: () -> Unit = {},
    val onSelectAccount: (String) -> Unit = {},
    val onCreateOfflineAccount: (String) -> Unit = {},
    val onDeleteAccount: (String) -> Unit = {},
    val onStartMicrosoftLogin: () -> Unit = {},
    val onOpenMicrosoftVerificationUrl: (String) -> Unit = {},
    val onCancelMicrosoftLogin: () -> Unit = {},
    val onLoginElyBy: (String, String) -> Unit = { _, _ -> },
    val onSelectControlLayout: (String) -> Unit = {},
    val onImportControlLayout: () -> Unit = {},
    val onChangeJvmArgs: (String) -> Unit = {},
    val onClearLogs: () -> Unit = {},
    val onCopyLogs: () -> Unit = {},
    val onCheckUpdate: () -> Unit = {},
    val onDownloadAndInstallUpdate: () -> Unit = {},
    val onToggleLockNoBobAndFov: (Boolean) -> Unit = {}
)
