use std::collections::{HashMap, HashSet};
use std::fs;
use std::io::Read;
use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::{Arc, Mutex};

use reqwest::blocking::Client;
use serde::{Deserialize, Serialize};

use crate::config::ModLoader;
use crate::curseforge::{self, CfResolvedFileInfo, CURSEFORGE_API_BASE};
use crate::modrinth::{
    self, ensure_no_symlink_under_root, format_mib, sanitize_mrpack_rel_path, set_status,
    stream_zip_entry_to_file, ContentKind, ModpackLockInfo, MrpackOverrideBudget,
    MAX_MRPACK_ENTRIES, MRPACK_STREAM_BUF_BYTES,
};
use crate::mojang::{download_file_verified, verify_file_sha1};

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub enum ModpackFormat {
    ModrinthMrpack,
    CurseForgeZip,
    CustomZip,
}

impl ModpackFormat {
    pub fn label(&self) -> &'static str {
        match self {
            ModpackFormat::ModrinthMrpack => "Modrinth (.mrpack)",
            ModpackFormat::CurseForgeZip => "CurseForge (manifest.json)",
            ModpackFormat::CustomZip => crate::ui::tr("ZIP tự gom", "Custom ZIP"),
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub enum CustomEntryKind {
    AllowedContent,
    OptionsTxt,
    WorldSave,
    DangerousExecutable,
    RuntimeOrAccount,
    Unknown,
}

#[derive(Debug, Clone)]
pub struct CustomZipEntry {
    pub archive_name: String,
    pub rel_path: PathBuf,
    pub rel_display: String,
    pub size: u64,
    pub kind: CustomEntryKind,
}

#[derive(Debug, Clone)]
pub struct OptionalPackFile {
    pub id: String,
    pub label: String,
    pub project_id: Option<u64>,
    pub file_id: Option<u64>,
    pub default_enabled: bool,
}

#[derive(Debug, Clone)]
pub struct JarMetaHint {
    pub file_name: String,
    pub loader: Option<ModLoader>,
    pub mc_versions: Vec<String>,
}

#[derive(Debug, Clone)]
pub struct ModpackCandidate {
    pub format: ModpackFormat,
    pub root_prefix: String,
    pub label: String,
}

#[derive(Debug, Clone)]
pub struct ModpackPreview {
    pub source_path: PathBuf,
    pub format: ModpackFormat,
    pub root_prefix: String,
    pub pack_name: String,
    pub version_id: String,
    pub mc_version: Option<String>,
    pub loader: Option<ModLoader>,
    pub loader_version: Option<String>,
    pub loader_supported: bool,
    pub unsupported_loader_reason: Option<String>,
    pub needs_user_mc_loader: bool,
    pub mod_count: usize,
    pub download_file_count: usize,
    pub override_file_count: usize,
    pub declared_download_bytes: u64,
    pub declared_override_bytes: u64,
    pub required_disk_bytes: u64,
    pub optional_files: Vec<OptionalPackFile>,
    pub custom_entries: Vec<CustomZipEntry>,
    pub jar_hints: Vec<JarMetaHint>,
    pub candidates: Vec<ModpackCandidate>,
    pub warnings: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct MissingCurseForgeFile {
    pub project_id: u64,
    pub file_id: u64,
    pub mod_name: String,
    pub file_name: String,
    pub official_url: String,
    pub expected_size: u64,
    pub expected_sha1: Option<String>,
    pub reason: String,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub enum ModpackImportPhase {
    Importing,
    MissingFiles,
    Cancelled,
    Failed,
    Ready,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PendingImportRecord {
    pub task_id: String,
    pub source_path: String,
    pub format: ModpackFormat,
    pub instance_name: String,
    pub target_game_dir: String,
    pub stage_dir: String,
    pub mc_version: String,
    pub loader: ModLoader,
    pub loader_version: Option<String>,
    pub phase: ModpackImportPhase,
    pub message: String,
    pub missing_cf_files: Vec<MissingCurseForgeFile>,
    pub updated_at_epoch: u64,
}

#[derive(Debug, Clone)]
pub struct ModpackImportOptions {
    pub source_path: PathBuf,
    pub candidate_index: usize,
    pub instance_name: String,
    pub target_instance_id: Option<String>,
    pub target_game_dir: PathBuf,
    pub mc_version: String,
    pub loader: ModLoader,
    pub loader_version: Option<String>,
    pub selected_optional_ids: HashSet<String>,
    pub include_options_txt: bool,
    pub include_saves: bool,
    pub include_unknown_entries: bool,
    pub manual_cf_files: HashMap<(u64, u64), PathBuf>,
    pub budget: MrpackOverrideBudget,
    pub cf_api_base: Option<String>,
    pub cf_api_key: Option<String>,
    pub existing_stage_dir: Option<PathBuf>,
}

#[derive(Debug, Clone)]
pub struct ModpackImportOutcome {
    pub format: ModpackFormat,
    pub pack_name: String,
    pub version_id: String,
    pub mc_version: String,
    pub loader: ModLoader,
    pub loader_version: Option<String>,
    pub file_count: usize,
    pub diagnostic_notes: Vec<String>,
    pub warnings: Vec<String>,
}

#[derive(Debug)]
pub enum ModpackImportError {
    MissingCurseForgeFiles {
        stage_dir: PathBuf,
        missing: Vec<MissingCurseForgeFile>,
        summary: String,
    },
    Cancelled {
        stage_dir: Option<PathBuf>,
        message: String,
    },
    Failed {
        stage_dir: Option<PathBuf>,
        message: String,
    },
}

impl ModpackImportError {
    pub fn message(&self) -> &str {
        match self {
            ModpackImportError::MissingCurseForgeFiles { summary, .. } => summary,
            ModpackImportError::Cancelled { message, .. } => message,
            ModpackImportError::Failed { message, .. } => message,
        }
    }
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase")]
struct CfManifest {
    #[serde(default)]
    manifest_type: String,
    #[serde(default)]
    manifest_version: u32,
    #[serde(default)]
    name: String,
    #[serde(default)]
    version: String,
    minecraft: CfManifestMinecraft,
    #[serde(default)]
    files: Vec<CfManifestFile>,
    #[serde(default)]
    overrides: String,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase")]
struct CfManifestMinecraft {
    #[serde(default)]
    version: String,
    #[serde(default)]
    mod_loaders: Vec<CfManifestLoader>,
}

#[derive(Debug, Deserialize)]
struct CfManifestLoader {
    #[serde(default)]
    id: String,
    #[serde(default)]
    primary: bool,
}

#[derive(Debug, Deserialize)]
#[serde(rename_all = "camelCase")]
struct CfManifestFile {
    #[serde(rename = "projectID")]
    project_id: u64,
    #[serde(rename = "fileID")]
    file_id: u64,
    #[serde(default = "default_true")]
    required: bool,
}

fn default_true() -> bool {
    true
}

#[derive(Debug, Deserialize)]
struct MrpackLiteIndex {
    #[serde(rename = "formatVersion")]
    format_version: Option<u32>,
    game: Option<String>,
    #[serde(rename = "versionId", default)]
    version_id: String,
    #[serde(default)]
    name: String,
    #[serde(default)]
    dependencies: HashMap<String, String>,
    #[serde(default)]
    files: Vec<MrpackLiteFile>,
}

#[derive(Debug, Deserialize)]
struct MrpackLiteFile {
    path: String,
    #[serde(rename = "fileSize")]
    file_size: Option<u64>,
    env: Option<MrpackLiteEnv>,
}

#[derive(Debug, Deserialize)]
struct MrpackLiteEnv {
    client: Option<String>,
}

fn now_epoch_secs() -> u64 {
    std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_secs())
        .unwrap_or(0)
}

fn is_dangerous_ext(low: &str) -> bool {
    [".exe", ".bat", ".cmd", ".ps1", ".vbs", ".msi", ".sh", ".scr", ".com"]
        .iter()
        .any(|ext| low.ends_with(ext))
}

fn classify_custom_entry(rel_str: &str) -> CustomEntryKind {
    let low = rel_str.to_ascii_lowercase();
    let first = low.split('/').next().unwrap_or("");
    let file_name = low.rsplit('/').next().unwrap_or("");

    if is_dangerous_ext(&low) {
        return CustomEntryKind::DangerousExecutable;
    }
    if matches!(
        first,
        "runtime" | "jre" | "logs" | "crash-reports" | ".mixin.out" | "natives" | ".cache"
    ) || matches!(
        file_name,
        "accounts.json"
            | "launcher_accounts.json"
            | "vn_launcher_config.json"
            | "launcher_profiles.json"
            | "usercache.json"
    ) || file_name.contains("token")
    {
        return CustomEntryKind::RuntimeOrAccount;
    }
    if low == "options.txt" {
        return CustomEntryKind::OptionsTxt;
    }
    if first == "saves" {
        return CustomEntryKind::WorldSave;
    }
    if matches!(
        first,
        "mods"
            | "config"
            | "defaultconfigs"
            | "resourcepacks"
            | "shaderpacks"
            | "scripts"
            | "kubejs"
            | "datapacks"
            | "patchouli_books"
            | "openloader"
            | "global_packs"
            | "schematics"
            | "emotes"
            | "flan"
    ) || low == "servers.dat"
    {
        return CustomEntryKind::AllowedContent;
    }
    CustomEntryKind::Unknown
}

fn validate_archive_paths_and_detect_wrapper<R: Read + std::io::Seek>(
    archive: &mut zip::ZipArchive<R>,
) -> Result<(Vec<(usize, String, PathBuf, u64, bool)>, String), String> {
    if archive.len() > MAX_MRPACK_ENTRIES {
        return Err(format!(
            "Modpack vượt quá giới hạn an toàn ({} > {} mục trong archive).",
            archive.len(),
            MAX_MRPACK_ENTRIES
        ));
    }

    let mut raw_entries: Vec<(usize, String, PathBuf, u64, bool)> = Vec::new();
    let mut seen_case_insensitive: HashSet<String> = HashSet::new();
    let mut top_dirs: HashSet<String> = HashSet::new();
    let mut has_root_file = false;

    for i in 0..archive.len() {
        let entry = archive
            .by_index(i)
            .map_err(|e| format!("Lỗi đọc mục ZIP trong archive: {}", e))?;
        let name = entry.name().replace('\\', "/");
        let is_dir = entry.is_dir() || name.ends_with('/');
        let trimmed = name.trim_matches('/');
        if trimmed.is_empty() {
            continue;
        }
        let rel = sanitize_mrpack_rel_path(trimmed)?;
        let low_key = rel.to_string_lossy().replace('\\', "/").to_ascii_lowercase();
        if !is_dir && !seen_case_insensitive.insert(low_key.clone()) {
            return Err(format!(
                "Phát hiện đường dẫn trùng lặp hoặc xung đột chữ hoa/thường trên Windows: '{}'",
                name
            ));
        }

        let mut parts = trimmed.split('/');
        if let Some(first) = parts.next() {
            if parts.next().is_some() || is_dir {
                top_dirs.insert(first.to_string());
            } else {
                has_root_file = true;
            }
        }
        raw_entries.push((i, name, rel, entry.size(), is_dir));
    }

    let wrapper = if !has_root_file && top_dirs.len() == 1 {
        let only = top_dirs.into_iter().next().unwrap_or_default();
        format!("{}/", only)
    } else {
        String::new()
    };

    Ok((raw_entries, wrapper))
}

fn parse_cf_loader_id(id: &str) -> Result<(ModLoader, Option<String>), String> {
    let low = id.trim().to_ascii_lowercase();
    if let Some(v) = low.strip_prefix("fabric-") {
        return Ok((ModLoader::Fabric, Some(v.to_string())));
    }
    if let Some(v) = low.strip_prefix("neoforge-") {
        return Ok((ModLoader::NeoForge, Some(v.to_string())));
    }
    if let Some(v) = low.strip_prefix("forge-") {
        return Ok((ModLoader::Forge, Some(v.to_string())));
    }
    if low.starts_with("quilt-") {
        return Err(format!(
            "Modpack CurseForge này dùng Quilt Loader ('{}') — hiện chưa được launcher hỗ trợ.",
            id
        ));
    }
    if low.is_empty() || low == "vanilla" {
        return Ok((ModLoader::Vanilla, None));
    }
    Err(format!(
        "Modpack CurseForge dùng loader chưa hỗ trợ: '{}'.",
        id
    ))
}

fn extract_jar_hint_from_bytes(file_name: &str, bytes: &[u8]) -> Option<JarMetaHint> {
    let cur = std::io::Cursor::new(bytes);
    let mut jar = zip::ZipArchive::new(cur).ok()?;
    if let Ok(mut f) = jar.by_name("fabric.mod.json") {
        let mut s = String::new();
        if f.read_to_string(&mut s).is_ok() {
            if let Ok(v) = serde_json::from_str::<serde_json::Value>(&s) {
                let mut mcs = Vec::new();
                if let Some(mc) = v
                    .get("depends")
                    .and_then(|d| d.get("minecraft"))
                    .and_then(|x| x.as_str())
                {
                    mcs.push(mc.to_string());
                }
                return Some(JarMetaHint {
                    file_name: file_name.to_string(),
                    loader: Some(ModLoader::Fabric),
                    mc_versions: mcs,
                });
            }
        }
    }
    if jar.by_name("META-INF/neoforge.mods.toml").is_ok() {
        return Some(JarMetaHint {
            file_name: file_name.to_string(),
            loader: Some(ModLoader::NeoForge),
            mc_versions: Vec::new(),
        });
    }
    if jar.by_name("META-INF/mods.toml").is_ok() {
        return Some(JarMetaHint {
            file_name: file_name.to_string(),
            loader: Some(ModLoader::Forge),
            mc_versions: Vec::new(),
        });
    }
    None
}

pub fn inspect_modpack_archive(
    path: &Path,
    chosen_candidate: Option<usize>,
    budget: MrpackOverrideBudget,
) -> Result<ModpackPreview, String> {
    if path.is_dir() {
        return Err("Đây là thư mục thường — vui lòng chọn tệp nén .mrpack hoặc .zip.".to_string());
    }
    let f = fs::File::open(path).map_err(|e| format!("Không mở được tệp modpack: {}", e))?;
    let mut archive = zip::ZipArchive::new(f)
        .map_err(|_| format!("Tệp '{}' không phải tệp ZIP / .mrpack hợp lệ.", path.display()))?;

    let (raw_entries, wrapper) = validate_archive_paths_and_detect_wrapper(&mut archive)?;

    // Detect all metadata candidates (root or single wrapper, or nested sub-packs)
    let mut candidates: Vec<ModpackCandidate> = Vec::new();
    for (_idx, raw_name, _rel, _sz, is_dir) in &raw_entries {
        if *is_dir {
            continue;
        }
        let stripped = if !wrapper.is_empty() {
            raw_name.strip_prefix(&wrapper).unwrap_or(raw_name.as_str())
        } else {
            raw_name.as_str()
        };
        if stripped == "modrinth.index.json" {
            candidates.push(ModpackCandidate {
                format: ModpackFormat::ModrinthMrpack,
                root_prefix: wrapper.clone(),
                label: format!("Modrinth ({})", raw_name),
            });
        } else if stripped == "manifest.json" {
            candidates.push(ModpackCandidate {
                format: ModpackFormat::CurseForgeZip,
                root_prefix: wrapper.clone(),
                label: format!("CurseForge ({})", raw_name),
            });
        } else if raw_name.ends_with("/modrinth.index.json") {
            let pref = raw_name.trim_end_matches("modrinth.index.json").to_string();
            candidates.push(ModpackCandidate {
                format: ModpackFormat::ModrinthMrpack,
                root_prefix: pref,
                label: format!("Modrinth ({})", raw_name),
            });
        } else if raw_name.ends_with("/manifest.json") {
            let pref = raw_name.trim_end_matches("manifest.json").to_string();
            candidates.push(ModpackCandidate {
                format: ModpackFormat::CurseForgeZip,
                root_prefix: pref,
                label: format!("CurseForge ({})", raw_name),
            });
        }
    }

    let selected_candidate = if candidates.is_empty() {
        ModpackCandidate {
            format: ModpackFormat::CustomZip,
            root_prefix: wrapper.clone(),
            label: "ZIP tự gom".to_string(),
        }
    } else if let Some(idx) = chosen_candidate {
        candidates
            .get(idx)
            .cloned()
            .ok_or_else(|| "Lựa chọn gói trong archive không hợp lệ.".to_string())?
    } else {
        candidates[0].clone()
    };

    let stem = path
        .file_stem()
        .and_then(|s| s.to_str())
        .unwrap_or("Modpack")
        .to_string();

    match selected_candidate.format {
        ModpackFormat::ModrinthMrpack => {
            let idx_name = format!("{}modrinth.index.json", selected_candidate.root_prefix);
            let mut raw = String::new();
            archive
                .by_name(&idx_name)
                .map_err(|_| format!("Không tìm thấy '{}'", idx_name))?
                .read_to_string(&mut raw)
                .map_err(|e| e.to_string())?;
            let index: MrpackLiteIndex =
                serde_json::from_str(&raw).map_err(|e| format!("Lỗi đọc modrinth.index.json: {}", e))?;
            if let Some(fv) = index.format_version {
                if fv != 1 {
                    return Err(format!("Phiên bản định dạng .mrpack ({}) chưa được hỗ trợ.", fv));
                }
            }
            if let Some(ref g) = index.game {
                if g != "minecraft" {
                    return Err(format!("Modpack dành cho '{}' không phải Minecraft.", g));
                }
            }
            let mc_version = index
                .dependencies
                .get("minecraft")
                .map(|s| s.trim().to_string())
                .filter(|s| !s.is_empty())
                .ok_or_else(|| "modrinth.index.json thiếu phiên bản minecraft.".to_string())?;

            let (loader, loader_version, loader_supported, unsupported_reason) =
                if let Some(v) = index.dependencies.get("fabric-loader") {
                    (Some(ModLoader::Fabric), Some(v.clone()), true, None)
                } else if let Some(v) = index.dependencies.get("neoforge") {
                    (Some(ModLoader::NeoForge), Some(v.clone()), true, None)
                } else if let Some(v) = index.dependencies.get("forge") {
                    (Some(ModLoader::Forge), Some(v.clone()), true, None)
                } else if index.dependencies.contains_key("quilt-loader") {
                    (
                        None,
                        None,
                        false,
                        Some("Modpack dùng Quilt Loader — hiện chưa được launcher hỗ trợ.".to_string()),
                    )
                } else {
                    (Some(ModLoader::Vanilla), None, true, None)
                };

            let mut dl_bytes = 0u64;
            let mut dl_count = 0usize;
            let mut mod_count = 0usize;
            let mut optional_files = Vec::new();
            for mf in &index.files {
                let client_env = mf.env.as_ref().and_then(|e| e.client.as_deref());
                if client_env == Some("unsupported") {
                    continue;
                }
                dl_count += 1;
                if mf.path.starts_with("mods/") {
                    mod_count += 1;
                }
                if let Some(sz) = mf.file_size {
                    dl_bytes = dl_bytes
                        .checked_add(sz)
                        .ok_or_else(|| "Tràn kích thước tải modpack.".to_string())?;
                }
                if client_env == Some("optional") {
                    optional_files.push(OptionalPackFile {
                        id: mf.path.clone(),
                        label: mf.path.clone(),
                        project_id: None,
                        file_id: None,
                        default_enabled: true,
                    });
                }
            }

            let ov_prefix = format!("{}overrides/", selected_candidate.root_prefix);
            let cov_prefix = format!("{}client-overrides/", selected_candidate.root_prefix);
            let mut ov_bytes = 0u64;
            let mut ov_count = 0usize;
            for (_idx, name, _rel, sz, is_dir) in &raw_entries {
                if *is_dir {
                    continue;
                }
                if name.starts_with(&ov_prefix) || name.starts_with(&cov_prefix) {
                    ov_count += 1;
                    ov_bytes = ov_bytes
                        .checked_add(*sz)
                        .ok_or_else(|| "Tràn kích thước overrides.".to_string())?;
                }
            }
            let required_disk_bytes = dl_bytes
                .checked_add(ov_bytes)
                .and_then(|v| v.checked_add(budget.free_disk_margin_bytes))
                .ok_or_else(|| "Tràn tổng dung lượng yêu cầu.".to_string())?;

            let mut warnings = Vec::new();
            if candidates.len() > 1 {
                warnings.push(format!(
                    "Phát hiện {} gói/metadata khác nhau trong cùng file ZIP — hãy chọn đúng gói cần nhập.",
                    candidates.len()
                ));
            }

            Ok(ModpackPreview {
                source_path: path.to_path_buf(),
                format: ModpackFormat::ModrinthMrpack,
                root_prefix: selected_candidate.root_prefix,
                pack_name: if index.name.trim().is_empty() { stem } else { index.name },
                version_id: index.version_id,
                mc_version: Some(mc_version),
                loader,
                loader_version,
                loader_supported,
                unsupported_loader_reason: unsupported_reason,
                needs_user_mc_loader: false,
                mod_count,
                download_file_count: dl_count,
                override_file_count: ov_count,
                declared_download_bytes: dl_bytes,
                declared_override_bytes: ov_bytes,
                required_disk_bytes,
                optional_files,
                custom_entries: Vec::new(),
                jar_hints: Vec::new(),
                candidates,
                warnings,
            })
        }
        ModpackFormat::CurseForgeZip => {
            let man_name = format!("{}manifest.json", selected_candidate.root_prefix);
            let mut raw = String::new();
            archive
                .by_name(&man_name)
                .map_err(|_| format!("Không tìm thấy '{}'", man_name))?
                .read_to_string(&mut raw)
                .map_err(|e| e.to_string())?;
            let manifest: CfManifest =
                serde_json::from_str(&raw).map_err(|e| format!("Lỗi đọc manifest.json: {}", e))?;
            if !manifest.manifest_type.trim().is_empty()
                && manifest.manifest_type != "minecraftModpack"
            {
                return Err(format!(
                    "manifestType '{}' không phải minecraftModpack.",
                    manifest.manifest_type
                ));
            }
            if manifest.manifest_version != 1 {
                return Err(format!(
                    "manifestVersion ({}) chưa được hỗ trợ (chỉ hỗ trợ v1).",
                    manifest.manifest_version
                ));
            }
            let mc_ver = manifest.minecraft.version.trim().to_string();
            if mc_ver.is_empty() {
                return Err("manifest.json thiếu minecraft.version.".to_string());
            }

            let primary_loader = manifest
                .minecraft
                .mod_loaders
                .iter()
                .find(|l| l.primary)
                .or_else(|| manifest.minecraft.mod_loaders.first());
            let (loader, loader_version, loader_supported, unsupported_reason) =
                if let Some(ldr) = primary_loader {
                    match parse_cf_loader_id(&ldr.id) {
                        Ok((l, v)) => (Some(l), v, true, None),
                        Err(reason) => (None, None, false, Some(reason)),
                    }
                } else {
                    (Some(ModLoader::Vanilla), None, true, None)
                };

            let ov_folder = if manifest.overrides.trim().is_empty() {
                "overrides".to_string()
            } else {
                manifest
                    .overrides
                    .trim()
                    .trim_matches(|c| c == '/' || c == '\\')
                    .to_string()
            };
            let ov_prefix = format!("{}{}/", selected_candidate.root_prefix, ov_folder);

            let mut ov_bytes = 0u64;
            let mut ov_count = 0usize;
            for (_idx, name, _rel, sz, is_dir) in &raw_entries {
                if *is_dir {
                    continue;
                }
                if name.starts_with(&ov_prefix) {
                    ov_count += 1;
                    ov_bytes = ov_bytes
                        .checked_add(*sz)
                        .ok_or_else(|| "Tràn kích thước overrides.".to_string())?;
                }
            }

            let mut optional_files = Vec::new();
            for cf in &manifest.files {
                if !cf.required {
                    optional_files.push(OptionalPackFile {
                        id: format!("{}:{}", cf.project_id, cf.file_id),
                        label: format!("CurseForge #{} (file #{})", cf.project_id, cf.file_id),
                        project_id: Some(cf.project_id),
                        file_id: Some(cf.file_id),
                        default_enabled: false,
                    });
                }
            }

            let required_disk_bytes = ov_bytes
                .checked_add(budget.free_disk_margin_bytes)
                .ok_or_else(|| "Tràn tổng dung lượng yêu cầu.".to_string())?;

            let mut warnings = Vec::new();
            if candidates.len() > 1 {
                warnings.push(format!(
                    "Phát hiện {} gói/metadata khác nhau trong cùng file ZIP — hãy chọn đúng gói cần nhập.",
                    candidates.len()
                ));
            }

            Ok(ModpackPreview {
                source_path: path.to_path_buf(),
                format: ModpackFormat::CurseForgeZip,
                root_prefix: selected_candidate.root_prefix,
                pack_name: if manifest.name.trim().is_empty() {
                    stem
                } else {
                    manifest.name
                },
                version_id: manifest.version,
                mc_version: Some(mc_ver),
                loader,
                loader_version,
                loader_supported,
                unsupported_loader_reason: unsupported_reason,
                needs_user_mc_loader: false,
                mod_count: manifest.files.len(),
                download_file_count: manifest.files.len(),
                override_file_count: ov_count,
                declared_download_bytes: 0,
                declared_override_bytes: ov_bytes,
                required_disk_bytes,
                optional_files,
                custom_entries: Vec::new(),
                jar_hints: Vec::new(),
                candidates,
                warnings,
            })
        }
        ModpackFormat::CustomZip => {
            let mut custom_entries = Vec::new();
            let mut total_allowed_bytes = 0u64;
            let mut mod_count = 0usize;
            let mut jar_hints = Vec::new();
            let mut detected_loaders: Vec<ModLoader> = Vec::new();
            let mut jar_probe_count = 0usize;

            for (idx, name, _rel, sz, is_dir) in &raw_entries {
                if *is_dir {
                    continue;
                }
                let rel_raw = if !selected_candidate.root_prefix.is_empty() {
                    name.strip_prefix(&selected_candidate.root_prefix)
                        .unwrap_or(name.as_str())
                } else {
                    name.as_str()
                };
                if rel_raw.is_empty() {
                    continue;
                }
                let rel_path = sanitize_mrpack_rel_path(rel_raw)?;
                let rel_display = rel_path.to_string_lossy().replace('\\', "/");
                let kind = classify_custom_entry(&rel_display);
                if kind == CustomEntryKind::AllowedContent {
                    total_allowed_bytes = total_allowed_bytes
                        .checked_add(*sz)
                        .ok_or_else(|| "Tràn kích thước ZIP tự gom.".to_string())?;
                    if rel_display.to_ascii_lowercase().starts_with("mods/")
                        && rel_display.to_ascii_lowercase().ends_with(".jar")
                    {
                        mod_count += 1;
                        if jar_probe_count < 40 && *sz <= 4 * 1024 * 1024 {
                            jar_probe_count += 1;
                            if let Ok(mut entry) = archive.by_index(*idx) {
                                let mut buf = Vec::with_capacity((*sz as usize).min(4 * 1024 * 1024));
                                if entry.read_to_end(&mut buf).is_ok() {
                                    if let Some(hint) = extract_jar_hint_from_bytes(&rel_display, &buf) {
                                        if let Some(l) = hint.loader {
                                            if !detected_loaders.contains(&l) {
                                                detected_loaders.push(l);
                                            }
                                        }
                                        jar_hints.push(hint);
                                    }
                                }
                            }
                        }
                    }
                }
                custom_entries.push(CustomZipEntry {
                    archive_name: name.clone(),
                    rel_path,
                    rel_display,
                    size: *sz,
                    kind,
                });
            }

            let has_recognized = custom_entries
                .iter()
                .any(|e| matches!(e.kind, CustomEntryKind::AllowedContent | CustomEntryKind::OptionsTxt));
            if !has_recognized {
                return Err(
                    "File ZIP không chứa cấu trúc modpack hợp lệ (thiếu modrinth.index.json, manifest.json hoặc mods/config/resourcepacks/shaderpacks)."
                        .to_string(),
                );
            }

            let inferred_loader = if detected_loaders.len() == 1 {
                detected_loaders.into_iter().next()
            } else {
                None
            };
            let mut warnings = Vec::new();
            if detected_loaders_conflict(&jar_hints) {
                warnings.push("Các mod .jar trong ZIP gợi ý nhiều loader khác nhau — vui lòng tự chọn đúng Minecraft & Loader.".to_string());
            }
            let dangerous_count = custom_entries
                .iter()
                .filter(|e| e.kind == CustomEntryKind::DangerousExecutable)
                .count();
            if dangerous_count > 0 {
                warnings.push(format!(
                    "Phát hiện {} file thực thi/script (.exe/.bat/.ps1/...) sẽ bị CHẶN không giải nén.",
                    dangerous_count
                ));
            }
            let unknown_count = custom_entries
                .iter()
                .filter(|e| e.kind == CustomEntryKind::Unknown)
                .count();
            if unknown_count > 0 {
                warnings.push(format!(
                    "Có {} file/thư mục chưa nhận diện — sẽ bỏ qua trừ khi bạn chọn nhập thêm.",
                    unknown_count
                ));
            }

            let required_disk_bytes = total_allowed_bytes
                .checked_add(budget.free_disk_margin_bytes)
                .ok_or_else(|| "Tràn tổng dung lượng yêu cầu.".to_string())?;

            Ok(ModpackPreview {
                source_path: path.to_path_buf(),
                format: ModpackFormat::CustomZip,
                root_prefix: selected_candidate.root_prefix,
                pack_name: stem,
                version_id: "custom".to_string(),
                mc_version: None,
                loader: inferred_loader,
                loader_version: None,
                loader_supported: true,
                unsupported_loader_reason: None,
                needs_user_mc_loader: true,
                mod_count,
                download_file_count: 0,
                override_file_count: custom_entries
                    .iter()
                    .filter(|e| e.kind == CustomEntryKind::AllowedContent)
                    .count(),
                declared_download_bytes: 0,
                declared_override_bytes: total_allowed_bytes,
                required_disk_bytes,
                optional_files: Vec::new(),
                custom_entries,
                jar_hints,
                candidates,
                warnings,
            })
        }
    }
}

fn detected_loaders_conflict(hints: &[JarMetaHint]) -> bool {
    let mut seen: Vec<ModLoader> = Vec::new();
    for h in hints {
        if let Some(l) = h.loader {
            if !seen.contains(&l) {
                seen.push(l);
            }
        }
    }
    seen.len() > 1
}

fn collect_post_import_diagnostic_notes(game_dir: &Path, loader: ModLoader) -> Vec<String> {
    let items = modrinth::list_installed(ContentKind::Mod, game_dir);
    let mut notes = Vec::new();
    for item in items {
        if !item.enabled {
            continue;
        }
        if let Some(ref lh) = item.loader_hint {
            if !lh.eq_ignore_ascii_case(loader.label())
                && !lh.eq_ignore_ascii_case(loader.modrinth_slug())
            {
                notes.push(format!(
                    "Mod '{}' khai báo loader ({}) khác với {} (không tự xóa).",
                    item.name,
                    lh,
                    loader.label()
                ));
            }
        }
    }
    notes
}

pub fn pending_imports_path(data_dir: &Path) -> PathBuf {
    data_dir.join(".vn_pending_imports.json")
}

pub fn load_pending_imports(data_dir: &Path) -> Vec<PendingImportRecord> {
    let p = pending_imports_path(data_dir);
    let Ok(raw) = fs::read_to_string(p) else {
        return Vec::new();
    };
    serde_json::from_str(&raw).unwrap_or_default()
}

pub fn save_pending_imports(data_dir: &Path, list: &[PendingImportRecord]) {
    let p = pending_imports_path(data_dir);
    if list.is_empty() {
        let _ = fs::remove_file(p);
        return;
    }
    if let Ok(json) = serde_json::to_string_pretty(list) {
        let _ = fs::write(p, json);
    }
}

pub fn upsert_pending_import(data_dir: &Path, rec: PendingImportRecord) {
    let mut list = load_pending_imports(data_dir);
    list.retain(|x| x.task_id != rec.task_id);
    list.push(rec);
    save_pending_imports(data_dir, &list);
}

pub fn remove_pending_import(data_dir: &Path, task_id: &str) {
    let mut list = load_pending_imports(data_dir);
    list.retain(|x| x.task_id != task_id);
    save_pending_imports(data_dir, &list);
}

pub fn cleanup_pending_import_stage(data_dir: &Path, rec: &PendingImportRecord) {
    let stage = PathBuf::from(&rec.stage_dir);
    if stage.exists() {
        let _ = fs::remove_dir_all(&stage);
    }
    remove_pending_import(data_dir, &rec.task_id);
}

pub fn execute_modpack_import(
    client: &Client,
    opts: &ModpackImportOptions,
    status: &Arc<Mutex<String>>,
    cancel: Option<&Arc<AtomicBool>>,
    disk_free_fn: &dyn Fn(&Path) -> Option<u64>,
) -> Result<ModpackImportOutcome, ModpackImportError> {
    let preview = inspect_modpack_archive(&opts.source_path, Some(opts.candidate_index), opts.budget)
        .map_err(|m| ModpackImportError::Failed {
            stage_dir: None,
            message: m,
        })?;

    if !preview.loader_supported {
        return Err(ModpackImportError::Failed {
            stage_dir: None,
            message: preview
                .unsupported_loader_reason
                .unwrap_or_else(|| "Loader của modpack chưa được hỗ trợ.".to_string()),
        });
    }

    match preview.format {
        ModpackFormat::ModrinthMrpack => {
            if preview.root_prefix.is_empty() {
                let res = modrinth::install_mrpack_file_v2_with_budget(
                    client,
                    &opts.source_path,
                    &opts.target_game_dir,
                    status,
                    opts.budget,
                    cancel.map(|c| c.as_ref()),
                    disk_free_fn,
                )
                .map_err(|msg| {
                    if msg.contains("hủy") || msg.contains("cancelled") {
                        ModpackImportError::Cancelled {
                            stage_dir: None,
                            message: msg,
                        }
                    } else {
                        ModpackImportError::Failed {
                            stage_dir: None,
                            message: msg,
                        }
                    }
                })?;
                let diag = collect_post_import_diagnostic_notes(&opts.target_game_dir, res.loader);
                Ok(ModpackImportOutcome {
                    format: ModpackFormat::ModrinthMrpack,
                    pack_name: res.pack_name,
                    version_id: res.version_id,
                    mc_version: res.mc_version,
                    loader: res.loader,
                    loader_version: res.loader_version,
                    file_count: res.file_count,
                    diagnostic_notes: diag,
                    warnings: preview.warnings,
                })
            } else {
                // Single-wrapper .mrpack: extract inner .mrpack structure? Or stream wrapped modrinth.index.json
                Err(ModpackImportError::Failed {
                    stage_dir: None,
                    message: "Tệp .mrpack phải đặt modrinth.index.json ở gốc archive.".to_string(),
                })
            }
        }
        ModpackFormat::CurseForgeZip => {
            execute_curseforge_zip_import(client, opts, &preview, status, cancel, disk_free_fn)
        }
        ModpackFormat::CustomZip => {
            execute_custom_zip_import(opts, &preview, status, cancel, disk_free_fn)
        }
    }
}

fn prepare_stage_dir(opts: &ModpackImportOptions) -> Result<PathBuf, ModpackImportError> {
    if let Some(ref existing) = opts.existing_stage_dir {
        fs::create_dir_all(existing).map_err(|e| ModpackImportError::Failed {
            stage_dir: None,
            message: format!("Không mở được vùng tạm '{}': {}", existing.display(), e),
        })?;
        return Ok(existing.clone());
    }
    let parent = opts.target_game_dir.parent().unwrap_or(&opts.target_game_dir);
    let epoch_ms = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_millis())
        .unwrap_or(0);
    let stage = parent.join(format!(".vn_pack_stage_{}_{}", std::process::id(), epoch_ms));
    fs::create_dir_all(&stage).map_err(|e| ModpackImportError::Failed {
        stage_dir: None,
        message: format!("Không tạo được vùng tạm modpack: {}", e),
    })?;
    Ok(stage)
}

fn commit_stage_to_game_dir(stage_dir: &Path, game_dir: &Path, rels: &[PathBuf]) -> Result<(), String> {
    fs::create_dir_all(game_dir).map_err(|e| format!("Không tạo được thư mục instance: {}", e))?;
    for rel in rels {
        let src = stage_dir.join(rel);
        let dest = game_dir.join(rel);
        if let Some(parent) = dest.parent() {
            fs::create_dir_all(parent).map_err(|e| e.to_string())?;
        }
        fs::copy(&src, &dest).map_err(|e| format!("Lỗi chép '{}': {}", rel.display(), e))?;
    }
    Ok(())
}

fn execute_curseforge_zip_import(
    client: &Client,
    opts: &ModpackImportOptions,
    preview: &ModpackPreview,
    status: &Arc<Mutex<String>>,
    cancel: Option<&Arc<AtomicBool>>,
    disk_free_fn: &dyn Fn(&Path) -> Option<u64>,
) -> Result<ModpackImportOutcome, ModpackImportError> {
    let f = fs::File::open(&opts.source_path).map_err(|e| ModpackImportError::Failed {
        stage_dir: None,
        message: format!("Không mở được CurseForge ZIP: {}", e),
    })?;
    let mut archive = zip::ZipArchive::new(f).map_err(|e| ModpackImportError::Failed {
        stage_dir: None,
        message: format!("File CurseForge ZIP bị hỏng: {}", e),
    })?;

    let man_name = format!("{}manifest.json", preview.root_prefix);
    let mut raw = String::new();
    archive
        .by_name(&man_name)
        .map_err(|e| ModpackImportError::Failed {
            stage_dir: None,
            message: format!("Thiếu manifest.json: {}", e),
        })?
        .read_to_string(&mut raw)
        .map_err(|e| ModpackImportError::Failed {
            stage_dir: None,
            message: e.to_string(),
        })?;
    let manifest: CfManifest = serde_json::from_str(&raw).map_err(|e| ModpackImportError::Failed {
        stage_dir: None,
        message: format!("Lỗi đọc manifest.json: {}", e),
    })?;

    let mc_version = preview
        .mc_version
        .clone()
        .unwrap_or_else(|| opts.mc_version.clone());
    let loader = preview.loader.unwrap_or(opts.loader);
    let loader_version = preview.loader_version.clone().or_else(|| opts.loader_version.clone());

    let api_base = opts
        .cf_api_base
        .as_deref()
        .unwrap_or(CURSEFORGE_API_BASE);
    let api_key = opts
        .cf_api_key
        .clone()
        .unwrap_or_else(curseforge::resolve_curseforge_api_key);

    let stage_parent = opts.target_game_dir.parent().unwrap_or(&opts.target_game_dir);
    if let Some(avail) = disk_free_fn(stage_parent) {
        if avail < preview.required_disk_bytes {
            return Err(ModpackImportError::Failed {
                stage_dir: None,
                message: format!(
                    "Không đủ dung lượng đĩa trống: cần tối thiểu {}, khả dụng {}.",
                    format_mib(preview.required_disk_bytes),
                    format_mib(avail)
                ),
            });
        }
    }

    let stage_dir = prepare_stage_dir(opts)?;
    let selected_files: Vec<&CfManifestFile> = manifest
        .files
        .iter()
        .filter(|cf| {
            cf.required
                || opts
                    .selected_optional_ids
                    .contains(&format!("{}:{}", cf.project_id, cf.file_id))
        })
        .collect();

    let total_cf = selected_files.len();
    let mut commit_rels: Vec<PathBuf> = Vec::new();
    let mut missing: Vec<MissingCurseForgeFile> = Vec::new();

    for (idx, cf) in selected_files.iter().enumerate() {
        if cancel.is_some_and(|c| c.load(Ordering::Relaxed)) {
            return Err(ModpackImportError::Cancelled {
                stage_dir: Some(stage_dir),
                message: "Đã hủy nhập CurseForge modpack theo yêu cầu.".to_string(),
            });
        }
        set_status(
            status,
            &format!(
                "⬇ Đang kiểm tra & tải mod CurseForge ({}/{})...",
                idx + 1,
                total_cf
            ),
        );

        let info_res = curseforge::fetch_curseforge_manifest_file_with_base(
            client,
            api_base,
            &api_key,
            cf.project_id,
            cf.file_id,
            cancel,
        );

        let info: CfResolvedFileInfo = match info_res {
            Ok(i) => i,
            Err(err_msg) => {
                if err_msg.contains("huỷ") || err_msg.contains("hủy") {
                    return Err(ModpackImportError::Cancelled {
                        stage_dir: Some(stage_dir),
                        message: err_msg,
                    });
                }
                if let Some(manual_src) = opts.manual_cf_files.get(&(cf.project_id, cf.file_id)) {
                    let fname = manual_src
                        .file_name()
                        .and_then(|n| n.to_str())
                        .unwrap_or("manual.jar");
                    let rel = PathBuf::from("mods").join(fname);
                    let dest = stage_dir.join(&rel);
                    if let Some(p) = dest.parent() {
                        let _ = fs::create_dir_all(p);
                    }
                    if fs::copy(manual_src, &dest).is_ok() {
                        commit_rels.push(rel);
                        continue;
                    }
                }
                missing.push(MissingCurseForgeFile {
                    project_id: cf.project_id,
                    file_id: cf.file_id,
                    mod_name: format!("CurseForge #{}", cf.project_id),
                    file_name: format!("cf-{}-{}.jar", cf.project_id, cf.file_id),
                    official_url: format!(
                        "https://www.curseforge.com/projects/{}/files/{}",
                        cf.project_id, cf.file_id
                    ),
                    expected_size: 0,
                    expected_sha1: None,
                    reason: err_msg,
                });
                continue;
            }
        };

        let safe_fname = sanitize_mrpack_rel_path(&format!("mods/{}", info.file_name))
            .map_err(|e| ModpackImportError::Failed {
                stage_dir: Some(stage_dir.clone()),
                message: e,
            })?;
        let staged_mod = stage_dir.join(&safe_fname);

        // Reuse already-staged verified file on resume
        if staged_mod.exists() {
            let size_ok = info.file_length == 0
                || fs::metadata(&staged_mod)
                    .map(|m| m.len() == info.file_length)
                    .unwrap_or(false);
            let hash_ok = info
                .sha1
                .as_deref()
                .map(|s| verify_file_sha1(&staged_mod, Some(s)))
                .unwrap_or(true);
            if size_ok && hash_ok {
                commit_rels.push(safe_fname);
                continue;
            }
            let _ = fs::remove_file(&staged_mod);
        }

        // Manual file supplied by user for restricted/missing mod
        if let Some(manual_src) = opts.manual_cf_files.get(&(cf.project_id, cf.file_id)) {
            let len_ok = info.file_length == 0
                || fs::metadata(manual_src)
                    .map(|m| m.len() == info.file_length)
                    .unwrap_or(false);
            let hash_ok = info
                .sha1
                .as_deref()
                .map(|s| verify_file_sha1(manual_src, Some(s)))
                .unwrap_or(true);
            if !len_ok || !hash_ok {
                missing.push(MissingCurseForgeFile {
                    project_id: info.mod_id,
                    file_id: info.file_id,
                    mod_name: info.mod_name,
                    file_name: info.file_name,
                    official_url: info.official_url,
                    expected_size: info.file_length,
                    expected_sha1: info.sha1,
                    reason: "Tệp thủ công không khớp kích thước hoặc mã kiểm tra SHA-1 của CurseForge."
                        .to_string(),
                });
                continue;
            }
            if let Some(p) = staged_mod.parent() {
                let _ = fs::create_dir_all(p);
            }
            fs::copy(manual_src, &staged_mod).map_err(|e| ModpackImportError::Failed {
                stage_dir: Some(stage_dir.clone()),
                message: format!("Không sao chép được tệp thủ công: {}", e),
            })?;
            commit_rels.push(safe_fname);
            continue;
        }

        let Some(ref dl_url) = info.download_url else {
            missing.push(MissingCurseForgeFile {
                project_id: info.mod_id,
                file_id: info.file_id,
                mod_name: info.mod_name,
                file_name: info.file_name,
                official_url: info.official_url,
                expected_size: info.file_length,
                expected_sha1: info.sha1,
                reason: "Tác giả đã tắt tải bên thứ ba qua API CurseForge — cần tải thủ công từ trang chính thức."
                    .to_string(),
            });
            continue;
        };

        if let Some(p) = staged_mod.parent() {
            let _ = fs::create_dir_all(p);
        }
        let dl_ok = download_file_verified(client, dl_url, &staged_mod, info.sha1.as_deref())
            .is_ok()
            && (info.file_length == 0
                || fs::metadata(&staged_mod)
                    .map(|m| m.len() == info.file_length)
                    .unwrap_or(false));
        if !dl_ok {
            let _ = fs::remove_file(&staged_mod);
            missing.push(MissingCurseForgeFile {
                project_id: info.mod_id,
                file_id: info.file_id,
                mod_name: info.mod_name,
                file_name: info.file_name,
                official_url: info.official_url,
                expected_size: info.file_length,
                expected_sha1: info.sha1,
                reason: "Tải xuống thất bại hoặc sai kích thước/SHA-1.".to_string(),
            });
            continue;
        }
        commit_rels.push(safe_fname);
    }

    if !missing.is_empty() {
        let sample = missing
            .iter()
            .take(3)
            .map(|m| format!("{} ({})", m.mod_name, m.file_name))
            .collect::<Vec<_>>()
            .join(", ");
        return Err(ModpackImportError::MissingCurseForgeFiles {
            stage_dir,
            summary: format!(
                "Thiếu {}/{} mod bắt buộc từ CurseForge ({}). Hãy bổ sung tệp thủ công từ trang chính thức rồi bấm Tiếp tục.",
                missing.len(),
                total_cf,
                sample
            ),
            missing,
        });
    }

    // Extract overrides/ in order
    let ov_folder = if manifest.overrides.trim().is_empty() {
        "overrides".to_string()
    } else {
        manifest
            .overrides
            .trim()
            .trim_matches(|c| c == '/' || c == '\\')
            .to_string()
    };
    let ov_prefix = format!("{}{}/", preview.root_prefix, ov_folder);
    set_status(status, &format!("📦 Đang giải nén overrides của {}...", preview.pack_name));

    let mut extracted_ov_bytes: u64 = 0;
    let mut stream_buf = vec![0u8; MRPACK_STREAM_BUF_BYTES];
    for i in 0..archive.len() {
        let mut entry = archive.by_index(i).map_err(|e| ModpackImportError::Failed {
            stage_dir: Some(stage_dir.clone()),
            message: format!("Lỗi đọc ZIP overrides: {}", e),
        })?;
        let name = entry.name().replace('\\', "/");
        let Some(rel_raw) = name.strip_prefix(&ov_prefix) else {
            continue;
        };
        if rel_raw.is_empty() || entry.is_dir() {
            continue;
        }
        let rel = sanitize_mrpack_rel_path(rel_raw).map_err(|m| ModpackImportError::Failed {
            stage_dir: Some(stage_dir.clone()),
            message: m,
        })?;
        ensure_no_symlink_under_root(&stage_dir, &rel).map_err(|m| ModpackImportError::Failed {
            stage_dir: Some(stage_dir.clone()),
            message: m,
        })?;
        let staged_ov = stage_dir.join(&rel);
        stream_zip_entry_to_file(
            &mut entry,
            &name,
            &staged_ov,
            opts.budget,
            &mut extracted_ov_bytes,
            &mut stream_buf,
            cancel.map(|c| c.as_ref()),
        )
        .map_err(|m| {
            if m.contains("hủy") || m.contains("cancelled") {
                ModpackImportError::Cancelled {
                    stage_dir: Some(stage_dir.clone()),
                    message: m,
                }
            } else {
                ModpackImportError::Failed {
                    stage_dir: Some(stage_dir.clone()),
                    message: m,
                }
            }
        })?;
        if !commit_rels.contains(&rel) {
            commit_rels.push(rel);
        }
    }

    commit_stage_to_game_dir(&stage_dir, &opts.target_game_dir, &commit_rels).map_err(|m| {
        ModpackImportError::Failed {
            stage_dir: Some(stage_dir.clone()),
            message: m,
        }
    })?;

    let lock = ModpackLockInfo {
        pack_name: preview.pack_name.clone(),
        version_id: preview.version_id.clone(),
        mc_version: mc_version.clone(),
        loader: loader.modrinth_slug().to_string(),
        loader_version: loader_version.clone(),
        source: "curseforge-zip".to_string(),
        file_count: commit_rels.len(),
        installed_at_epoch: now_epoch_secs(),
    };
    if let Ok(lock_json) = serde_json::to_string_pretty(&lock) {
        let _ = fs::write(opts.target_game_dir.join(".vn_modpack_lock.json"), lock_json);
    }
    let _ = fs::remove_dir_all(&stage_dir);

    let diag = collect_post_import_diagnostic_notes(&opts.target_game_dir, loader);

    Ok(ModpackImportOutcome {
        format: ModpackFormat::CurseForgeZip,
        pack_name: preview.pack_name.clone(),
        version_id: preview.version_id.clone(),
        mc_version,
        loader,
        loader_version,
        file_count: commit_rels.len(),
        diagnostic_notes: diag,
        warnings: preview.warnings.clone(),
    })
}

fn execute_custom_zip_import(
    opts: &ModpackImportOptions,
    preview: &ModpackPreview,
    status: &Arc<Mutex<String>>,
    cancel: Option<&Arc<AtomicBool>>,
    disk_free_fn: &dyn Fn(&Path) -> Option<u64>,
) -> Result<ModpackImportOutcome, ModpackImportError> {
    let stage_parent = opts.target_game_dir.parent().unwrap_or(&opts.target_game_dir);
    if let Some(avail) = disk_free_fn(stage_parent) {
        if avail < preview.required_disk_bytes {
            return Err(ModpackImportError::Failed {
                stage_dir: None,
                message: format!(
                    "Không đủ dung lượng đĩa trống: cần tối thiểu {}, khả dụng {}.",
                    format_mib(preview.required_disk_bytes),
                    format_mib(avail)
                ),
            });
        }
    }

    let f = fs::File::open(&opts.source_path).map_err(|e| ModpackImportError::Failed {
        stage_dir: None,
        message: format!("Không mở được tệp ZIP: {}", e),
    })?;
    let mut archive = zip::ZipArchive::new(f).map_err(|e| ModpackImportError::Failed {
        stage_dir: None,
        message: format!("Tệp ZIP bị hỏng: {}", e),
    })?;

    let approved: HashMap<String, PathBuf> = preview
        .custom_entries
        .iter()
        .filter(|e| match e.kind {
            CustomEntryKind::AllowedContent => true,
            CustomEntryKind::OptionsTxt => opts.include_options_txt,
            CustomEntryKind::WorldSave => opts.include_saves,
            CustomEntryKind::Unknown => opts.include_unknown_entries,
            CustomEntryKind::DangerousExecutable | CustomEntryKind::RuntimeOrAccount => false,
        })
        .map(|e| (e.archive_name.clone(), e.rel_path.clone()))
        .collect();

    if approved.is_empty() {
        return Err(ModpackImportError::Failed {
            stage_dir: None,
            message: "Không có tệp hợp lệ nào được chọn để nhập từ gói ZIP.".to_string(),
        });
    }

    let stage_dir = prepare_stage_dir(opts)?;
    set_status(
        status,
        &format!("📦 Đang giải nén {} tệp từ gói ZIP tự gom...", approved.len()),
    );

    let mut extracted_bytes = 0u64;
    let mut stream_buf = vec![0u8; MRPACK_STREAM_BUF_BYTES];
    let mut commit_rels: Vec<PathBuf> = Vec::new();

    for i in 0..archive.len() {
        let mut entry = archive.by_index(i).map_err(|e| ModpackImportError::Failed {
            stage_dir: Some(stage_dir.clone()),
            message: format!("Lỗi đọc mục ZIP: {}", e),
        })?;
        let name = entry.name().replace('\\', "/");
        let Some(rel) = approved.get(&name) else {
            continue;
        };
        if entry.is_dir() {
            continue;
        }
        ensure_no_symlink_under_root(&stage_dir, rel).map_err(|m| ModpackImportError::Failed {
            stage_dir: Some(stage_dir.clone()),
            message: m,
        })?;
        let staged_dest = stage_dir.join(rel);
        stream_zip_entry_to_file(
            &mut entry,
            &name,
            &staged_dest,
            opts.budget,
            &mut extracted_bytes,
            &mut stream_buf,
            cancel.map(|c| c.as_ref()),
        )
        .map_err(|m| {
            if m.contains("hủy") || m.contains("cancelled") {
                ModpackImportError::Cancelled {
                    stage_dir: Some(stage_dir.clone()),
                    message: m,
                }
            } else {
                ModpackImportError::Failed {
                    stage_dir: Some(stage_dir.clone()),
                    message: m,
                }
            }
        })?;
        if !commit_rels.contains(rel) {
            commit_rels.push(rel.clone());
        }
    }

    commit_stage_to_game_dir(&stage_dir, &opts.target_game_dir, &commit_rels).map_err(|m| {
        ModpackImportError::Failed {
            stage_dir: Some(stage_dir.clone()),
            message: m,
        }
    })?;

    let lock = ModpackLockInfo {
        pack_name: preview.pack_name.clone(),
        version_id: "custom-zip".to_string(),
        mc_version: opts.mc_version.clone(),
        loader: opts.loader.modrinth_slug().to_string(),
        loader_version: opts.loader_version.clone(),
        source: "custom-zip".to_string(),
        file_count: commit_rels.len(),
        installed_at_epoch: now_epoch_secs(),
    };
    if let Ok(lock_json) = serde_json::to_string_pretty(&lock) {
        let _ = fs::write(opts.target_game_dir.join(".vn_modpack_lock.json"), lock_json);
    }
    let _ = fs::remove_dir_all(&stage_dir);

    let diag = collect_post_import_diagnostic_notes(&opts.target_game_dir, opts.loader);

    Ok(ModpackImportOutcome {
        format: ModpackFormat::CustomZip,
        pack_name: preview.pack_name.clone(),
        version_id: "custom-zip".to_string(),
        mc_version: opts.mc_version.clone(),
        loader: opts.loader,
        loader_version: opts.loader_version.clone(),
        file_count: commit_rels.len(),
        diagnostic_notes: diag,
        warnings: preview.warnings.clone(),
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use sha1::{Digest, Sha1};
    use std::io::{Read as _, Write as _};
    use std::net::TcpListener;

    fn make_zip_bytes(entries: &[(&str, &[u8])]) -> Vec<u8> {
        let cur = std::io::Cursor::new(Vec::new());
        let mut zw = zip::ZipWriter::new(cur);
        for (name, data) in entries {
            zw.start_file(*name, zip::write::SimpleFileOptions::default())
                .unwrap();
            zw.write_all(data).unwrap();
        }
        zw.finish().unwrap().into_inner()
    }

    fn sha1_hex(data: &[u8]) -> String {
        let mut h = Sha1::new();
        h.update(data);
        format!("{:x}", h.finalize())
    }

    #[test]
    fn test_detect_wrapper_conflict_and_custom_zip_safety() {
        let base = std::env::temp_dir().join(format!("vn_modpack_det_{}", std::process::id()));
        let _ = fs::remove_dir_all(&base);
        fs::create_dir_all(&base).unwrap();

        // 1. Conflicting metadata in one archive (both modrinth.index.json and manifest.json)
        let conflict_zip = base.join("conflict.zip");
        fs::write(
            &conflict_zip,
            make_zip_bytes(&[
                ("modrinth.index.json", br#"{"formatVersion":1,"game":"minecraft","versionId":"1.0","name":"MR","dependencies":{"minecraft":"1.21.1","fabric-loader":"0.16.0"},"files":[]}"#),
                ("manifest.json", br#"{"manifestType":"minecraftModpack","manifestVersion":1,"name":"CF","version":"1.0","minecraft":{"version":"1.21.1","modLoaders":[{"id":"fabric-0.16.0","primary":true}]},"files":[]}"#),
            ]),
        )
        .unwrap();
        let prev = inspect_modpack_archive(&conflict_zip, None, MrpackOverrideBudget::default()).unwrap();
        assert_eq!(prev.candidates.len(), 2);
        assert!(prev.warnings.iter().any(|w| w.contains("gói/metadata")));

        // 2. Single wrapper Custom ZIP with dangerous exe, accounts.json, options.txt, saves, unknown, and conflicting JAR hints
        let fabric_jar = make_zip_bytes(&[("fabric.mod.json", br#"{"id":"m1","depends":{"minecraft":"1.21.1"}}"#)]);
        let forge_jar = make_zip_bytes(&[("META-INF/mods.toml", b"modLoader=\"javafml\"\n")]);
        let custom_zip = base.join("my_custom_pack.zip");
        fs::write(
            &custom_zip,
            make_zip_bytes(&[
                ("MyPack/mods/a.jar", &fabric_jar),
                ("MyPack/mods/b.jar", &forge_jar),
                ("MyPack/config/test.cfg", b"k=v"),
                ("MyPack/resourcepacks/rp.zip", b"PK"),
                ("MyPack/shaderpacks/sh.zip", b"PK"),
                ("MyPack/scripts/init.zs", b"// zs"),
                ("MyPack/kubejs/startup.js", b"// kjs"),
                ("MyPack/options.txt", b"fov:1.0"),
                ("MyPack/saves/world/level.dat", b"save"),
                ("MyPack/accounts.json", b"secret"),
                ("MyPack/install.exe", b"MZ"),
                ("MyPack/readme_custom.txt", b"hello"),
            ]),
        )
        .unwrap();

        let prev2 = inspect_modpack_archive(&custom_zip, None, MrpackOverrideBudget::default()).unwrap();
        assert_eq!(prev2.format, ModpackFormat::CustomZip);
        assert_eq!(prev2.root_prefix, "MyPack/");
        assert!(prev2.needs_user_mc_loader);
        assert_eq!(prev2.mod_count, 2);
        assert!(prev2.warnings.iter().any(|w| w.contains("CHẶN")));
        assert!(prev2.warnings.iter().any(|w| w.contains("chưa nhận diện")));

        // Import Custom ZIP with default options (options.txt=false, saves=false, unknown=false)
        let old_inst = base.join("old_instance");
        fs::create_dir_all(old_inst.join("saves")).unwrap();
        fs::write(old_inst.join("saves/keep.txt"), b"untouched").unwrap();

        let new_gd = base.join("new_custom_instance");
        let client = crate::mojang::build_http_client(5).unwrap();
        let status = Arc::new(Mutex::new(String::new()));
        let opts = ModpackImportOptions {
            source_path: custom_zip,
            candidate_index: 0,
            instance_name: "Custom Pack".to_string(),
            target_instance_id: None,
            target_game_dir: new_gd.clone(),
            mc_version: "1.21.1".to_string(),
            loader: ModLoader::Fabric,
            loader_version: None,
            selected_optional_ids: HashSet::new(),
            include_options_txt: false,
            include_saves: false,
            include_unknown_entries: false,
            manual_cf_files: HashMap::new(),
            budget: MrpackOverrideBudget::default(),
            cf_api_base: None,
            cf_api_key: None,
            existing_stage_dir: None,
        };
        let out = execute_modpack_import(&client, &opts, &status, None, &|_| Some(10 * 1024 * 1024 * 1024))
            .expect("custom zip import");
        assert_eq!(out.format, ModpackFormat::CustomZip);
        assert!(new_gd.join("mods/a.jar").exists());
        assert!(new_gd.join("config/test.cfg").exists());
        assert!(new_gd.join("kubejs/startup.js").exists());
        assert!(!new_gd.join("install.exe").exists());
        assert!(!new_gd.join("accounts.json").exists());
        assert!(!new_gd.join("options.txt").exists());
        assert!(!new_gd.join("saves/world/level.dat").exists());
        assert!(!new_gd.join("readme_custom.txt").exists());
        assert_eq!(fs::read(old_inst.join("saves/keep.txt")).unwrap(), b"untouched");

        let _ = fs::remove_dir_all(&base);
    }

    #[test]
    fn test_curseforge_zip_restricted_manual_resume_and_large_overrides() {
        let base = std::env::temp_dir().join(format!("vn_cf_pack_{}", std::process::id()));
        let _ = fs::remove_dir_all(&base);
        fs::create_dir_all(&base).unwrap();

        let mod1_bytes = b"MOD1_ALLOWED_JAR_BYTES";
        let mod1_sha1 = sha1_hex(mod1_bytes);
        let mod2_bytes = b"MOD2_RESTRICTED_MANUAL_JAR_BYTES";
        let mod2_sha1 = sha1_hex(mod2_bytes);

        let listener = TcpListener::bind("127.0.0.1:0").unwrap();
        let addr = listener.local_addr().unwrap();
        let api_base = format!("http://{}/v1", addr);
        let dl_mod1_url = format!("http://{}/files/mod1.jar", addr);

        let srv = std::thread::spawn(move || {
            for _ in 0..24 {
                let Ok((mut stream, _)) = listener.accept() else { break };
                let mut req_buf = [0u8; 4096];
                let n = stream.read(&mut req_buf).unwrap_or(0);
                let req = String::from_utf8_lossy(&req_buf[..n]);
                let path = req.lines().next().unwrap_or("").split_whitespace().nth(1).unwrap_or("/");
                let (ct, body): (&str, Vec<u8>) = if path == "/v1/mods/101/files/201" {
                    (
                        "application/json",
                        format!(
                            r#"{{"data":{{"id":201,"modId":101,"fileName":"mod1.jar","fileLength":{},"downloadUrl":"{}","hashes":[{{"value":"{}","algo":1}}],"dependencies":[]}}}}"#,
                            mod1_bytes.len(),
                            dl_mod1_url,
                            mod1_sha1
                        )
                        .into_bytes(),
                    )
                } else if path == "/v1/mods/101" {
                    ("application/json", br#"{"data":{"id":101,"name":"AllowedMod","slug":"allowedmod","links":{"websiteUrl":"https://www.curseforge.com/minecraft/mc-mods/allowedmod"}}}"#.to_vec())
                } else if path == "/v1/mods/102/files/202" {
                    (
                        "application/json",
                        format!(
                            r#"{{"data":{{"id":202,"modId":102,"fileName":"mod2-restricted.jar","fileLength":{},"downloadUrl":null,"hashes":[{{"value":"{}","algo":1}}],"dependencies":[]}}}}"#,
                            mod2_bytes.len(),
                            mod2_sha1
                        )
                        .into_bytes(),
                    )
                } else if path == "/v1/mods/102" {
                    ("application/json", br#"{"data":{"id":102,"name":"RestrictedMod","slug":"restrictedmod","links":{"websiteUrl":"https://www.curseforge.com/minecraft/mc-mods/restrictedmod"}}}"#.to_vec())
                } else if path == "/files/mod1.jar" {
                    ("application/octet-stream", mod1_bytes.to_vec())
                } else {
                    ("application/json", br#"{"error":"not found"}"#.to_vec())
                };
                let resp = format!(
                    "HTTP/1.1 200 OK\r\nContent-Type: {}\r\nContent-Length: {}\r\nConnection: close\r\n\r\n",
                    ct,
                    body.len()
                );
                let _ = stream.write_all(resp.as_bytes());
                let _ = stream.write_all(&body);
            }
        });

        // Build CurseForge ZIP inside a wrapper folder with a >128 MiB override file!
        let cf_zip = base.join("cf-large.zip");
        {
            let f = fs::File::create(&cf_zip).unwrap();
            let mut zw = zip::ZipWriter::new(f);
            zw.start_file("WrappedCF/manifest.json", zip::write::SimpleFileOptions::default()).unwrap();
            zw.write_all(br#"{"manifestType":"minecraftModpack","manifestVersion":1,"name":"CF Large","version":"1.2.0","minecraft":{"version":"1.21.1","modLoaders":[{"id":"neoforge-21.1.77","primary":true}]},"files":[{"projectID":101,"fileID":201,"required":true},{"projectID":102,"fileID":202,"required":true},{"projectID":103,"fileID":203,"required":false}],"overrides":"overrides"}"#).unwrap();

            zw.start_file("WrappedCF/overrides/config/big.bin", zip::write::SimpleFileOptions::default()).unwrap();
            let chunk = vec![0x41u8; 1024 * 1024];
            for _ in 0..129 {
                zw.write_all(&chunk).unwrap();
            }
            zw.finish().unwrap();
        }

        let gd = base.join("cf_instance");
        let client = crate::mojang::build_http_client(10).unwrap();
        let status = Arc::new(Mutex::new(String::new()));

        // Missing API key fails cleanly before creating instance
        let mut opts = ModpackImportOptions {
            source_path: cf_zip.clone(),
            candidate_index: 0,
            instance_name: "CF Large".to_string(),
            target_instance_id: None,
            target_game_dir: gd.clone(),
            mc_version: "1.21.1".to_string(),
            loader: ModLoader::NeoForge,
            loader_version: Some("21.1.77".to_string()),
            selected_optional_ids: HashSet::new(),
            include_options_txt: false,
            include_saves: false,
            include_unknown_entries: false,
            manual_cf_files: HashMap::new(),
            budget: MrpackOverrideBudget::default(),
            cf_api_base: Some(api_base.clone()),
            cf_api_key: Some(String::new()),
            existing_stage_dir: None,
        };
        let err_nokey = execute_modpack_import(&client, &opts, &status, None, &|_| Some(20 * 1024 * 1024 * 1024))
            .unwrap_err();
        assert!(!gd.exists(), "Failed import must not mark/create target instance");
        let stage_dir = match err_nokey {
            ModpackImportError::MissingCurseForgeFiles { stage_dir, .. } => stage_dir,
            other => panic!("Expected MissingCurseForgeFiles, got {:?}", other),
        };

        // Run with valid API key -> mod1 downloads, mod2 (downloadUrl=null) triggers MissingCurseForgeFiles with official link
        opts.cf_api_key = Some("test-key".to_string());
        opts.existing_stage_dir = Some(stage_dir.clone());
        let err_restricted = execute_modpack_import(&client, &opts, &status, None, &|_| Some(20 * 1024 * 1024 * 1024))
            .unwrap_err();
        let (stage2, missing) = match err_restricted {
            ModpackImportError::MissingCurseForgeFiles { stage_dir, missing, .. } => (stage_dir, missing),
            other => panic!("Expected MissingCurseForgeFiles, got {:?}", other),
        };
        assert_eq!(missing.len(), 1);
        assert_eq!(missing[0].project_id, 102);
        assert!(missing[0].official_url.contains("curseforge.com"));
        assert!(!gd.exists(), "Incomplete CurseForge pack must NOT publish instance");

        // Supply manual file for restricted mod2 and resume from stage2
        let manual_mod2 = base.join("mod2-restricted.jar");
        fs::write(&manual_mod2, mod2_bytes).unwrap();
        opts.existing_stage_dir = Some(stage2);
        opts.manual_cf_files.insert((102, 202), manual_mod2);

        let ok = execute_modpack_import(&client, &opts, &status, None, &|_| Some(20 * 1024 * 1024 * 1024))
            .expect("resumed CF import with manual file + 129 MiB override");
        assert_eq!(ok.loader, ModLoader::NeoForge);
        assert!(gd.join("mods/mod1.jar").exists());
        assert!(gd.join("mods/mod2-restricted.jar").exists());
        assert_eq!(fs::metadata(gd.join("config/big.bin")).unwrap().len(), 129 * 1024 * 1024);

        drop(srv);
        let _ = fs::remove_dir_all(&base);
    }

    #[test]
    fn test_case_collision_traversal_and_pending_recovery() {
        let base = std::env::temp_dir().join(format!("vn_pack_sec_{}", std::process::id()));
        let _ = fs::remove_dir_all(&base);
        fs::create_dir_all(&base).unwrap();

        // Case-insensitive collision on Windows
        let case_zip = base.join("case.zip");
        fs::write(
            &case_zip,
            make_zip_bytes(&[("config/A.cfg", b"1"), ("config/a.cfg", b"2")]),
        )
        .unwrap();
        assert!(inspect_modpack_archive(&case_zip, None, MrpackOverrideBudget::default()).is_err());

        // Path traversal
        let trav_zip = base.join("trav.zip");
        fs::write(&trav_zip, make_zip_bytes(&[("../evil.txt", b"x")])).unwrap();
        assert!(inspect_modpack_archive(&trav_zip, None, MrpackOverrideBudget::default()).is_err());

        // Pending recovery persistence & cleanup
        let data_dir = base.join("data");
        fs::create_dir_all(&data_dir).unwrap();
        let stage = base.join("stage_abc");
        fs::create_dir_all(&stage).unwrap();
        let rec = PendingImportRecord {
            task_id: "t1".to_string(),
            source_path: case_zip.display().to_string(),
            format: ModpackFormat::CustomZip,
            instance_name: "Test".to_string(),
            target_game_dir: base.join("inst").display().to_string(),
            stage_dir: stage.display().to_string(),
            mc_version: "1.21.1".to_string(),
            loader: ModLoader::Fabric,
            loader_version: None,
            phase: ModpackImportPhase::Cancelled,
            message: "Cancelled".to_string(),
            missing_cf_files: Vec::new(),
            updated_at_epoch: 1,
        };
        upsert_pending_import(&data_dir, rec.clone());
        assert_eq!(load_pending_imports(&data_dir).len(), 1);
        cleanup_pending_import_stage(&data_dir, &rec);
        assert!(load_pending_imports(&data_dir).is_empty());
        assert!(!stage.exists());

        let _ = fs::remove_dir_all(&base);
    }
}
