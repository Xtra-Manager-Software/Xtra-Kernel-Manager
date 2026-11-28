//! Lightweight, read-only home data. Missing nodes stay missing rather than
//! becoming plausible battery readings, and polling never runs dumpsys or Binder.

use serde::Serialize;
use std::{fs, path::Path};

use super::{common, cpu, gpu};

#[derive(Debug, Default, Serialize)]
pub struct HomeSnapshot {
    device: DeviceInfo,
    processor: ProcessorInfo,
    operating_system: OperatingSystemInfo,
    battery: BatteryInfo,
}

#[derive(Debug, Default, Serialize)]
struct DeviceInfo {
    manufacturer: String,
    model: String,
    device_name: String,
    codename: String,
    board: String,
    kernel_version: String,
}

#[derive(Debug, Default, Serialize)]
struct ProcessorInfo {
    model: String,
    marketing_name: String,
    manufacturer: String,
    core_count: Option<i64>,
    gpu_model: String,
}

#[derive(Debug, Default, Serialize)]
struct OperatingSystemInfo {
    version: String,
    api_level: Option<u32>,
}

#[derive(Debug, Default, Serialize)]
struct BatteryInfo {
    level_percent: Option<i32>,
    status: String,
    is_charging: Option<bool>,
    temperature_c: Option<f32>,
    health: String,
    voltage_v: Option<f32>,
    capacity_mah: Option<i32>,
}

fn property(keys: &[&str]) -> String {
    keys.iter()
        .filter_map(|key| common::get_system_property(key))
        .find(|value| !value.trim().is_empty() && !value.eq_ignore_ascii_case("unknown"))
        .unwrap_or_default()
}

pub fn collect_home_snapshot() -> HomeSnapshot {
    let model = property(&["ro.product.model", "ro.product.vendor.model"]);
    let device_name = property(&[
        "ro.product.marketname",
        "ro.product.vendor.marketname",
        "ro.product.model",
    ]);
    let release = property(&["ro.build.version.release"]);
    // SAFETY: sysconf has no pointer arguments and does not mutate application state.
    let core_count = unsafe { libc::sysconf(libc::_SC_NPROCESSORS_CONF) };

    HomeSnapshot {
        device: DeviceInfo {
            manufacturer: property(&["ro.product.manufacturer", "ro.product.brand"]),
            model,
            device_name,
            codename: property(&["ro.product.device", "ro.build.product"]),
            board: property(&["ro.product.board", "ro.board.platform"]),
            kernel_version: fs::read_to_string("/proc/sys/kernel/osrelease")
                .map(|value| value.trim().to_string())
                .unwrap_or_default(),
        },
        processor: ProcessorInfo {
            model: cpu::get_cpu_model().to_string(),
            marketing_name: resolve_soc_marketing_name(cpu::get_cpu_model()),
            manufacturer: property(&["ro.soc.manufacturer", "ro.hardware.soc.manufacturer"]),
            core_count: (core_count > 0).then_some(core_count as i64),
            gpu_model: gpu::get_gpu_info().1.clone(),
        },
        operating_system: OperatingSystemInfo {
            version: if release.is_empty() {
                String::new()
            } else {
                format!("Android {release}")
            },
            api_level: property(&["ro.build.version.sdk"])
                .parse::<u32>()
                .ok()
                .filter(|level| *level > 0),
        },
        battery: read_battery(Path::new("/sys/class/power_supply")),
    }
}

