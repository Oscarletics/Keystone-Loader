//! Console attach and fatal dialogs. The exe is a Windows GUI subsystem binary, so a
//! command started from cmd or PowerShell has to reattach to that console itself.

#[cfg(windows)]
mod win {
    use windows_sys::Win32::Foundation::*;
    use windows_sys::Win32::Storage::FileSystem::{
        CreateFileW, WriteFile, FILE_ATTRIBUTE_NORMAL, FILE_SHARE_READ, FILE_SHARE_WRITE, OPEN_EXISTING,
    };
    use windows_sys::Win32::System::Console::*;
    use windows_sys::Win32::UI::WindowsAndMessaging::*;

    fn wide(s: &str) -> Vec<u16> {
        s.encode_utf16().chain(std::iter::once(0)).collect()
    }

    pub fn attach_console() {
        unsafe {
            if AttachConsole(ATTACH_PARENT_PROCESS) == 0 {
                return;
            }
            let h = CreateFileW(
                wide("CONOUT$").as_ptr(),
                GENERIC_WRITE,
                FILE_SHARE_READ | FILE_SHARE_WRITE,
                std::ptr::null(),
                OPEN_EXISTING,
                FILE_ATTRIBUTE_NORMAL,
                std::ptr::null_mut(),
            );
            if h != INVALID_HANDLE_VALUE && !h.is_null() {
                SetStdHandle(STD_OUTPUT_HANDLE, h);
                SetStdHandle(STD_ERROR_HANDLE, h);
                console_write("\n", false);
            }
        }
    }

    pub fn console_write(s: &str, err: bool) {
        unsafe {
            let stdh = if err { STD_ERROR_HANDLE } else { STD_OUTPUT_HANDLE };
            let h = GetStdHandle(stdh);
            if h.is_null() || h == INVALID_HANDLE_VALUE {
                return;
            }
            let wide_s: Vec<u16> = s.encode_utf16().collect();
            let mut written = 0u32;
            if !wide_s.is_empty()
                && WriteConsoleW(h, wide_s.as_ptr() as *const _, wide_s.len() as u32, &mut written, std::ptr::null_mut()) == 0
            {
                let bytes = s.as_bytes();
                let mut w2 = 0u32;
                WriteFile(h, bytes.as_ptr() as *const _, bytes.len() as u32, &mut w2, std::ptr::null_mut());
            }
        }
    }

    pub fn fatal(msg: &str) -> ! {
        let t = wide(msg);
        let c = wide("Keystone Installer");
        unsafe { MessageBoxW(std::ptr::null_mut(), t.as_ptr(), c.as_ptr(), MB_OK | MB_ICONERROR) };
        std::process::exit(1);
    }
}

#[cfg(windows)]
pub use win::{attach_console, console_write, fatal};

#[cfg(not(windows))]
pub fn attach_console() {}

#[cfg(not(windows))]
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

#[cfg(not(windows))]
pub fn fatal(msg: &str) -> ! {
    console_write(&format!("{msg}\n"), true);
    std::process::exit(1);
}
