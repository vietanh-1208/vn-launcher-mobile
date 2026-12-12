/*
 * VN Launcher Mobile (GNU GPLv3)
 * Bridge between :vn-ui (Compose), vn-core (Rust JNI), and ZalithLauncher Execution Backend.
 */
package vn.launcher.mobile.bridge

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountType as ZalithAccountType
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.auth_server.AuthServerHelper
import com.movtery.zalithlauncher.game.account.isAuthServerAccount
import com.movtery.zalithlauncher.game.account.isLocalAccount
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.fabric.FabricVersions
import com.movtery.zalithlauncher.game.addons.modloader.forgelike.forge.ForgeVersions
import com.movtery.zalithlauncher.game.addons.modloader.forgelike.neoforge.NeoForgeVersions
import com.movtery.zalithlauncher.game.control.ControlManager
import com.movtery.zalithlauncher.game.download.game.GameDownloadInfo
import com.movtery.zalithlauncher.game.download.game.GameInstaller
import com.movtery.zalithlauncher.game.path.getVersionsHome
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersion
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersions
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.viewmodel.LaunchGameViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import vn.launcher.mobile.core.VnCoreNative
import vn.launcher.mobile.ui.model.AccountItem
import vn.launcher.mobile.ui.model.AccountType
import vn.launcher.mobile.ui.model.ContentKind
import vn.launcher.mobile.ui.model.ControlLayoutItem
import vn.launcher.mobile.ui.model.CreateVersionModalUi
import vn.launcher.mobile.ui.model.LaunchPhase
import vn.launcher.mobile.ui.model.LaunchStatusUi
import vn.launcher.mobile.ui.model.InstanceItem
import vn.launcher.mobile.ui.model.MissingCfModUi
import vn.launcher.mobile.ui.model.ModLoaderType
import vn.launcher.mobile.ui.model.ModpackFormat
import vn.launcher.mobile.ui.model.ModpackPreviewUi
import vn.launcher.mobile.ui.model.RendererType
import vn.launcher.mobile.ui.model.UpdateStatusUi
import vn.launcher.mobile.ui.model.VnLanguage
import vn.launcher.mobile.ui.model.VnTab
import vn.launcher.mobile.ui.model.VnUiActions
import vn.launcher.mobile.ui.model.VnUiState
import java.io.File

