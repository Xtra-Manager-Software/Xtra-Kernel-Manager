use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize, Default)]
pub struct SystemSubsystemInfo {
    pub brand: String,
    pub device_model: String,
    pub device_name: String,
    pub device_codename: String,
    pub board: String,
    pub hardware: String,
    pub soc_manufacturer: String,
    pub soc_model: String,
    pub os_name: String,
    pub os_codename: String,
    pub api_level: u32,
    pub api_level_full: u64,
    pub release_or_codename: String,
    pub miui_version: String,
    pub os_version_full: String,
    pub security_patch: String,
    pub build_id: String,
    pub build_type: String,
    pub build_date: String,
    pub fingerprint: String,
    pub kernel_version: String,
    pub instruction_sets: Vec<String>,
    pub spatial_audio: bool,
    pub head_tracking: bool,
    pub project_treble: bool,
    pub project_mainline: bool,
    pub dynamic_partitions: bool,
    pub seamless_updates: bool,
    pub active_slot: String,
    pub verified_boot_version: String,
    pub verified_boot_state: String,
    pub dm_verity: String,
    pub bootloader_status: String,
    pub google_play_services: String,
    pub toybox_version: String,
    pub java_vm: String,
    pub ssl_version: String,
    pub language: String,
    pub timezone: String,
    pub usb_debugging: bool,
    pub developer_options: bool,
}

#[cfg(test)]
mod tests {
    use super::SystemSubsystemInfo;

    #[test]
    fn system_info_serializes_device_identity_for_the_home_screen() {
        let info = SystemSubsystemInfo {
            device_model: "Example model".to_string(),
            device_name: "Example device".to_string(),
            device_codename: "example".to_string(),
            board: "example-board".to_string(),
            ..Default::default()
        };

        let json = serde_json::to_value(info).expect("system info should serialize");

        assert_eq!(json["device_model"], "Example model");
        assert_eq!(json["device_name"], "Example device");
        assert_eq!(json["device_codename"], "example");
        assert_eq!(json["board"], "example-board");
    }
}
