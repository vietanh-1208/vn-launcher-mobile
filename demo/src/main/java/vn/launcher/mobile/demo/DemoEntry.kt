package vn.launcher.mobile.demo

/**
 * VN Launcher Mobile - Public UI Demo Skeleton
 * Full engine, native core, mod dependency resolver, and runtime integration
 * are shipped exclusively in official signed Release APKs.
 */
data class DemoLauncherState(
    val appName: String = "VN Launcher Mobile",
    val version: String = "2.1.0-demo",
    val supportedLoaders: List<String> = listOf("Vanilla", "Fabric", "Forge", "NeoForge", "Quilt"),
    val defaultRenderer: String = "MobileGlues",
    val releaseFeedUrl: String = "https://api.github.com/repos/vietanh-1208/vn-launcher-mobile/releases/latest"
)

fun describeDemo(state: DemoLauncherState = DemoLauncherState()): String {
    return "${state.appName} (${state.version}) - Official APKs: ${state.releaseFeedUrl}"
}
