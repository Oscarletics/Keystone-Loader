pub fn attach_console() {}

pub fn console_write(s: &str, err: bool) {
    use std::io::Write;
    if err {
        let _ = write!(std::io::stderr(), "{s}");
        let _ = std::io::stderr().flush();
    } else {
        let _ = write!(std::io::stdout(), "{s}");
        let _ = std::io::stdout().flush();
    }
}

pub fn fatal(msg: &str) -> ! {
    console_write(&format!("{msg}\n"), true);
    std::process::exit(1);
}

pub fn gui() -> Result<(), String> {
    Err("the window is only available on Windows; use the options (see --help) or keystone-installer.jar".into())
}
