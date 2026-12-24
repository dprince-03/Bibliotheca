//! The desktop shell. It only adds native extras around the web app's static
//! build: menus, signed auto-update, deep links, file access, offline storage
//! and a scanner-ready indicator (docs/CLIENTS.md). None of those are added yet.

/// Starts the app.
pub fn run() {
    tauri::Builder::default()
        .run(tauri::generate_context!())
        .expect("failed to start the Bibliotheca desktop app");
}

#[cfg(test)]
mod tests {
    use serde_json::Value;

    #[test]
    fn bundles_the_web_apps_static_build() {
        let config: Value = serde_json::from_str(include_str!("../tauri.conf.json")).unwrap();
        assert_eq!(config["build"]["frontendDist"], "../../web/out");
    }
}
