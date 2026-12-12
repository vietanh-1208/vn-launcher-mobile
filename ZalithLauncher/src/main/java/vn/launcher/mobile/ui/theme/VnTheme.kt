package vn.launcher.mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.launcher.mobile.ui.model.VnLanguage

object VnColors {
    val Background = Color(0xFFF4FAF6)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFEAF3ED)
    val Mist = Color(0xFFF0FDF4)
    val Primary = Color(0xFF16A34A)
    val PrimaryDark = Color(0xFF15803D)
    val PrimaryDeep = Color(0xFF14532D)
    val PrimaryBright = Color(0xFF4ADE80)
    val PrimaryContainer = Color(0xFFDCFCE7)
    val OnPrimary = Color(0xFFFFFFFF)
    val OnPrimaryContainer = Color(0xFF052E16)
    val TextPrimary = Color(0xFF11261D)
    val TextSecondary = Color(0xFF5B7065)
    val Outline = Color(0xFFD1E7DB)
    val WarningContainer = Color(0xFFFEF3C7)
    val OnWarningContainer = Color(0xFF78350F)
    val WarningBorder = Color(0xFFF59E0B)
    val Error = Color(0xFFDC2626)
    val ErrorContainer = Color(0xFFFEE2E2)
    val OnErrorContainer = Color(0xFF7F1D1D)
    val MicrosoftBlue = Color(0xFF0284C7)
    val MicrosoftContainer = Color(0xFFE0F2FE)
    val OfflineGray = Color(0xFF475569)
    val OfflineContainer = Color(0xFFF1F5F9)
}

private val VnLightColorScheme = lightColorScheme(
    primary = VnColors.Primary,
    onPrimary = VnColors.OnPrimary,
    primaryContainer = VnColors.PrimaryContainer,
    onPrimaryContainer = VnColors.OnPrimaryContainer,
    secondary = VnColors.PrimaryDark,
    onSecondary = Color.White,
    secondaryContainer = VnColors.SurfaceVariant,
    onSecondaryContainer = VnColors.OnPrimaryContainer,
    background = VnColors.Background,
    onBackground = VnColors.TextPrimary,
    surface = VnColors.Surface,
    onSurface = VnColors.TextPrimary,
    surfaceVariant = VnColors.SurfaceVariant,
    onSurfaceVariant = VnColors.TextSecondary,
    outline = VnColors.Outline,
    error = VnColors.Error,
    onError = Color.White,
    errorContainer = VnColors.ErrorContainer,
    onErrorContainer = VnColors.OnErrorContainer
)

private val VnTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        color = VnColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Bold,
        color = VnColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        color = VnColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
        color = VnColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        color = VnColors.TextSecondary
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    )
)

private val VnShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Immutable
data class VnStrings(
    val appTitle: String,
    val tabHome: String,
    val tabContent: String,
    val tabAccounts: String,
    val tabControls: String,
    val tabSettings: String,
    val playNow: String,
    val cancelLaunch: String,
    val runningGame: String,
    val selectInstance: String,
    val noInstanceTitle: String,
    val noInstanceDesc: String,
    val currentAccount: String,
    val noAccountSelected: String,
    val offlineLabel: String,
    val microsoftLabel: String,
    val quickConfig: String,
    val ramLabel: String,
    val rendererLabel: String,
    val statusIdle: String,
    val importModpackBtn: String,
    val searchPlaceholder: String,
    val searchBtn: String,
    val sourceLabel: String,
    val kindMod: String,
    val kindResourcePack: String,
    val kindShader: String,
    val installBtn: String,
    val installedBtn: String,
    val installingBtn: String,
    val noSearchResults: String,
    val modpackModalTitle: String,
    val formatLabel: String,
    val formatMrpack: String,
    val formatCurseForge: String,
    val formatCustomZip: String,
    val mcVersionLabel: String,
    val loaderLabel: String,
    val modCountLabel: String,
    val spaceRequiredLabel: String,
    val securityWarningTitle: String,
    val unrecognizedFilesTitle: String,
    val conflictCandidatesTitle: String,
    val manualMcLoaderTitle: String,
    val targetInstanceNameLabel: String,
    val createNewInstanceLabel: String,
    val missingCfModsTitle: String,
    val missingCfModsDesc: String,
    val openOfficialPage: String,
    val pickLocalFile: String,
    val resolvedLabel: String,
    val cancelBtn: String,
    val continueBtn: String,
    val cleanupTempBtn: String,
    val accountsTitle: String,
    val addOfflineTitle: String,
    val offlineUsernameLabel: String,
    val offlineUsernameHint: String,
    val offlineUsernameRuleError: String,
    val createOfflineBtn: String,
    val microsoftAuthTitle: String,
    val microsoftAuthDesc: String,
    val startMicrosoftLoginBtn: String,
    val deviceCodeLabel: String,
    val copyCodeBtn: String,
    val openBrowserBtn: String,
    val deleteAccountBtn: String,
    val activeBadge: String,
    val controlsTitle: String,
    val importControlBtn: String,
    val noControlLayouts: String,
    val settingsTitle: String,
    val languageLabel: String,
    val jvmArgsLabel: String,
    val logsTitle: String,
    val clearLogsBtn: String,
    val copyLogsBtn: String,
    val noLogsYet: String
)