class VnMobileCoordinator(
    private val context: Context,
    private val scope: CoroutineScope,
    private val launchGameViewModel: LaunchGameViewModel,
    private val onRequestModpackPicker: () -> Unit,
    private val onRequestControlPicker: () -> Unit,
    private val onRequestMsLoginUi: () -> Unit,
    private val onRequestDownloadGameUi: () -> Unit = {}
) {
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<VnUiState> = _state.asStateFlow()

    private var stagedSourceFile: File? = null
    private var activeGameInstaller: GameInstaller? = null

    private fun openCreateVersionModal() {
        val cached = MinecraftVersions.allVersions.value
        val releases = cached.filter { it.type == MinecraftVersion.Type.Release }.map { it.version.id }
        val allIds = cached.map { it.version.id }
        val defaultVer = releases.firstOrNull() ?: "1.21.4"

        _state.update {
            it.copy(
                createVersionModal = CreateVersionModalUi(
                    isLoadingVersions = releases.isEmpty(),
                    releaseVersions = releases,
                    allVersions = allIds,
                    selectedVersion = defaultVer
                )
            )
        }

        if (releases.isEmpty()) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    MinecraftVersions.refreshVersions(false)
                }
                val fetched = MinecraftVersions.allVersions.value
                val rel = fetched.filter { it.type == MinecraftVersion.Type.Release }.map { it.version.id }
                val all = fetched.map { it.version.id }
                val first = rel.firstOrNull() ?: "1.21.4"
                _state.update { st ->
                    val m = st.createVersionModal ?: return@update st
                    st.copy(
                        createVersionModal = m.copy(
                            isLoadingVersions = false,
                            releaseVersions = rel,
                            allVersions = all,
                            selectedVersion = if (m.selectedVersion in all) m.selectedVersion else first,
                            errorMessage = if (all.isEmpty()) "Không tải được danh sách phiên bản. Kiểm tra lại mạng." else null
                        )
                    )
                }
            }
        }
    }

    private fun confirmCreateVersionInstall() {
        val modal = _state.value.createVersionModal ?: return
        if (modal.isInstalling) return
        val mcVer = modal.selectedVersion.trim()
        if (mcVer.isEmpty()) return

        val rawName = modal.customName.trim().ifBlank {
            if (modal.selectedLoader == ModLoaderType.VANILLA) "Minecraft $mcVer"
            else "Minecraft $mcVer (${modal.selectedLoader.displayName})"
        }
        val safeName = rawName.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "Minecraft $mcVer" }

        _state.update { st ->
            st.copy(
                createVersionModal = modal.copy(
                    isInstalling = true,
                    installStatus = "Đang tìm bộ nạp ${modal.selectedLoader.displayName} cho $mcVer...",
                    errorMessage = null
                )
            )
        }

        scope.launch(Dispatchers.IO) {
            try {
                val fabricVer = if (modal.selectedLoader == ModLoaderType.FABRIC) {
                    FabricVersions.fetchFabricLoaderList(mcVer)?.firstOrNull()
                        ?: throw IllegalStateException("Không tìm thấy bản Fabric cho $mcVer")
                } else null

                val forgeVer = if (modal.selectedLoader == ModLoaderType.FORGE) {
                    ForgeVersions.fetchForgeList(mcVer)?.firstOrNull()
                        ?: throw IllegalStateException("Không tìm thấy bản Forge cho $mcVer")
                } else null

                val neoforgeVer = if (modal.selectedLoader == ModLoaderType.NEOFORGE) {
                    NeoForgeVersions.fetchNeoForgeList(gameVersion = mcVer)?.firstOrNull()
                        ?: throw IllegalStateException("Không tìm thấy bản NeoForge cho $mcVer")
                } else null

                val info = GameDownloadInfo(
                    gameVersion = mcVer,
                    customVersionName = safeName,
                    fabric = fabricVer,
                    forge = forgeVer,
                    neoforge = neoforgeVer
                )

                _state.update { st ->
                    st.copy(
                        createVersionModal = st.createVersionModal?.copy(
                            installStatus = "Đang tải & cài đặt $safeName..."
                        )
                    )
                }

                withContext(Dispatchers.Main) {
                    val installer = GameInstaller(context, info, scope)
                    activeGameInstaller = installer
                    installer.installGame(
                        onInstalled = { installedVer ->
                            activeGameInstaller = null
                            VersionsManager.refresh("[VnCreateVersion] onInstalled", installedVer)
                            appendLog("Đã tải & cài đặt xong phiên bản $installedVer")
                            _state.update { st ->
                                st.copy(
                                    selectedInstanceId = installedVer,
                                    createVersionModal = null
                                )
                            }
                        },
                        onError = { err ->
                            activeGameInstaller = null
                            appendLog("Lỗi cài $safeName: ${err.message}")
                            _state.update { st ->
                                st.copy(
                                    createVersionModal = st.createVersionModal?.copy(
                                        isInstalling = false,
                                        installStatus = null,
                                        errorMessage = "Lỗi tải game: ${err.message ?: err.javaClass.simpleName}"
                                    )
                                )
                            }
                        },
                        onGameAlreadyInstalled = {
                            activeGameInstaller = null
                            _state.update { st ->
                                st.copy(
                                    createVersionModal = st.createVersionModal?.copy(
                                        isInstalling = false,
                                        installStatus = null,
                                        errorMessage = "Tên phiên bản \"$safeName\" đã tồn tại, hãy đặt tên khác."
                                    )
                                )
                            }
                        }
                    )
                }
            } catch (e: Exception) {
                appendLog("Lỗi chuẩn bị tải $safeName: ${e.message}")
                _state.update { st ->
                    st.copy(
                        createVersionModal = st.createVersionModal?.copy(
                            isInstalling = false,
                            installStatus = null,
                            errorMessage = e.message ?: "Lỗi không xác định"
                        )
                    )
                }
            }
        }
    }

    private fun initialState(): VnUiState {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(2048L)
        val recRam = runCatching { VnCoreNative.nativeRecommendRamMb(totalMb) }.getOrDefault(2048)
        val ver = "2.0.0"
        val resRatio = runCatching { RendererSettings.resolutionRatio.getValue() }.getOrDefault(100).coerceIn(50, 100)
        val savedJvmArgs = runCatching { GameSettings.jvmArgs.getValue() }
            .getOrDefault("")
            .ifBlank { "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions" }
        return VnUiState(
            language = VnLanguage.VI,
            ramMb = recRam,
            minRamMb = 512,
            maxRamMb = (totalMb / 2).toInt().coerceAtLeast(2048),
            resolutionPercent = resRatio,
            jvmArgs = savedJvmArgs,
            appVersion = ver
        )
    }

    private fun rendererIdFor(type: RendererType): String = when (type) {
        RendererType.HOLY_GL4ES -> "8b52d82d-8f6d-4d3a-a767-dc93f8b72fc7"
        RendererType.MOBILE_GLUES -> "acaf8100-bbaf-4d68-b30d-38bf42fcd640"
        RendererType.ZINK -> "0fa435e2-46df-45c9-906c-b29606aaef00"
    }

    fun startObserving() {
        if (RendererSettings.renderer.getValue().isBlank()) {
            RendererSettings.renderer.save(rendererIdFor(_state.value.renderer))
        }
        checkForAppUpdate(manual = false)
        scope.launch {
            AccountsManager.accountsFlow.collect { list ->
                val activeId = AccountsManager.currentAccountFlow.value?.uniqueUUID
                list.forEach { acc ->
                    if (acc.accountType == null && acc.accessToken == "0") {
                        acc.accountType = ZalithAccountType.LOCAL.tag
                        AccountsManager.suspendSaveAccount(acc)
                    }
                }
                val mapped = list.map { acc ->
                    AccountItem(
                        id = acc.uniqueUUID,
                        username = acc.username,
                        type = when {
                            acc.isLocalAccount() || acc.accessToken == "0" -> AccountType.OFFLINE
                            acc.isAuthServerAccount() || !acc.otherBaseUrl.isNullOrBlank() -> AccountType.ELY_BY
                            else -> AccountType.MICROSOFT
                        },
                        uuid = acc.profileId,
                        isActive = acc.uniqueUUID == activeId
                    )
                }
                _state.update { it.copy(accounts = mapped, activeAccountId = activeId) }
            }
        }
        scope.launch {
            AccountsManager.currentAccountFlow.collect { cur ->
                _state.update { st ->
                    val cid = cur?.uniqueUUID
                    st.copy(
                        activeAccountId = cid,
                        accounts = st.accounts.map { it.copy(isActive = it.id == cid) }
                    )
                }
            }
        }
        scope.launch {
            VersionsManager.versions.collect { list ->
                val curName = VersionsManager.currentVersion.value?.getVersionName()
                val mapped = list.map { v ->
                    val name = v.getVersionName()
                    InstanceItem(
                        id = name,
                        name = name,
                        mcVersion = v.getVersionInfo()?.minecraftVersion ?: "1.21",
                        loader = ModLoaderType.VANILLA
                    )
                }
                _state.update { st ->
                    st.copy(
                        instances = mapped,
                        selectedInstanceId = curName ?: mapped.firstOrNull()?.id
                    )
                }
                refreshInstalledContent()
            }
        }
        scope.launch {
            ControlManager.dataList.collect { list ->
                val curFile = ControlManager.selectedLayout.value?.file?.name
                val mapped = list.map { c ->
                    ControlLayoutItem(
                        id = c.file.name,
                        name = c.controlLayout.info.name.toString().ifBlank { c.file.name },
                        filePath = c.file.absolutePath,
                        isSelected = c.file.name == curFile
                    )
                }
                _state.update { it.copy(controlLayouts = mapped, selectedControlLayoutId = curFile) }
            }
        }
        refreshServers(fetchRemote = true, ping = false)
    }

    private fun refreshServers(fetchRemote: Boolean, ping: Boolean) {
        _state.update { it.copy(isLoadingServers = true) }
        scope.launch(Dispatchers.IO) {
            val list = VnFeaturedServersClient.loadAllServers(context, fetchRemote = fetchRemote)
            _state.update { it.copy(servers = list, isLoadingServers = false) }
            if (ping) {
                list.forEach { srv ->
                    val ms = VnFeaturedServersClient.pingServerMs(srv.ip)
                    if (ms != null) {
                        _state.update { cur ->
                            cur.copy(servers = cur.servers.map { if (it.ip == srv.ip) it.copy(pingMs = ms) else it })
                        }
                    }
                }
            }
        }
    }

    private fun performContentSearch() {
        val st = _state.value
        val selectedVer = st.instances.find { it.id == st.selectedInstanceId }?.mcVersion
        _state.update { it.copy(isSearchingContent = true) }
        scope.launch(Dispatchers.IO) {
            val res = VnContentCatalogClient.search(
                query = st.contentSearchQuery,
                source = st.contentSource,
                kind = st.contentKind,
                mcVersion = selectedVer
            )
            res.onSuccess { items ->
                appendLog("Tìm thấy ${items.size} kết quả từ ${st.contentSource.name}.")
                _state.update { it.copy(isSearchingContent = false, contentResults = items) }
            }.onFailure { err ->
                appendLog("Lỗi tìm kiếm ${st.contentSource.name}: ${err.message}")
                _state.update { it.copy(isSearchingContent = false) }
            }
        }
    }

    fun handlePickedModpackUri(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            appendLog("Đang đọc gói modpack từ SAF...")
            val copied = SafImportHelper.copyUriToPrivateCache(context, uri)
            copied.onSuccess { file ->
                stagedSourceFile = file
                val jsonStr = VnCoreNative.nativeInspectModpackJson(file.absolutePath, -1)
                val obj = JSONObject(jsonStr)
                if (!obj.optBoolean("ok", false)) {
                    val err = obj.optString("error", "Không thể đọc tệp modpack.")
                    appendLog("Lỗi đọc modpack: $err")
                    _state.update {
                        it.copy(
                            launchStatus = LaunchStatusUi(
                                phase = LaunchPhase.ERROR,
                                errorText = err
                            )
                        )
                    }
                    return@onSuccess
                }
                val fmt = when (obj.optString("format")) {
                    "mrpack" -> ModpackFormat.MODRINTH_MRPACK
                    "curseforge" -> ModpackFormat.CURSEFORGE_ZIP
                    else -> ModpackFormat.CUSTOM_ZIP
                }
                val ldr = when (obj.optString("loader")) {
                    "fabric" -> ModLoaderType.FABRIC
                    "neoforge" -> ModLoaderType.NEOFORGE
                    "forge" -> ModLoaderType.FORGE
                    "quilt" -> ModLoaderType.QUILT
                    else -> ModLoaderType.VANILLA
                }
                val warnArr = obj.optJSONArray("warnings") ?: JSONArray()
                val warnings = (0 until warnArr.length()).mapNotNull { warnArr.optString(it) }
                val packName = obj.optString("pack_name", file.nameWithoutExtension)
                val preview = ModpackPreviewUi(
                    sessionId = System.currentTimeMillis().toString(),
                    sourceFileName = file.name,
                    format = fmt,
                    packName = packName,
                    packVersion = obj.optString("version_id").takeIf { it.isNotBlank() },
                    mcVersion = obj.optString("mc_version").takeIf { it.isNotBlank() },
                    loader = if (obj.isNull("loader")) null else ldr,
                    modCount = obj.optInt("mod_count", 0),
                    requiredSpaceMb = (obj.optLong("required_disk_bytes", 0L) / (1024L * 1024L)).coerceAtLeast(1L),
                    securityWarnings = warnings,
                    requiresManualMcAndLoader = obj.optBoolean("needs_user_mc_loader", false),
                    manualMcVersion = obj.optString("mc_version").ifBlank { "1.21.1" },
                    manualLoader = ldr,
                    targetInstanceName = packName,
                    createNewInstance = true
                )
                _state.update { it.copy(modpackPreview = preview) }
            }.onFailure { err ->
                appendLog("Lỗi SAF: ${err.message}")
            }
        }
    }

    fun handlePickedControlUri(uri: Uri) {
        scope.launch(Dispatchers.IO) {
            val copied = SafImportHelper.copyUriToPrivateCache(context, uri, "vn_ctrl_cache")
            copied.onSuccess { f ->
                appendLog("Đã nhập bố cục điều khiển: ${f.name}")
                ControlManager.refresh()
            }
        }
    }

    private fun refreshInstalledContent() {
        val st = _state.value
        val selId = st.selectedInstanceId ?: return
        val ver = VersionsManager.versions.value.find { it.getVersionName() == selId }
        val gameDir = ver?.getGameDir() ?: File(getVersionsHome(), selId)
        val iconCacheDir = File(context.cacheDir, "vn_mod_icons")
        _state.update { it.copy(isLoadingInstalled = true) }
        scope.launch(Dispatchers.IO) {
            val items = VnContentCatalogClient.scanInstalledContent(gameDir, iconCacheDir)
            val enabledModCount = items.count { it.kind == ContentKind.MOD && it.isEnabled }
            _state.update { cur ->
                cur.copy(
                    installedContent = items,
                    isLoadingInstalled = false,
                    instances = cur.instances.map { inst ->
                        if (inst.id == selId) inst.copy(modCount = enabledModCount) else inst
                    }
                )
            }
        }
    }

    private fun appendLog(line: String) {
        _state.update { st ->
            val next = (st.gameLogs + line).takeLast(300)
            st.copy(gameLogs = next)
        }
    }

    val actions: VnUiActions = VnUiActions(
        onSelectTab = { tab ->
            _state.update { it.copy(currentTab = tab) }
            if (tab == VnTab.CONTENT) {
                refreshInstalledContent()
                if (_state.value.contentResults.isEmpty() && !_state.value.isSearchingContent) {
                    performContentSearch()
                }
            }
        },
        onChangeLanguage = { lang -> _state.update { it.copy(language = lang) } },
        onSelectInstance = { id ->
            VersionsManager.versions.value.find { it.getVersionName() == id }?.let { v ->
                VersionsManager.saveCurrentVersion(v.getVersionName())
            }
            _state.update { it.copy(selectedInstanceId = id) }
            refreshInstalledContent()
        },
        onDeleteInstance = { id ->
            val ver = VersionsManager.versions.value.find { it.getVersionName() == id }
            if (ver != null) {
                scope.launch(Dispatchers.IO) {
                    VersionsManager.deleteVersion(ver)
                    appendLog("Đã xoá phiên bản ${ver.getVersionName()}.")
                }
            }
        },
        onPlayClick = {
            val selId = _state.value.selectedInstanceId
            val ver = VersionsManager.versions.value.find { it.getVersionName() == selId }
                ?: VersionsManager.currentVersion.value
            if (ver == null) {
                appendLog("Chưa có phiên bản game nào -> mở trình tải Minecraft.")
                openCreateVersionModal()
            } else {
                appendLog("Khởi chạy ${ver.getVersionName()} với RAM ${_state.value.ramMb} MB...")
                scope.launch(Dispatchers.IO) {
                    if (_state.value.lockNoBobAndFov) {
                        applyBobAndFovToGameDir(ver.getGameDir(), true)
                    }
                    VnFeaturedServersClient.syncServersDat(context, ver.getGameDir())
                    withContext(Dispatchers.Main) {
                        launchGameViewModel.tryLaunch(ver)
                    }
                }
            }
        },
        onCancelLaunch = {
            _state.update { it.copy(launchStatus = LaunchStatusUi(phase = LaunchPhase.IDLE)) }
        },
        onChangeRamMb = { ram ->
            GameSettings.ramAllocation.save(ram)
            _state.update { it.copy(ramMb = ram) }
        },
        onSelectRenderer = { rnd ->
            RendererSettings.renderer.save(rendererIdFor(rnd))
            _state.update { it.copy(renderer = rnd) }
        },
        onChangeResolutionPercent = { pct ->
            val clamped = pct.coerceIn(50, 100)
            RendererSettings.resolutionRatio.save(clamped)
            _state.update { it.copy(resolutionPercent = clamped) }
        },
        onOptimizeLowEndDevice = {
            _state.update { it.copy(isApplyingOptimize = true, optimizeStatusMessage = "Đang tối ưu cấu hình...") }
            scope.launch(Dispatchers.IO) {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val memInfo = ActivityManager.MemoryInfo()
                am?.getMemoryInfo(memInfo)
                val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(2048L)
                val optRam = when {
                    totalMb <= 4600L -> 1280
                    totalMb <= 6600L -> 1536
                    else -> 2048
                }.coerceIn(_state.value.minRamMb, _state.value.maxRamMb)

                GameSettings.ramAllocation.save(optRam)
                RendererSettings.resolutionRatio.save(75)

                val selId = _state.value.selectedInstanceId
                val ver = VersionsManager.versions.value.find { it.getVersionName() == selId }
                    ?: VersionsManager.currentVersion.value
                val gameDir = ver?.getGameDir()
                if (gameDir != null) {
                    applyFastOptionsTxt(gameDir)
                }
                appendLog("Đã tối ưu máy yếu: RAM=$optRam MB, Render Scale=75%, options.txt=Fast (6 chunks).")
                _state.update {
                    it.copy(
                        ramMb = optRam,
                        resolutionPercent = 75,
                        isApplyingOptimize = false,
                        optimizeStatusMessage = "✅ Đã tối ưu: RAM $optRam MB • Độ phân giải 75% • Đồ họa mượt (6 chunks)"
                    )
                }
            }
        },
        onContentQueryChange = { q -> _state.update { it.copy(contentSearchQuery = q) } },
        onContentSourceChange = { s ->
            _state.update { it.copy(contentSource = s) }
            performContentSearch()
        },
        onContentKindChange = { k ->
            _state.update { it.copy(contentKind = k) }
            performContentSearch()
        },
        onSearchContent = { performContentSearch() },
        onRefreshInstalledContent = { refreshInstalledContent() },
        onToggleInstalledContent = { item ->
            scope.launch(Dispatchers.IO) {
                VnContentCatalogClient.toggleInstalledItem(item)
                    .onSuccess {
                        val action = if (item.isEnabled) "Đã tắt" else "Đã bật"
                        appendLog("$action ${item.displayName}")
                        refreshInstalledContent()
                    }
                    .onFailure { err ->
                        appendLog("Lỗi bật/tắt ${item.displayName}: ${err.message}")
                    }
            }
        },
        onDeleteInstalledContent = { item ->
            scope.launch(Dispatchers.IO) {
                VnContentCatalogClient.deleteInstalledItem(item)
                    .onSuccess {
                        appendLog("Đã xoá ${item.displayName}")
                        refreshInstalledContent()
                    }
                    .onFailure { err ->
                        appendLog("Lỗi xoá ${item.displayName}: ${err.message}")
                    }
            }
        },
        onInstallContent = { item ->
            val st = _state.value
            val selectedInst = st.instances.find { it.id == st.selectedInstanceId }
            val ver = VersionsManager.versions.value.find { it.getVersionName() == selectedInst?.id }
            val gameDir = ver?.getGameDir() ?: File(getVersionsHome(), selectedInst?.id ?: "default")
            _state.update { cur ->
                cur.copy(
                    contentResults = cur.contentResults.map {
                        if (it.id == item.id && it.source == item.source) it.copy(isInstalling = true) else it
                    }
                )
            }
            scope.launch(Dispatchers.IO) {
                val res = VnContentCatalogClient.install(
                    item = item,
                    gameDir = gameDir,
                    mcVersion = selectedInst?.mcVersion,
                    loader = selectedInst?.loader
                )
                res.onSuccess { dest ->
                    appendLog("Đã cài ${item.title} -> ${dest.name}")
                    refreshInstalledContent()
                    _state.update { cur ->
                        cur.copy(
                            contentResults = cur.contentResults.map {
                                if (it.id == item.id && it.source == item.source) {
                                    it.copy(isInstalling = false, isInstalled = true)
                                } else it
                            }
                        )
                    }
                }.onFailure { err ->
                    appendLog("Lỗi cài ${item.title}: ${err.message}")
                    _state.update { cur ->
                        cur.copy(
                            contentResults = cur.contentResults.map {
                                if (it.id == item.id && it.source == item.source) it.copy(isInstalling = false) else it
                            }
                        )
                    }
                }
            }
        },
        onOpenModpackPicker = { onRequestModpackPicker() },
        onOpenDownloadGame = { openCreateVersionModal() },
        onDismissCreateVersion = {
            if (_state.value.createVersionModal?.isInstalling != true) {
                _state.update { it.copy(createVersionModal = null) }
            }
        },
        onCreateVersionNameChange = { v ->
            _state.update { st -> st.copy(createVersionModal = st.createVersionModal?.copy(customName = v, errorMessage = null)) }
        },
        onCreateVersionSearchChange = { q ->
            _state.update { st -> st.copy(createVersionModal = st.createVersionModal?.copy(searchQuery = q)) }
        },
        onCreateVersionSelectMc = { mc ->
            _state.update { st -> st.copy(createVersionModal = st.createVersionModal?.copy(selectedVersion = mc, errorMessage = null)) }
        },
        onCreateVersionToggleSnapshots = { show ->
            _state.update { st -> st.copy(createVersionModal = st.createVersionModal?.copy(showSnapshots = show)) }
        },
        onCreateVersionSelectLoader = { ldr ->
            _state.update { st -> st.copy(createVersionModal = st.createVersionModal?.copy(selectedLoader = ldr, errorMessage = null)) }
        },
        onConfirmCreateVersion = { confirmCreateVersionInstall() },
        onCancelCreateVersionInstall = {
            activeGameInstaller?.cancelInstall()
            activeGameInstaller = null
            _state.update { st ->
                st.copy(createVersionModal = st.createVersionModal?.copy(isInstalling = false, installStatus = null))
            }
        },
        onRefreshServers = { refreshServers(fetchRemote = true, ping = true) },
        onNewServerNameChange = { n -> _state.update { it.copy(newServerName = n) } },
        onNewServerIpChange = { ip -> _state.update { it.copy(newServerIp = ip) } },
        onAddUserServer = {
            val st = _state.value
            val ip = st.newServerIp.trim()
            if (ip.isNotEmpty()) {
                scope.launch(Dispatchers.IO) {
                    VnFeaturedServersClient.addUserServer(context, st.newServerName, ip)
                    val list = VnFeaturedServersClient.loadAllServers(context, fetchRemote = false)
                    _state.update { it.copy(servers = list, newServerName = "", newServerIp = "") }
                }
            }
        },
        onDeleteUserServer = { ip ->
            scope.launch(Dispatchers.IO) {
                VnFeaturedServersClient.deleteUserServer(context, ip)
                val list = VnFeaturedServersClient.loadAllServers(context, fetchRemote = false)
                _state.update { it.copy(servers = list) }
            }
        },
        onJoinServer = { srv ->
            val selId = _state.value.selectedInstanceId
            val ver = VersionsManager.versions.value.find { it.getVersionName() == selId }
                ?: VersionsManager.currentVersion.value
            if (ver == null) {
                openCreateVersionModal()
            } else {
                appendLog("Đồng bộ servers.dat & khởi chạy ${ver.getVersionName()} (Server: ${srv.ip})...")
                scope.launch(Dispatchers.IO) {
                    if (_state.value.lockNoBobAndFov) {
                        applyBobAndFovToGameDir(ver.getGameDir(), true)
                    }
                    VnFeaturedServersClient.syncServersDat(context, ver.getGameDir())
                    withContext(Dispatchers.Main) {
                        launchGameViewModel.tryLaunch(ver)
                    }
                }
            }
        },
        onSelectModpackCandidate = { candId ->
            val idx = candId.toIntOrNull() ?: 0
            val src = stagedSourceFile
            if (src != null) {
                scope.launch(Dispatchers.IO) {
                    val jsonStr = VnCoreNative.nativeInspectModpackJson(src.absolutePath, idx)
                    appendLog("Đã chọn gói #$idx ($jsonStr)")
                }
            }
        },
        onModpackManualMcChange = { mc ->
            _state.update { st ->
                st.copy(modpackPreview = st.modpackPreview?.copy(manualMcVersion = mc))
            }
        },
        onModpackManualLoaderChange = { ldr ->
            _state.update { st ->
                st.copy(modpackPreview = st.modpackPreview?.copy(manualLoader = ldr))
            }
        },
        onModpackTargetNameChange = { name ->
            _state.update { st ->
                st.copy(modpackPreview = st.modpackPreview?.copy(targetInstanceName = name))
            }
        },
        onModpackCreateNewInstanceChange = { createNew ->
            _state.update { st ->
                st.copy(modpackPreview = st.modpackPreview?.copy(createNewInstance = createNew))
            }
        },
        onOpenMissingCfModPage = { mod ->
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mod.downloadPageUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        },
        onPickManualCfModFile = { mod -> appendLog("Chọn tệp thủ công cho ${mod.name}...") },
        onConfirmModpackImport = {
            val prev = _state.value.modpackPreview
            val src = stagedSourceFile
            if (prev != null && src != null) {
                _state.update {
                    it.copy(
                        modpackPreview = prev.copy(isImporting = true, importProgress = 0.2f, importStatusText = "Đang nhập modpack...")
                    )
                }
                scope.launch(Dispatchers.IO) {
                    val targetName = prev.targetInstanceName.trim().ifBlank { prev.packName }
                    val targetDir = File(getVersionsHome(), targetName)
                    val resJson = VnCoreNative.nativeImportModpackJson(
                        src.absolutePath,
                        targetDir.absolutePath,
                        targetName,
                        prev.manualMcVersion,
                        prev.manualLoader.id,
                        0,
                        0
                    )
                    val res = JSONObject(resJson)
                    if (res.optBoolean("ok", false)) {
                        appendLog("✓ Đã nhập xong modpack '$targetName' (${res.optInt("file_count")} tệp).")
                        VersionsManager.refresh("vn_modpack_import", targetName)
                        _state.update { it.copy(modpackPreview = null) }
                    } else {
                        val err = res.optString("error", "Lỗi nhập modpack")
                        val missingArr = res.optJSONArray("missing")
                        val missingList = mutableListOf<MissingCfModUi>()
                        if (missingArr != null) {
                            for (i in 0 until missingArr.length()) {
                                val m = missingArr.getJSONObject(i)
                                missingList += MissingCfModUi(
                                    projectId = m.optLong("project_id").toString(),
                                    fileId = m.optLong("file_id").toString(),
                                    name = m.optString("mod_name"),
                                    fileName = m.optString("file_name"),
                                    downloadPageUrl = m.optString("official_url")
                                )
                            }
                        }
                        appendLog("❌ $err")
                        _state.update { st ->
                            st.copy(
                                modpackPreview = st.modpackPreview?.copy(
                                    isImporting = false,
                                    errorMessage = err,
                                    missingCfMods = missingList
                                )
                            )
                        }
                    }
                }
            }
        },
        onCancelModpackImport = {
            _state.update { it.copy(modpackPreview = null) }
        },
        onCleanupModpackTemp = {
            stagedSourceFile?.delete()
            stagedSourceFile = null
            _state.update { it.copy(modpackPreview = null) }
            appendLog("Đã dọn tệp tạm modpack.")
        },
        onSelectAccount = { id ->
            AccountsManager.accountsFlow.value.find { it.uniqueUUID == id }?.let {
                AccountsManager.setCurrentAccount(it)
            }
        },
        onCreateOfflineAccount = { username ->
            val trimmed = username.trim()
            if (trimmed.matches(Regex("[A-Za-z0-9_]{3,16}"))) {
                scope.launch(Dispatchers.IO) {
                    val v3Uuid = VnCoreNative.offlineUuid(trimmed)
                    val acc = Account(
                        username = trimmed,
                        profileId = v3Uuid,
                        accessToken = "0",
                        accountType = ZalithAccountType.LOCAL.tag
                    )
                    AccountsManager.suspendSaveAccount(acc)
                    withContext(Dispatchers.Main) {
                        AccountsManager.setCurrentAccount(acc)
                    }
                    appendLog("Đã tạo tài khoản Offline '$trimmed' (UUID v3: $v3Uuid).")
                }
            }
        },
        onDeleteAccount = { id ->
            AccountsManager.accountsFlow.value.find { it.uniqueUUID == id }?.let {
                AccountsManager.deleteAccount(it)
            }
        },
        onStartMicrosoftLogin = { onRequestMsLoginUi() },
        onLoginElyBy = { email, password ->
            val trimmedEmail = email.trim()
            if (trimmedEmail.isEmpty() || password.isEmpty()) {
                _state.update { it.copy(elyByError = "Vui lòng nhập đầy đủ Email/Tên và Mật khẩu Ely.by.") }
            } else {
                _state.update { it.copy(isElyByLoggingIn = true, elyByError = null) }
                AuthServerHelper(
                    baseUrl = "https://authserver.ely.by/api/authlib-injector",
                    serverName = "Ely.by",
                    email = trimmedEmail,
                    password = password,
                    onSuccess = { account, _ ->
                        runCatching { account.downloadYggdrasil() }
                        AccountsManager.suspendSaveAccount(account)
                        AccountsManager.setCurrentAccount(account)
                        appendLog("Đã đăng nhập Ely.by: ${account.username}")
                        _state.update { it.copy(isElyByLoggingIn = false, elyByError = null) }
                    },
                    onFailed = { err ->
                        val msg = err.message ?: "Đăng nhập Ely.by thất bại."
                        appendLog("Lỗi đăng nhập Ely.by: $msg")
                        _state.update { it.copy(isElyByLoggingIn = false, elyByError = msg) }
                    },
                    onFinally = {
                        _state.update { it.copy(isElyByLoggingIn = false) }
                    }
                ).createNewAccount(context) { profiles, select ->
                    profiles.firstOrNull()?.let(select)
                }
            }
        },
        onOpenMicrosoftVerificationUrl = { url ->
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        },
        onCancelMicrosoftLogin = {
            _state.update { st -> st.copy(microsoftAuth = st.microsoftAuth.copy(isInProgress = false)) }
        },
        onSelectControlLayout = { id ->
            ControlManager.dataList.value.find { it.file.name == id }?.let {
                ControlManager.selectControl(it)
            }
        },
        onImportControlLayout = { onRequestControlPicker() },
        onChangeJvmArgs = { args ->
            GameSettings.jvmArgs.save(args)
            _state.update { it.copy(jvmArgs = args) }
        },
        onClearLogs = { _state.update { it.copy(gameLogs = emptyList()) } },
        onCopyLogs = { appendLog("Đã sao chép log.") },
        onCheckUpdate = { checkForAppUpdate(manual = true) },
        onDownloadAndInstallUpdate = { downloadAndInstallUpdate() },
        onToggleLockNoBobAndFov = { enabled ->
            _state.update { it.copy(lockNoBobAndFov = enabled) }
            val selId = _state.value.selectedInstanceId
            val ver = VersionsManager.versions.value.find { it.getVersionName() == selId }
                ?: VersionsManager.currentVersion.value
            val gameDir = ver?.getGameDir()
            if (gameDir != null) {
                scope.launch(Dispatchers.IO) {
                    applyBobAndFovToGameDir(gameDir, enabled)
                }
            }
        }
    )

    private fun checkForAppUpdate(manual: Boolean) {
        if (_state.value.updateStatus.isChecking || _state.value.updateStatus.isDownloading) return
        _state.update {
            it.copy(
                updateStatus = it.updateStatus.copy(
                    isChecking = true,
                    statusMessage = if (manual) "Đang kiểm tra bản cập nhật..." else it.updateStatus.statusMessage
                )
            )
        }
        scope.launch(Dispatchers.IO) {
            val currentVer = _state.value.appVersion
            VnMobileUpdater.fetchLatestRelease().onSuccess { rel ->
                val newer = rel.apkUrl != null && VnMobileUpdater.isNewerVersion(rel.version, currentVer)
                _state.update { st ->
                    st.copy(
                        updateStatus = UpdateStatusUi(
                            isChecking = false,
                            hasUpdate = newer,
                            latestVersion = rel.version,
                            releaseNotes = rel.notes,
                            apkUrl = rel.apkUrl.orEmpty(),
                            statusMessage = when {
                                newer -> "Có bản mới v${rel.version}!"
                                manual -> "Bạn đang dùng bản mới nhất (v$currentVer)."
                                else -> null
                            }
                        )
                    )
                }
            }.onFailure { err ->
                _state.update { st ->
                    st.copy(
                        updateStatus = st.updateStatus.copy(
                            isChecking = false,
                            statusMessage = if (manual) "Không kiểm tra được cập nhật: ${err.message}" else null
                        )
                    )
                }
            }
        }
    }

    private fun downloadAndInstallUpdate() {
        val up = _state.value.updateStatus
        if (up.isDownloading || up.apkUrl.isBlank()) return
        _state.update {
            it.copy(
                updateStatus = up.copy(
                    isDownloading = true,
                    downloadProgress = 0f,
                    statusMessage = "Đang tải bản cập nhật v${up.latestVersion}..."
                )
            )
        }
        scope.launch(Dispatchers.IO) {
            VnMobileUpdater.downloadApk(context, up.apkUrl, up.latestVersion) { p ->
                _state.update { st ->
                    st.copy(updateStatus = st.updateStatus.copy(downloadProgress = p))
                }
            }.onSuccess { apkFile ->
                _state.update { st ->
                    st.copy(
                        updateStatus = st.updateStatus.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            statusMessage = "Đang mở trình cài đặt..."
                        )
                    )
                }
                withContext(Dispatchers.Main) {
                    VnMobileUpdater.installApk(context, apkFile).onFailure { e ->
                        _state.update { st ->
                            st.copy(updateStatus = st.updateStatus.copy(statusMessage = "Lỗi mở cài đặt: ${e.message}"))
                        }
                    }
                }
            }.onFailure { err ->
                _state.update { st ->
                    st.copy(
                        updateStatus = st.updateStatus.copy(
                            isDownloading = false,
                            statusMessage = "Tải cập nhật thất bại: ${err.message}"
                        )
                    )
                }
            }
        }
    }

    private fun applyBobAndFovToGameDir(gameDir: File, disableBobAndFov: Boolean) {
        runCatching {
            gameDir.mkdirs()
            val optFile = File(gameDir, "options.txt")
            val map = linkedMapOf<String, String>()
            if (optFile.isFile) {
                optFile.readLines().forEach { line ->
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                    }
                }
            }
            if (disableBobAndFov) {
                map["bobView"] = "false"
                map["fovEffectScale"] = "0.0"
                map["screenEffectScale"] = "0.0"
            } else {
                map["bobView"] = "true"
                map["fovEffectScale"] = "1.0"
                map["screenEffectScale"] = "1.0"
            }
            optFile.writeText(map.entries.joinToString("\n") { "${it.key}:${it.value}" } + "\n")
        }
    }

    private fun applyFastOptionsTxt(gameDir: File) {
        runCatching {
            gameDir.mkdirs()
            val optFile = File(gameDir, "options.txt")
            val map = linkedMapOf<String, String>()
            if (optFile.isFile) {
                optFile.readLines().forEach { line ->
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                    }
                }
            }
            map["renderDistance"] = "6"
            map["simulationDistance"] = "5"
            map["graphicsMode"] = "0"
            map["particles"] = "2"
            map["renderClouds"] = "false"
            map["entityShadows"] = "false"
            map["enableVsync"] = "false"
            map["maxFps"] = "260"
            map["biomeBlendRadius"] = "0"
            map["ao"] = "0"
            map["bobView"] = "false"
            map["fovEffectScale"] = "0.0"
            map["screenEffectScale"] = "0.0"
            optFile.writeText(map.entries.joinToString("\n") { "${it.key}:${it.value}" } + "\n")
        }
    }
}