fn resolve_soc_marketing_name(model: &str) -> String {
    const MARKETING_NAME_PROPERTIES: &[&str] = &[
        "ro.soc.model",
        "ro.soc.marketing_name",
        "ro.soc.name",
        "ro.vendor.soc.model",
        "ro.vendor.soc.model.name",
        "ro.vendor.soc.model.external_name",
        "ro.vendor.soc.model.part_name",
        "ro.vendor.soc.marketing_name",
        "ro.vendor.soc.name",
        "ro.vendor.qti.soc_marketing_name",
        "ro.vendor.qti.soc_model",
        "ro.vendor.qti.soc_name",
        "ro.vendor.mediatek.soc_marketing_name",
        "ro.vendor.mediatek.soc_model",
        "ro.vendor.mediatek.soc_name",
        "ro.vendor.mtk.soc_marketing_name",
        "ro.vendor.mtk.soc_model",
        "ro.vendor.mtk.soc_name",
        "ro.hardware.chipname",
        "ro.chipname",
        "ro.mediatek.soc_name",
        "ro.mediatek.platform",
    ];

    let property_name = MARKETING_NAME_PROPERTIES
        .iter()
        .filter_map(|key| common::get_system_property(key))
        .map(|value| value.trim().to_string())
        .find(|value| is_commercial_soc_name(value));

    let model_candidates = [
        model.to_string(),
        property(&[
            "ro.vendor.soc.model",
            "ro.vendor.qti.soc_model",
            "ro.vendor.mediatek.soc_model",
            "ro.vendor.mtk.soc_model",
            "ro.vendor.mediatek.platform",
            "ro.mediatek.platform",
            "ro.hardware.chipname",
            "ro.chipname",
            "ro.board.platform",
        ]),
    ];

    property_name
        .or_else(|| {
            model_candidates
                .iter()
                .find_map(|candidate| known_soc_marketing_name(candidate))
                .map(str::to_string)
        })
        .unwrap_or_default()
}

fn is_commercial_soc_name(value: &str) -> bool {
    let value = value.to_ascii_lowercase();
    [
        "snapdragon",
        "dimensity",
        "helio",
        "exynos",
        "kirin",
        "tensor",
        "bionic",
        "unisoc tiger",
    ]
    .iter()
    .any(|brand| value.contains(brand))
}

fn known_soc_marketing_name(model: &str) -> Option<&'static str> {
    let model: String = model
        .chars()
        .filter(|character| character.is_ascii_alphanumeric())
        .flat_map(char::to_uppercase)
        .collect();

    match model.as_str() {
        value if value.starts_with("SM7475") => Some("Snapdragon 7+ Gen 2"),
        value if value.starts_with("SM7435") => Some("Snapdragon 7s Gen 2"),
        value if value.starts_with("SM7450") => Some("Snapdragon 7 Gen 1"),
        value if value.starts_with("SM7550") => Some("Snapdragon 7 Gen 3"),
        value if value.starts_with("SM7675") => Some("Snapdragon 7+ Gen 3"),
        value if value.starts_with("SM8635") => Some("Snapdragon 8s Gen 3"),
        value if value.starts_with("SM8450") => Some("Snapdragon 8 Gen 1"),
        value if value.starts_with("SM8475") => Some("Snapdragon 8+ Gen 1"),
        value if value.starts_with("SM8550") => Some("Snapdragon 8 Gen 2"),
        value if value.starts_with("SM8650") => Some("Snapdragon 8 Gen 3"),
        value if value.starts_with("SM8750") => Some("Snapdragon 8 Elite"),
        value if value.starts_with("SM8850") => Some("Snapdragon 8 Elite Gen 5"),
        value if value.starts_with("SM6450") => Some("Snapdragon 6 Gen 1"),
        value if value.starts_with("SM8350") => Some("Snapdragon 888"),
        value if value.starts_with("SM8250") => Some("Snapdragon 865"),
        value if value.starts_with("MT6897") => Some("Dimensity 8300"),
        value if value.starts_with("MT6899") => Some("Dimensity 8400"),
        value if value.starts_with("MT6983") => Some("Dimensity 9000"),
        value if value.starts_with("MT6985") => Some("Dimensity 9200"),
        value if value.starts_with("MT6989") => Some("Dimensity 9300"),
        value if value.starts_with("MT6991") => Some("Dimensity 9400"),
        value if value.starts_with("MT6993") => Some("Dimensity 9500"),
        _ => None,
    }
}

