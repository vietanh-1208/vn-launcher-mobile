pub mod auth;
pub mod branding;
pub mod config;
pub mod curseforge;
pub mod diagnostics;
pub mod fabric;
pub mod jar_cache;
pub mod java;
pub mod modloader;
pub mod modpack;
pub mod modrinth;
pub mod mojang;
pub mod optimize_pack;

#[cfg(target_os = "android")]
pub mod jni_bridge;

/// Minimal UI/i18n shim so shared PC core modules compile cleanly without eframe/egui.
pub mod ui {
    pub fn tr<'a>(vi: &'a str, _en: &'a str) -> &'a str {
        vi
    }
    pub fn encode_msg(vi: &str, _en: &str, params: &[(&str, &str)]) -> String {
        let mut out = vi.to_string();
        for (k, v) in params {
            out = out.replace(&format!("{{{}}}", k), v);
        }
        out
    }
    pub fn tr_fmt(vi: &str, en: &str, params: &[(&str, &str)]) -> String {
        encode_msg(vi, en, params)
    }
}

pub mod updater {
    pub fn app_user_agent() -> String {
        format!("VN-Launcher/{}", env!("CARGO_PKG_VERSION"))
    }
}

/// Minimal optimizer/diagnostics shims for shared modpack/config modules.
pub mod optimizer {
    use std::path::Path;
    pub fn ensure_modernfix_compat(_game_dir: &Path) {}
}

pub fn recommend_mobile_ram_mb(total_device_ram_mb: u64) -> u32 {
    if total_device_ram_mb <= 3072 {
        1024
    } else if total_device_ram_mb <= 4096 {
        1536
    } else if total_device_ram_mb <= 6144 {
        2048
    } else if total_device_ram_mb <= 8192 {
        3072
    } else {
        4096
    }
}

pub fn build_mobile_jvm_args(ram_mb: u32) -> Vec<String> {
    vec![
        format!("-Xms{}M", (ram_mb / 2).max(512)),
        format!("-Xmx{}M", ram_mb.max(512)),
        "-XX:+UseG1GC".to_string(),
        "-XX:MaxGCPauseMillis=50".to_string(),
        "-XX:+UnlockExperimentalVMOptions".to_string(),
        "-XX:G1NewSizePercent=20".to_string(),
        "-XX:G1ReservePercent=20".to_string(),
        "-XX:G1HeapRegionSize=16M".to_string(),
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_mobile_ram_and_offline_uuid_parity() {
        assert_eq!(recommend_mobile_ram_mb(4096), 1536);
        assert_eq!(recommend_mobile_ram_mb(8192), 3072);
        assert_eq!(recommend_mobile_ram_mb(12288), 4096);
        let u1 = auth::Account::offline("LeonhartVN").uuid;
        let u2 = auth::Account::offline("LeonhartVN").uuid;
        assert_eq!(u1, u2);
        assert_eq!(u1.len(), 36);
    }
}
