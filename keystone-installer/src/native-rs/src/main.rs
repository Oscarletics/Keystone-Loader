#![cfg_attr(windows, windows_subsystem = "windows")]

mod cli;
mod core;
mod logutil;
mod paths;
#[cfg(windows)]
#[path = "gui.rs"]
mod platform;
#[cfg(not(windows))]
#[path = "gui_other.rs"]
mod platform;
#[cfg(test)]
mod tests;

use std::panic::AssertUnwindSafe;

fn main() {
    logutil::open_log();
    let crashed = std::panic::catch_unwind(AssertUnwindSafe(|| {
        let args: Vec<String> = std::env::args().skip(1).collect();
        logutil::log(&format!(
            "start {} {} args={}",
            logutil::version_or_unknown(),
            std::env::consts::OS,
            logutil::go_args(&args)
        ));
        if !args.is_empty() {
            std::process::exit(cli::cli(&args));
        }
        if let Err(e) = platform::gui() {
            logutil::log(&format!("gui error: {e}"));
            platform::fatal(&format!(
                "Keystone Installer could not open its window: {e}\n\nDetails are in {}",
                logutil::log_path().display()
            ));
        }
    }));
    if let Err(payload) = crashed {
        let msg = logutil::panic_message(payload);
        logutil::log(&format!("CRASH: {msg}\n{}", std::backtrace::Backtrace::force_capture()));
        platform::fatal(&format!(
            "Keystone Installer crashed: {msg}\n\nDetails are in {}",
            logutil::log_path().display()
        ));
    }
}
