//! The whole Zygisk module API, versions 1 to 5, in Rust.
//!
//! Follows Zygisk's public header (zygisk.hpp, topjohnwu, free to use without conditions) and its history: what a
//! version lacks is None or false here, never a call through a slot that means something else there.
//!   v2 added the module folder and the state flags; v3 two app arguments (rlimits, fds_to_ignore);
//!   v4 took PLT hooks by file (device and inode) instead of by path pattern, and added exempt_fd; v5 one app argument.

#![allow(dead_code)] // complete on purpose; the module itself needs only some of it

use std::ffi::{c_char, c_int, c_long, c_void, CStr};
use std::os::fd::{FromRawFd, RawFd};
use std::os::unix::net::UnixStream;

pub const NEWEST: c_long = 5;

pub type Env = *mut *const [*const c_void; 235];
/// A JNI reference (jstring, jintArray, jobjectArray).
pub type Obj = *mut c_void;

#[repr(C)]
pub struct Module {
    pub version: c_long,
    /// Given to every call, for the module's own use. Never null: Zygisk drops a module without it, and says nothing.
    pub this: *mut c_void,
    pub pre_app: extern "C" fn(*mut c_void, *mut c_void),
    pub post_app: extern "C" fn(*mut c_void, *const c_void),
    pub pre_server: extern "C" fn(*mut c_void, *mut c_void),
    pub post_server: extern "C" fn(*mut c_void, *const c_void),
}

#[repr(C)]
pub struct Table {
    this: *mut c_void,
    register: Option<extern "C" fn(*mut Table, *mut Module) -> bool>,
    hook_jni: Option<extern "C" fn(Env, *const c_char, *mut JniMethod, c_int)>,
    /// v1 to v3: (path regex, symbol, new, old). v4 on: (device, inode, symbol, new, old).
    plt_register: *const c_void,
    /// v1 to v3: pltHookExclude(path regex, symbol). v4 on: exemptFd(fd) -> bool.
    exclude_or_exempt: *const c_void,
    plt_commit: Option<extern "C" fn() -> bool>,
    companion: Option<extern "C" fn(*mut c_void) -> c_int>,
    set_option: Option<extern "C" fn(*mut c_void, c_int)>,
    // from v2; a v1 table ends above
    module_dir: Option<extern "C" fn(*mut c_void) -> c_int>,
    flags: Option<extern "C" fn(*mut c_void) -> u32>,
}

/// jni.h's JNINativeMethod.
#[repr(C)]
pub struct JniMethod { pub name: *const c_char, pub signature: *const c_char, pub function: *mut c_void }

#[repr(i32)]
#[derive(Clone, Copy)]
pub enum Opt {
    /// Unmount root's files from this process. Only in pre_app.
    ForceDenylistUnmount = 0,
    /// Unload this library after the post call. Never after hooking anything.
    DlcloseModule = 1,
}

/// Bits of [`Api::flags`].
pub const GRANTED_ROOT: u32 = 1;
pub const ON_DENYLIST: u32 = 2;

#[derive(Clone, Copy)]
pub struct Api { table: *mut Table, pub version: c_long }

// the table is Zygisk's own and only read here
unsafe impl Send for Api {}
unsafe impl Sync for Api {}

impl Api {
    /// Register [module] with the newest version this Zygisk knows. None: it knows none of them.
    ///
    /// # Safety
    /// [table] is what Zygisk gave `zygisk_module_entry`; [module] lives as long as the process.
    pub unsafe fn register(table: *mut Table, module: *mut Module) -> Option<Api> {
        let register = table.as_ref()?.register?;
        if (*module).this.is_null() { (*module).this = module.cast(); }
        (1..=NEWEST).rev().find_map(|v| {
            (*module).version = v;
            register(table, module).then_some(Api { table, version: v })
        })
    }

    fn t(&self) -> &Table { unsafe { &*self.table } }

    /// A socket to the module's root half. Only in the pre calls.
    pub fn companion(&self) -> Option<UnixStream> {
        let fd = self.t().companion?(self.t().this);
        (fd >= 0).then(|| unsafe { UnixStream::from_raw_fd(fd) })
    }

    pub fn set_option(&self, o: Opt) { if let Some(f) = self.t().set_option { f(self.t().this, o as c_int); } }

    /// The module's own folder (v2). Only in the pre calls.
    pub fn module_dir(&self) -> Option<RawFd> {
        if self.version < 2 { return None; }
        let fd = self.t().module_dir?(self.t().this);
        (fd >= 0).then_some(fd)
    }