fn read_battery(root: &Path) -> BatteryInfo {
    let mut supplies: Vec<_> = fs::read_dir(root)
        .into_iter()
        .flatten()
        .flatten()
        .map(|entry| entry.path())
        .filter(|path| {
            read_text(path, "type").is_some_and(|value| value.eq_ignore_ascii_case("battery"))
                || path.file_name().is_some_and(|name| name == "battery")
        })
        .collect();
    // Prefer the aggregate battery over auxiliary/secondary packs.
    supplies.sort_by_key(|path| {
        (
            path.file_name().is_none_or(|name| name != "battery"),
            path.clone(),
        )
    });

    let Some(base) = supplies.first() else {
        return BatteryInfo::default();
    };
    let status = read_text(base, "status")
        .filter(|status| !status.eq_ignore_ascii_case("unknown"))
        .unwrap_or_default();
    let is_charging = match status.to_ascii_lowercase().as_str() {
        "charging" => Some(true),
        "discharging" | "not charging" | "full" => Some(false),
        _ => None,
    };

    BatteryInfo {
        level_percent: read_number(base, "capacity")
            .filter(|value| (0..=100).contains(value))
            .map(|value| value as i32),
        is_charging,
        status,
        // Linux power_supply ABI: temperature is 0.1 °C, voltage is µV,
        // and charge capacity is µAh. Zero and sub-zero temperatures are valid.
        temperature_c: read_number(base, "temp").map(normalize_temperature_to_celsius),
        health: read_text(base, "health")
            .filter(|health| !health.eq_ignore_ascii_case("unknown"))
            .unwrap_or_default(),
        voltage_v: read_number(base, "voltage_now")
            .filter(|value| *value > 0)
            .map(normalize_voltage_to_volts),
        capacity_mah: ["charge_full_design", "charge_full"]
            .iter()
            .filter_map(|name| read_number(base, name))
            .find_map(normalize_capacity_to_mah),
    }
}

fn normalize_capacity_to_mah(value: i64) -> Option<i32> {
    if value <= 0 {
        return None;
    }
    // Standard Linux power_supply exposes µAh, but some device trees already
    // convert charge capacity to mAh. Accept both without guessing tiny values.
    let capacity_mah = if value >= 100_000 {
        value / 1_000
    } else {
        value
    };
    i32::try_from(capacity_mah).ok().filter(|value| *value > 0)
}

fn normalize_temperature_to_celsius(value: i64) -> f32 {
    let magnitude = value.unsigned_abs() as f32;
    let divisor = if magnitude >= 10_000.0 {
        1_000.0
    } else if magnitude >= 100.0 || (value < 0 && magnitude > 10.0) {
        10.0
    } else {
        1.0
    };
    (magnitude / divisor) * value.signum() as f32
}

fn normalize_voltage_to_volts(value: i64) -> f32 {
    match value {
        value if value > 100_000 => value as f32 / 1_000_000.0,
        value if value > 100 => value as f32 / 1_000.0,
        value => value as f32,
    }
}

fn read_text(base: &Path, name: &str) -> Option<String> {
    fs::read_to_string(base.join(name))
        .ok()
        .map(|value| value.trim().to_string())
        .filter(|value| !value.is_empty())
}

fn read_number(base: &Path, name: &str) -> Option<i64> {
    read_text(base, name)?.parse().ok()
}

#[cfg(test)]
mod tests {
    use super::*;
    use tempfile::tempdir;

    #[test]
    fn inaccessible_battery_does_not_fabricate_values() {
        let root = tempdir().unwrap();
        let battery = read_battery(&root.path().join("missing"));
        assert!(battery.level_percent.is_none());
        assert!(battery.temperature_c.is_none());
        assert!(battery.is_charging.is_none());
        assert!(battery.status.is_empty());
        assert!(battery.health.is_empty());
        assert!(battery.capacity_mah.is_none());
    }

