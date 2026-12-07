# Pizza Tower — Recompilation & Compatibility Status

## Verified PC Build
- **Game**: Pizza Tower (`v1.1.28`, Tour De Pizza)
- **Engine**: GameMaker Studio 2 (Win64 PE32+, Direct3D 11, FMOD Studio via WASAPI, XInput)
- **Tested Binary Hashes (SHA-256)**:
  - `PizzaTower.exe` (7,040,000 bytes, 21,992 `.pdata` functions):
    `4a07c50ec0c659d24d25e19b12ee111d289462ca0e64dd34a7c7f13d2e6c9f1d`
  - `data.win` (92,440,092 bytes):
    `e3fc286cae3724f1b7bd97bd1e682c0b9696f9121f8eda3af910f332646fd4e1`
  - `fmod.dll` (1,847,296 bytes, 4,767 `.pdata` functions):
    `e78d09eafe87c4699e23e7b1fa88d99e4d031538c452d8647e3961bc104dbe09`
  - `fmodstudio.dll` (1,512,448 bytes, 6,604 `.pdata` functions):
    `489e8d08b760579a1974de3865a16c9c5e6dd989a09c831cf1c8c7db7c1ea50f`
  - `fmod-gamemaker.dll` (36,352 bytes, 141 `.pdata` functions):
    `0cbb76f9bd8987c194b891c3c0b14c3ffb15ae0f676623a811090ca7619bd3b3`

## Key Compatibility Fixes
1. **Multi-module FMOD Studio Lazy JIT (`runtime/src/modules_lazy.c`, `runtime/src/pt_compat.c`)**: Loaded `PizzaTower.exe` (`0x140000000`), `fmod.dll` (`0x180000000`), `fmodstudio.dll` (`0x180400000`), and `fmod-gamemaker.dll` (`0x180600000`) together with full UCRT/`VCRUNTIME140`/`MSVCP140` imports (`malloc`/`free`, `memcpy`/`memmove`/`memset`/`memcmp`, `_initterm`, `_CxxThrowException`, `ceilf`/`round`, `CLSIDFromString`, `CreateSemaphoreA`, `CallWindowProcW`).
2. **8 MB JIT Worker Thread Stack (`runtime/src/k32_sync.c`)**: Cranelift Lazy JIT executes guest calls on the guest stack (`c->rsp`), so reducing worker thread host stacks from 64 MB to 8 MB eliminated `CreateThread` `EAGAIN` failures during FMOD Studio mixer thread startup (`Initializing FMOD: 1` + full bank loading).
3. **Shared Single-Thread Waitable Timer Dispatcher (`runtime/src/k32_sync.c`)**: Replaced per-timer OS threads with a single shared `CLOCK_MONOTONIC` dispatcher thread + handle cleanup in `w64_close_waitable()`, eliminating `EAGAIN` thread exhaustion from GameMaker's per-frame `CreateWaitableTimerW` frame pacing.
4. **Native `960×540` 1:1 Fullscreen Surface (`GameActivity.java`)**: Pizza Tower uses integer scaling on `1280×720` (leaving black margins); configuring the default surface to `960×540` gives edge-to-edge 1:1 pixel-art fullscreen with zero borders.
5. **Native XInput + `dinput8.dll` stub (`gms2_compat.c`, `xinput.c`)**: Enables authentic XInput controller prompts (`Jump=A`, `Grab=X`, `Taunt=Y`, `Shoot=B`, `Mach Run=RT/RB`) with zero `WM_DEVICECHANGE` crashes.

## Host Verification (Linux x86-64, Xvfb + Mesa Lavapipe Vulkan, Clean-Room Lazy JIT)
- **Boot, Intro & Save File Select**: Renders crisp `960×540` fullscreen (`v1.1.28`), intro skips cleanly via XInput `A` double-press, Save File 1 opens smoothly into the tower intro.
- **Live Gameplay (`Pizza Tower Entrance`)**: Verified live Mach Run with green afterimages, jumping, grabbing, taunting, and walking up to the John Gutter level gate (`docs/shot_*.jpg`).
- **Performance**: Locked **60.0 fps** on CPU software Vulkan (Mesa Lavapipe).
- **Audio**: All 4 FMOD Studio banks (`Master.bank`, `music.bank`, `sfx.bank`, `Master.strings.bank`) load cleanly; live FMOD Studio WASAPI stereo output (`peak 0.63–0.789`, **`0 of 1000 blocks short`**).

## Custom Vulkan driver support (v0.2.0)

- Launcher: `Auto | System | Custom (<driver>)` with SAF import of an Adrenotools pack (`.zip` with
  `meta.json` + `.so`, selected by `libraryName`) or a plain ARM64 `.so`; ELF validation
  (`EM_AARCH64`), unpack into `files/drivers/<name>/`, `user/driver.conf`, one-tap removal.
- Native (`runtime/src/vk_driver.c`): `dlopen` + `vkCreateInstance`/`vkEnumeratePhysicalDevices`
  probe, then DXVK's Vulkan entry point is redirected; every failure path logs and keeps the
  system driver. `TMPDIR`/`MESA_SHADER_CACHE_DIR` → `user/driver_cache`.
- Diagnostics: driver line is line 1 of `user/runtime.log` and part of the Copy-log header.
- Build: `0.2.0` / `versionCode 2`, same keystore (SHA-256 `a870bb26…d7228`), v3-signed (v1/v4 off),
  16 KiB aligned, `scripts/audit-clean-tree.py` PASS. No device was connected for the on-device check.