    /// [`GRANTED_ROOT`] and [`ON_DENYLIST`] (v2); 0 when not known.
    pub fn flags(&self) -> u32 { if self.version < 2 { 0 } else { self.t().flags.map_or(0, |f| f(self.t().this)) } }

    /// Keep [fd] open when Zygote closes the ones it does not know (v4). Only in pre_app.
    pub fn exempt_fd(&self, fd: RawFd) -> bool {
        let f = self.t().exclude_or_exempt;
        if self.version < 4 || f.is_null() { return false; }
        unsafe { std::mem::transmute::<_, extern "C" fn(c_int) -> bool>(f)(fd) }
    }

    /// Replace native methods of a Java class; each one's old function comes back in its `function` (null: no such method).
    ///
    /// # Safety
    /// [env] is this thread's, and the new functions match their signatures.
    pub unsafe fn hook_jni(&self, env: Env, class: &CStr, methods: &mut [JniMethod]) {
        if let Some(f) = self.t().hook_jni { f(env, class.as_ptr(), methods.as_mut_ptr(), methods.len() as c_int); }
    }

    /// Hook [symbol] where the library with this device and inode imports it (v4). Takes effect at [`Api::plt_commit`].
    ///
    /// # Safety
    /// [new] matches the function's type; [old] stays valid until the commit.
    pub unsafe fn plt_hook(&self, dev: libc::dev_t, inode: libc::ino_t, symbol: &CStr, new: *mut c_void, old: *mut *mut c_void) -> bool {
        let f = self.t().plt_register;
        if self.version < 4 || f.is_null() { return false; }
        std::mem::transmute::<_, extern "C" fn(libc::dev_t, libc::ino_t, *const c_char, *mut c_void, *mut *mut c_void)>(f)(dev, inode, symbol.as_ptr(), new, old);
        true
    }

    /// The same by a pattern for the library's path (v1 to v3).
    ///
    /// # Safety
    /// As [`Api::plt_hook`].
    pub unsafe fn plt_hook_path(&self, regex: &CStr, symbol: &CStr, new: *mut c_void, old: *mut *mut c_void) -> bool {
        let f = self.t().plt_register;
        if self.version > 3 || f.is_null() { return false; }
        std::mem::transmute::<_, extern "C" fn(*const c_char, *const c_char, *mut c_void, *mut *mut c_void)>(f)(regex.as_ptr(), symbol.as_ptr(), new, old);
        true
    }

    /// Leave libraries whose path matches out of [`Api::plt_hook_path`] (v1 to v3); no symbol: all of them.
    pub fn plt_exclude(&self, regex: &CStr, symbol: Option<&CStr>) -> bool {
        let f = self.t().exclude_or_exempt;
        if self.version > 3 || f.is_null() { return false; }
        unsafe { std::mem::transmute::<_, extern "C" fn(*const c_char, *const c_char)>(f)(regex.as_ptr(), symbol.map_or(std::ptr::null(), CStr::as_ptr)) };
        true
    }

    pub fn plt_commit(&self) -> bool { self.t().plt_commit.is_some_and(|f| f()) }
}

/// What an app is started with. Pointers into Zygote's own values: writing in pre_app changes how the app starts.
/// Null: this Zygisk or Android version does not have it.
#[derive(Clone, Copy)]
pub struct AppArgs {
    pub uid: *mut i32,
    pub gid: *mut i32,
    pub gids: *mut Obj,
    pub runtime_flags: *mut i32,
    /// v3
    pub rlimits: *mut Obj,
    pub mount_external: *mut i32,
    pub se_info: *mut Obj,
    pub nice_name: *mut Obj,
    pub instruction_set: *mut Obj,
    pub app_data_dir: *mut Obj,
    /// v3
    pub fds_to_ignore: *mut Obj,
    pub is_child_zygote: *mut u8,
    pub is_top_app: *mut u8,
    pub pkg_data_info_list: *mut Obj,
    pub whitelisted_data_info_list: *mut Obj,
    pub mount_data_dirs: *mut u8,
    pub mount_storage_dirs: *mut u8,
    /// v5
    pub mount_sysprop_overrides: *mut u8,
}