    #[test]
    fn sysfs_units_preserve_empty_battery_and_negative_temperature() {
        let root = tempdir().unwrap();
        let base = root.path().join("battery");
        fs::create_dir(&base).unwrap();
        for (name, value) in [
            ("capacity", "0"),
            ("temp", "-50"),
            ("voltage_now", "3900"),
            ("charge_full_design", "4800000"),
            ("status", "Discharging"),
            ("health", "Cold"),
        ] {
            fs::write(base.join(name), value).unwrap();
        }
        let battery = read_battery(root.path());
        assert_eq!(battery.level_percent, Some(0));
        assert_eq!(battery.temperature_c, Some(-5.0));
        assert_eq!(battery.is_charging, Some(false));
        assert_eq!(battery.voltage_v, Some(3.9));
        assert_eq!(battery.capacity_mah, Some(4800));
    }

    #[test]
    fn normalizes_battery_temperature_in_degrees_deci_and_milli_celsius() {
        assert_eq!(normalize_temperature_to_celsius(34), 34.0);
        assert_eq!(normalize_temperature_to_celsius(340), 34.0);
        assert_eq!(normalize_temperature_to_celsius(100), 10.0);
        assert_eq!(normalize_temperature_to_celsius(34_000), 34.0);
        assert_eq!(normalize_temperature_to_celsius(-50), -5.0);
    }

    #[test]
    fn normalizes_battery_voltage_in_volts_millivolts_and_microvolts() {
        assert_eq!(normalize_voltage_to_volts(4), 4.0);
        assert_eq!(normalize_voltage_to_volts(4_000), 4.0);
        assert_eq!(normalize_voltage_to_volts(4_000_000), 4.0);
    }

    #[test]
    fn normalizes_vendor_capacity_reported_in_mah() {
        assert_eq!(normalize_capacity_to_mah(4_800), Some(4_800));
        assert_eq!(normalize_capacity_to_mah(4_800_000), Some(4_800));
        assert_eq!(normalize_capacity_to_mah(0), None);
    }

    #[test]
    fn discovers_nonstandard_battery_name_and_rejects_invalid_values() {
        let root = tempdir().unwrap();
        let base = root.path().join("main_pack");
        fs::create_dir(&base).unwrap();
        for (name, value) in [
            ("type", "Battery"),
            ("capacity", "101"),
            ("temp", "unavailable"),
            ("status", "Unknown"),
            ("charge_full_design", "0"),
            ("charge_full", "4200000"),
        ] {
            fs::write(base.join(name), value).unwrap();
        }
        let battery = read_battery(root.path());
        assert!(battery.level_percent.is_none());
        assert!(battery.temperature_c.is_none());
        assert!(battery.is_charging.is_none());
        assert_eq!(battery.capacity_mah, Some(4200));
    }

    #[test]
    fn home_json_contract_preserves_missing_values() {
        let json = serde_json::to_value(HomeSnapshot::default()).unwrap();
        assert_eq!(json["device"]["device_name"], "");
        assert!(json["processor"]["core_count"].is_null());
        assert_eq!(json["processor"]["marketing_name"], "");
        assert!(json["operating_system"]["api_level"].is_null());
        assert!(json["battery"]["level_percent"].is_null());
        assert!(json["battery"]["is_charging"].is_null());
    }

    #[test]
    fn resolves_marketing_names_from_known_qualcomm_and_mediatek_soc_codes() {
        assert_eq!(
            known_soc_marketing_name("SM7475"),
            Some("Snapdragon 7+ Gen 2")
        );
        assert_eq!(
            known_soc_marketing_name("SM7475-AB"),
            Some("Snapdragon 7+ Gen 2")
        );
        assert_eq!(known_soc_marketing_name("MT6989"), Some("Dimensity 9300"));
        assert_eq!(
            known_soc_marketing_name("MT6899W/CZA"),
            Some("Dimensity 8400")
        );
        assert_eq!(known_soc_marketing_name("SM9999"), None);
    }

    #[test]
    fn rejects_soc_platform_codenames_as_commercial_names() {
        assert!(!is_commercial_soc_name("ukee"));
        assert!(!is_commercial_soc_name("SM7475"));
        assert!(is_commercial_soc_name("Snapdragon 7+ Gen 2"));
        assert!(is_commercial_soc_name("Dimensity 9300"));
    }
}
