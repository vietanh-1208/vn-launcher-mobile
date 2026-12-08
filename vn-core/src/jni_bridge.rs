use jni::objects::{JClass, JString};
use jni::sys::{jint, jlong, jstring};
use jni::JNIEnv;
use serde::Serialize;
use std::collections::{HashMap, HashSet};
use std::path::PathBuf;
use std::sync::{Arc, Mutex};

use crate::auth;
use crate::config::ModLoader;
use crate::modpack::{
    self, CustomEntryKind, ModpackFormat, ModpackImportOptions, ModpackPreview,
};
use crate::modrinth::{query_available_disk_bytes, MrpackOverrideBudget};
use crate::mojang;

fn jstr_to_rust(env: &mut JNIEnv, s: JString) -> String {
    env.get_string(&s)
        .map(|js| js.to_string_lossy().into_owned())
        .unwrap_or_default()
}

fn rust_to_jstring(env: &mut JNIEnv, s: &str) -> jstring {
    env.new_string(s)
        .map(|js| js.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[derive(Serialize)]
struct JniPreviewDto {
    ok: bool,
    error: Option<String>,
    format: String,
    pack_name: String,
    version_id: String,
    mc_version: Option<String>,
    loader: Option<String>,
    loader_version: Option<String>,
    loader_supported: bool,
    unsupported_loader_reason: Option<String>,
    needs_user_mc_loader: bool,
    mod_count: usize,
    required_disk_bytes: u64,
    candidates_count: usize,
    warnings: Vec<String>,
    has_options_txt: bool,
    has_saves: bool,
    unknown_count: usize,
}

fn preview_to_dto(p: ModpackPreview) -> JniPreviewDto {
    let has_options_txt = p
        .custom_entries
        .iter()
        .any(|e| e.kind == CustomEntryKind::OptionsTxt);
    let has_saves = p
        .custom_entries
        .iter()
        .any(|e| e.kind == CustomEntryKind::WorldSave);
    let unknown_count = p
        .custom_entries
        .iter()
        .filter(|e| e.kind == CustomEntryKind::Unknown)
        .count();
    JniPreviewDto {
        ok: true,
        error: None,
        format: match p.format {
            ModpackFormat::ModrinthMrpack => "mrpack".to_string(),
            ModpackFormat::CurseForgeZip => "curseforge".to_string(),
            ModpackFormat::CustomZip => "custom".to_string(),
        },
        pack_name: p.pack_name,
        version_id: p.version_id,
        mc_version: p.mc_version,
        loader: p.loader.map(|l| l.modrinth_slug().to_string()),
        loader_version: p.loader_version,
        loader_supported: p.loader_supported,
        unsupported_loader_reason: p.unsupported_loader_reason,
        needs_user_mc_loader: p.needs_user_mc_loader,
        mod_count: p.mod_count,
        required_disk_bytes: p.required_disk_bytes,
        candidates_count: p.candidates.len(),
        warnings: p.warnings,
        has_options_txt,
        has_saves,
        unknown_count,
    }
}

#[no_mangle]
pub extern "system" fn Java_vn_launcher_mobile_core_VnCoreNative_nativeVersion(
    mut env: JNIEnv,
    _cls: JClass,
) -> jstring {
    rust_to_jstring(&mut env, env!("CARGO_PKG_VERSION"))
}

#[no_mangle]
pub extern "system" fn Java_vn_launcher_mobile_core_VnCoreNative_nativeOfflineUuid(
    mut env: JNIEnv,
    _cls: JClass,
    username: JString,
) -> jstring {
    let u = jstr_to_rust(&mut env, username);
    let uuid = auth::Account::offline(&u).uuid;
    rust_to_jstring(&mut env, &uuid)
}

#[no_mangle]
pub extern "system" fn Java_vn_launcher_mobile_core_VnCoreNative_nativeRecommendRamMb(
    _env: JNIEnv,
    _cls: JClass,
    total_device_ram_mb: jlong,
) -> jint {
    let mb = (total_device_ram_mb.max(512)) as u64;
    crate::recommend_mobile_ram_mb(mb) as jint
}

#[no_mangle]
pub extern "system" fn Java_vn_launcher_mobile_core_VnCoreNative_nativeBuildJvmArgsJson(
    mut env: JNIEnv,
    _cls: JClass,
    ram_mb: jint,
) -> jstring {
    let args = crate::build_mobile_jvm_args(ram_mb.max(512) as u32);
    let json = serde_json::to_string(&args).unwrap_or_else(|_| "[]".to_string());
    rust_to_jstring(&mut env, &json)
}

#[no_mangle]
pub extern "system" fn Java_vn_launcher_mobile_core_VnCoreNative_nativeInspectModpackJson(
    mut env: JNIEnv,
    _cls: JClass,
    archive_path: JString,
    candidate_index: jint,
) -> jstring {
    let p_str = jstr_to_rust(&mut env, archive_path);
    let cand = if candidate_index >= 0 {
        Some(candidate_index as usize)
    } else {
        None
    };
    let dto = match modpack::inspect_modpack_archive(
        &PathBuf::from(p_str),
        cand,
        MrpackOverrideBudget::default(),
    ) {
        Ok(prev) => preview_to_dto(prev),
        Err(err) => JniPreviewDto {
            ok: false,
            error: Some(err),
            format: String::new(),
            pack_name: String::new(),
            version_id: String::new(),
            mc_version: None,
            loader: None,
            loader_version: None,
            loader_supported: false,
            unsupported_loader_reason: None,
            needs_user_mc_loader: false,
            mod_count: 0,
            required_disk_bytes: 0,
            candidates_count: 0,
            warnings: Vec::new(),
            has_options_txt: false,
            has_saves: false,
            unknown_count: 0,
        },
    };
    let json = serde_json::to_string(&dto).unwrap_or_else(|_| r#"{"ok":false,"error":"serialize"}"#.to_string());
    rust_to_jstring(&mut env, &json)
}

#[no_mangle]
pub extern "system" fn Java_vn_launcher_mobile_core_VnCoreNative_nativeImportModpackJson(
    mut env: JNIEnv,
    _cls: JClass,
    source_path: JString,
    target_game_dir: JString,
    instance_name: JString,
    mc_version: JString,
    loader_slug: JString,
    include_options_txt: jint,
    include_saves: jint,
) -> jstring {
    let src = jstr_to_rust(&mut env, source_path);
    let gd = jstr_to_rust(&mut env, target_game_dir);
    let name = jstr_to_rust(&mut env, instance_name);
    let mc = jstr_to_rust(&mut env, mc_version);
    let ldr_str = jstr_to_rust(&mut env, loader_slug);
    let loader = match ldr_str.to_ascii_lowercase().as_str() {
        "fabric" => ModLoader::Fabric,
        "neoforge" => ModLoader::NeoForge,
        "forge" => ModLoader::Forge,
        _ => ModLoader::Vanilla,
    };

    let opts = ModpackImportOptions {
        source_path: PathBuf::from(src),
        candidate_index: 0,
        instance_name: name,
        target_instance_id: None,
        target_game_dir: PathBuf::from(gd),
        mc_version: mc,
        loader,
        loader_version: None,
        selected_optional_ids: HashSet::new(),
        include_options_txt: include_options_txt != 0,
        include_saves: include_saves != 0,
        include_unknown_entries: false,
        manual_cf_files: HashMap::new(),
        budget: MrpackOverrideBudget::default(),
        cf_api_base: None,
        cf_api_key: None,
        existing_stage_dir: None,
    };

    let status = Arc::new(Mutex::new(String::new()));
    let resp = match mojang::build_http_client(120) {
        Ok(client) => match modpack::execute_modpack_import(
            &client,
            &opts,
            &status,
            None,
            &query_available_disk_bytes,
        ) {
            Ok(ok) => serde_json::json!({
                "ok": true,
                "pack_name": ok.pack_name,
                "mc_version": ok.mc_version,
                "loader": ok.loader.modrinth_slug(),
                "file_count": ok.file_count,
                "diagnostic_notes": ok.diagnostic_notes,
            }),
            Err(modpack::ModpackImportError::MissingCurseForgeFiles {
                stage_dir,
                missing,
                summary,
            }) => serde_json::json!({
                "ok": false,
                "phase": "missing_files",
                "stage_dir": stage_dir.display().to_string(),
                "error": summary,
                "missing": missing,
            }),
            Err(err) => serde_json::json!({
                "ok": false,
                "phase": "failed",
                "error": err.message(),
            }),
        },
        Err(e) => serde_json::json!({
            "ok": false,
            "phase": "failed",
            "error": format!("HTTP client error: {}", e),
        }),
    };
    rust_to_jstring(&mut env, &resp.to_string())
}