private val ViStrings = VnStrings(
    appTitle = "VN Launcher",
    tabHome = "Trang chủ",
    tabContent = "Mod & Gói",
    tabAccounts = "Tài khoản",
    tabControls = "Điều khiển",
    tabSettings = "Cài đặt",
    playNow = "CHƠI NGAY",
    cancelLaunch = "HỦY KHỞI CHẠY",
    runningGame = "ĐANG CHẠY",
    selectInstance = "Chọn hồ sơ game (Instance)",
    noInstanceTitle = "Chưa có hồ sơ game nào",
    noInstanceDesc = "Bạn có thể vào mục Mod & Gói để nhập modpack (.mrpack / .zip) và tạo hồ sơ mới ngay.",
    currentAccount = "Tài khoản đang dùng",
    noAccountSelected = "Chưa chọn tài khoản",
    offlineLabel = "Offline (UUID v3)",
    microsoftLabel = "Microsoft",
    quickConfig = "Thiết lập nhanh",
    ramLabel = "Bộ nhớ RAM",
    rendererLabel = "Trình dựng đồ họa (Renderer)",
    statusIdle = "Sẵn sàng khởi chạy Minecraft: Java Edition",
    importModpackBtn = "Nhập modpack (.mrpack / .zip)",
    searchPlaceholder = "Tìm mod, resource pack, shader...",
    searchBtn = "Tìm",
    sourceLabel = "Nguồn",
    kindMod = "Mod",
    kindResourcePack = "Resource Pack",
    kindShader = "Shader",
    installBtn = "Cài đặt",
    installedBtn = "Đã cài",
    installingBtn = "Đang cài...",
    noSearchResults = "Chưa có kết quả. Hãy nhập từ khóa và nhấn Tìm.",
    modpackModalTitle = "Xem trước & Nhập Modpack",
    formatLabel = "Định dạng",
    formatMrpack = "Modrinth (.mrpack)",
    formatCurseForge = "CurseForge (.zip)",
    formatCustomZip = "ZIP tự gom",
    mcVersionLabel = "Phiên bản Minecraft",
    loaderLabel = "Mod Loader",
    modCountLabel = "Số lượng mod",
    spaceRequiredLabel = "Dung lượng cần",
    securityWarningTitle = "Cảnh báo an toàn",
    unrecognizedFilesTitle = "Tệp chưa nhận diện",
    conflictCandidatesTitle = "Phát hiện nhiều metadata — hãy chọn gói đúng",
    manualMcLoaderTitle = "ZIP tự gom thiếu metadata — chọn Minecraft & Loader",
    targetInstanceNameLabel = "Tên hồ sơ (Instance) mới",
    createNewInstanceLabel = "Tạo hồ sơ riêng cho modpack này",
    missingCfModsTitle = "Mod CurseForge bị khóa tải tự động",
    missingCfModsDesc = "Tác giả mod không cho phép tải qua API. Hãy mở trang chính thức để tải về rồi chọn file thủ công.",
    openOfficialPage = "Mở trang chính thức",
    pickLocalFile = "Chọn file thủ công",
    resolvedLabel = "Đã chọn",
    cancelBtn = "Hủy",
    continueBtn = "Tiếp tục",
    cleanupTempBtn = "Dọn phần tạm",
    accountsTitle = "Quản lý tài khoản",
    addOfflineTitle = "Tạo tài khoản Offline",
    offlineUsernameLabel = "Tên người chơi (3–16 ký tự)",
    offlineUsernameHint = "Chỉ gồm chữ cái, số và dấu gạch dưới (_)",
    offlineUsernameRuleError = "Tên phải dài 3–16 ký tự (chữ, số, _).",
    createOfflineBtn = "Thêm tài khoản Offline",
    microsoftAuthTitle = "Đăng nhập Microsoft (Device Code)",
    microsoftAuthDesc = "Đăng nhập tài khoản bản quyền an toàn qua mã thiết bị.",
    startMicrosoftLoginBtn = "Đăng nhập Microsoft",
    deviceCodeLabel = "Mã xác thực thiết bị",
    copyCodeBtn = "Sao chép mã",
    openBrowserBtn = "Mở trình duyệt",
    deleteAccountBtn = "Xóa",
    activeBadge = "Đang dùng",
    controlsTitle = "Bố cục nút điều khiển (controlmap/*.json)",
    importControlBtn = "Nhập bố cục (.json)",
    noControlLayouts = "Chưa có bố cục điều khiển nào.",
    settingsTitle = "Cài đặt hệ thống & JVM",
    languageLabel = "Ngôn ngữ giao diện",
    jvmArgsLabel = "Tham số JVM (JVM Args)",
    logsTitle = "Nhật ký game (Log)",
    clearLogsBtn = "Xóa log",
    copyLogsBtn = "Sao chép",
    noLogsYet = "Chưa có nhật ký nào được ghi nhận."
)