impl AppArgs {
    /// # Safety
    /// [raw] is what Zygisk gave the app calls of a module registered as [version]. Every field there is one pointer.
    pub unsafe fn read(raw: *const c_void, version: c_long) -> Option<AppArgs> {
        if raw.is_null() { return None; }
        let mut at = raw as *const *mut c_void;
        let mut next = |since: c_long| if version < since { std::ptr::null_mut() } else { let p = *at; at = at.add(1); p };
        // struct fields are evaluated in the order written, which is the header's order
        Some(AppArgs {
            uid: next(1).cast(), gid: next(1).cast(), gids: next(1).cast(), runtime_flags: next(1).cast(), rlimits: next(3).cast(),
            mount_external: next(1).cast(), se_info: next(1).cast(), nice_name: next(1).cast(), instruction_set: next(1).cast(),
            app_data_dir: next(1).cast(), fds_to_ignore: next(3).cast(), is_child_zygote: next(1).cast(), is_top_app: next(1).cast(),
            pkg_data_info_list: next(1).cast(), whitelisted_data_info_list: next(1).cast(), mount_data_dirs: next(1).cast(),
            mount_storage_dirs: next(1).cast(), mount_sysprop_overrides: next(5).cast(),
        })
    }
}

/// What the system server is started with; the same in every version.
#[repr(C)]
pub struct ServerArgs {
    pub uid: *mut i32,
    pub gid: *mut i32,
    pub gids: *mut Obj,
    pub runtime_flags: *mut i32,
    pub permitted_capabilities: *mut i64,
    pub effective_capabilities: *mut i64,
}