private val EnStrings = VnStrings(
    appTitle = "VN Launcher",
    tabHome = "Home",
    tabContent = "Mods & Packs",
    tabAccounts = "Accounts",
    tabControls = "Controls",
    tabSettings = "Settings",
    playNow = "PLAY NOW",
    cancelLaunch = "CANCEL LAUNCH",
    runningGame = "RUNNING",
    selectInstance = "Select Game Instance",
    noInstanceTitle = "No instances available",
    noInstanceDesc = "Go to Mods & Packs to import a modpack (.mrpack / .zip) and create a new instance.",
    currentAccount = "Active Account",
    noAccountSelected = "No account selected",
    offlineLabel = "Offline (UUID v3)",
    microsoftLabel = "Microsoft",
    quickConfig = "Quick Configuration",
    ramLabel = "Memory (RAM)",
    rendererLabel = "Graphics Renderer",
    statusIdle = "Ready to launch Minecraft: Java Edition",
    importModpackBtn = "Import modpack (.mrpack / .zip)",
    searchPlaceholder = "Search mods, resource packs, shaders...",
    searchBtn = "Search",
    sourceLabel = "Source",
    kindMod = "Mod",
    kindResourcePack = "Resource Pack",
    kindShader = "Shader",
    installBtn = "Install",
    installedBtn = "Installed",
    installingBtn = "Installing...",
    noSearchResults = "No results yet. Enter a keyword and tap Search.",
    modpackModalTitle = "Modpack Preview & Import",
    formatLabel = "Format",
    formatMrpack = "Modrinth (.mrpack)",
    formatCurseForge = "CurseForge (.zip)",
    formatCustomZip = "Custom ZIP",
    mcVersionLabel = "Minecraft Version",
    loaderLabel = "Mod Loader",
    modCountLabel = "Mod count",
    spaceRequiredLabel = "Required space",
    securityWarningTitle = "Security warnings",
    unrecognizedFilesTitle = "Unrecognized files",
    conflictCandidatesTitle = "Multiple metadata entries found — select one",
    manualMcLoaderTitle = "Custom ZIP lacks metadata — choose MC & Loader",
    targetInstanceNameLabel = "New Instance Name",
    createNewInstanceLabel = "Create a dedicated instance for this modpack",
    missingCfModsTitle = "CurseForge mods blocked from auto-download",
    missingCfModsDesc = "Author disabled third-party API downloads. Open the official page to download, then pick the file manually.",
    openOfficialPage = "Open official page",
    pickLocalFile = "Pick file manually",
    resolvedLabel = "Selected",
    cancelBtn = "Cancel",
    continueBtn = "Continue",
    cleanupTempBtn = "Clean temp files",
    accountsTitle = "Account Management",
    addOfflineTitle = "Create Offline Account",
    offlineUsernameLabel = "Username (3–16 chars)",
    offlineUsernameHint = "Letters, numbers, and underscores (_) only",
    offlineUsernameRuleError = "Username must be 3–16 chars (letters, digits, _).",
    createOfflineBtn = "Add Offline Account",
    microsoftAuthTitle = "Microsoft Sign-In (Device Code)",
    microsoftAuthDesc = "Sign in securely with your licensed Minecraft account.",
    startMicrosoftLoginBtn = "Sign in with Microsoft",
    deviceCodeLabel = "Device Verification Code",
    copyCodeBtn = "Copy code",
    openBrowserBtn = "Open browser",
    deleteAccountBtn = "Remove",
    activeBadge = "Active",
    controlsTitle = "Control Layouts (controlmap/*.json)",
    importControlBtn = "Import layout (.json)",
    noControlLayouts = "No control layouts available.",
    settingsTitle = "System & JVM Settings",
    languageLabel = "Interface Language",
    jvmArgsLabel = "JVM Arguments",
    logsTitle = "Game Logs",
    clearLogsBtn = "Clear",
    copyLogsBtn = "Copy",
    noLogsYet = "No logs recorded yet."
)

val LocalVnStrings = staticCompositionLocalOf { ViStrings }

@Composable
fun VnTheme(
    language: VnLanguage = VnLanguage.VI,
    content: @Composable () -> Unit
) {
    val strings = when (language) {
        VnLanguage.VI -> ViStrings
        VnLanguage.EN -> EnStrings
    }
    CompositionLocalProvider(LocalVnStrings provides strings) {
        MaterialTheme(
            colorScheme = VnLightColorScheme,
            typography = VnTypography,
            shapes = VnShapes,
            content = content
        )
    }
}