/// A Java string's text.
///
/// # Safety
/// [env] is this thread's and [s] a live jstring or null.
pub unsafe fn text(env: Env, s: Obj) -> Option<String> {
    if env.is_null() || s.is_null() { return None; }
    let get: extern "C" fn(Env, Obj, *mut u8) -> *const c_char = std::mem::transmute((**env)[169]); // GetStringUTFChars
    let free: extern "C" fn(Env, Obj, *const c_char) = std::mem::transmute((**env)[170]); // ReleaseStringUTFChars
    let c = get(env, s, std::ptr::null_mut());
    if c.is_null() { return None; }
    let t = CStr::from_ptr(c).to_string_lossy().into_owned();
    free(env, s, c);
    Some(t)
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::mem::offset_of;
    use std::sync::Mutex;

    static SAID: Mutex<Vec<String>> = Mutex::new(Vec::new());
    fn say(s: String) { SAID.lock().unwrap().push(s); }
    fn said() -> Vec<String> { std::mem::take(&mut SAID.lock().unwrap()) }
    unsafe fn s(p: *const c_char) -> String { if p.is_null() { "-".into() } else { CStr::from_ptr(p).to_str().unwrap().into() } }

    // a Zygisk that knows versions up to the number in `this`
    extern "C" fn register(t: *mut Table, m: *mut Module) -> bool { unsafe { (*m).version <= (*t).this as c_long } }
    extern "C" fn by_file(d: libc::dev_t, i: libc::ino_t, n: *const c_char, _: *mut c_void, old: *mut *mut c_void) {
        unsafe { *old = 0x77 as *mut c_void; say(format!("file {d} {i} {}", s(n))) }
    }
    extern "C" fn by_path(r: *const c_char, n: *const c_char, _: *mut c_void, _: *mut *mut c_void) { unsafe { say(format!("path {} {}", s(r), s(n))) } }
    extern "C" fn exclude(r: *const c_char, n: *const c_char) { unsafe { say(format!("exclude {} {}", s(r), s(n))) } }
    extern "C" fn exempt(fd: c_int) -> bool { say(format!("exempt {fd}")); true }
    extern "C" fn commit() -> bool { say("commit".into()); true }
    extern "C" fn no_companion(_: *mut c_void) -> c_int { -1 }
    extern "C" fn option(_: *mut c_void, o: c_int) { say(format!("option {o}")) }
    extern "C" fn dir(_: *mut c_void) -> c_int { 33 }
    extern "C" fn flags(_: *mut c_void) -> u32 { GRANTED_ROOT | ON_DENYLIST }
    extern "C" fn jni(_: Env, c: *const c_char, m: *mut JniMethod, n: c_int) { unsafe { say(format!("jni {} {n} {}", s(c), s((*m).name))); (*m).function = std::ptr::null_mut(); } }
    extern "C" fn call(_: *mut c_void, _: *mut c_void) {}
    extern "C" fn call2(_: *mut c_void, _: *const c_void) {}

    /// Every call in every version: what a version lacks must not be called at all.
    #[test]
    fn every_version_calls_only_what_it_has() {
        for known in 0..=7 {
            let new = known.min(NEWEST);
            let mut t = Table {
                this: known as *mut c_void, register: Some(register), hook_jni: Some(jni),
                plt_register: if new >= 4 { by_file as *const c_void } else { by_path as *const c_void },
                exclude_or_exempt: if new >= 4 { exempt as *const c_void } else { exclude as *const c_void },
                plt_commit: Some(commit), companion: Some(no_companion), set_option: Some(option), module_dir: Some(dir), flags: Some(flags),
            };
            let mut m = Module { version: 0, this: std::ptr::null_mut(), pre_app: call, post_app: call2, pre_server: call, post_server: call2 };
            let api = unsafe { Api::register(&mut t, &mut m) };
            if known == 0 { assert!(api.is_none()); continue; }
            let a = api.unwrap();
            assert_eq!((a.version, m.version), (new, new));
            assert!(!m.this.is_null());
            let (x, mut old) = (std::ptr::null_mut(), std::ptr::null_mut());
            unsafe {
                assert_eq!(a.plt_hook(8, 9, c"open", x, &mut old), new >= 4);
                assert_eq!(old as usize, if new >= 4 { 0x77 } else { 0 });
                assert_eq!(a.plt_hook_path(c".*", c"open", x, &mut old), new < 4);
                a.hook_jni(std::ptr::null_mut(), c"a/B", &mut [JniMethod { name: c"f".as_ptr(), signature: c"()V".as_ptr(), function: 1 as *mut c_void }]);
            }
            assert_eq!(a.plt_exclude(c"libc", None), new < 4);
            assert_eq!(a.exempt_fd(5), new >= 4);
            a.set_option(Opt::DlcloseModule);
            assert!(a.plt_commit() && a.companion().is_none());
            assert_eq!((a.module_dir(), a.flags()), if new >= 2 { (Some(33), 3) } else { (None, 0) });
            let want: &[&str] = if new >= 4 { &["file 8 9 open", "jni a/B 1 f", "exempt 5", "option 1", "commit"] }
                else { &["path .* open", "jni a/B 1 f", "exclude libc -", "option 1", "commit"] };
            assert_eq!(said(), want, "v{new}");
        }
    }

    /// The offsets a C++ compiler gives the real headers' structs (v2 to v5; v1 is v2's table without its last two).
    #[test]
    fn layouts_are_the_headers() {
        assert_eq!([offset_of!(Table, register), offset_of!(Table, hook_jni), offset_of!(Table, plt_register), offset_of!(Table, exclude_or_exempt),
            offset_of!(Table, plt_commit), offset_of!(Table, companion), offset_of!(Table, set_option), offset_of!(Table, module_dir), offset_of!(Table, flags)],
            [8, 16, 24, 32, 40, 48, 56, 64, 72]);
        assert_eq!([offset_of!(Module, this), offset_of!(Module, pre_app), offset_of!(Module, post_app), offset_of!(Module, pre_server), offset_of!(Module, post_server)],
            [8, 16, 24, 32, 40]);
        assert_eq!([offset_of!(ServerArgs, gids), offset_of!(ServerArgs, permitted_capabilities), offset_of!(ServerArgs, effective_capabilities)], [16, 32, 40]);
        // each slot holds its own number, so a field's value is its place
        let raw: Vec<*mut c_void> = (0..18usize).map(|i| i as *mut c_void).collect();
        let places = |v: c_long| {
            let a = unsafe { AppArgs::read(raw.as_ptr().cast(), v) }.unwrap();
            [a.uid as usize, a.runtime_flags as usize, a.rlimits as usize, a.mount_external as usize, a.nice_name as usize, a.app_data_dir as usize,
                a.fds_to_ignore as usize, a.is_child_zygote as usize, a.mount_storage_dirs as usize, a.mount_sysprop_overrides as usize]
        };
        for v in [1, 2] { assert_eq!(places(v), [0, 3, 0, 4, 6, 8, 0, 9, 14, 0]); }
        for v in [3, 4] { assert_eq!(places(v), [0, 3, 4, 5, 7, 9, 10, 11, 16, 0]); }
        assert_eq!(places(5), [0, 3, 4, 5, 7, 9, 10, 11, 16, 17]);
        assert!(unsafe { AppArgs::read(std::ptr::null(), 5) }.is_none());
    }
}
