# Pizza Tower — Android (`arm64-v8a`)

> **Deutsch:** [README.de.md](README.de.md)

An unofficial, clean-room Android (`arm64-v8a`) compatibility runtime & Lazy JIT port for the PC version of ***Pizza Tower*** (Tour De Pizza, GameMaker Studio 2 Win64 + FMOD Studio, v`1.1.28`).

> [!IMPORTANT]
> **Bring Your Own Game (BYOG):** This repository and its prebuilt **Lazy JIT** APK contain **zero copyrighted game files, zero game assets, and zero lifted game code**. You must own a legal PC copy of *Pizza Tower* and import its files (`PizzaTower.exe`, `data.win`, `fmod.dll`, `fmodstudio.dll`, `fmod-gamemaker.dll`, `sound/Desktop/*.bank`, `lang/`) on your Android device.

<p align="center">
  <img src="docs/shot_save_select.jpg" alt="Pizza Tower Save File Select (v1.1.28)" width="48%" />
  <img src="docs/shot_intro_tower.jpg" alt="Pizza Tower Intro (Peppino & Gustavo)" width="48%" />
</p>
<p align="center">
  <img src="docs/shot_mach_run.jpg" alt="Pizza Tower Live Mach Run with Green Afterimages" width="48%" />
  <img src="docs/shot_hub_gate.jpg" alt="Pizza Tower Entrance & John Gutter Gate" width="48%" />
</p>

---

## Quick Start

1. Download **`PizzaTower-Android-Lazy-0.1.0.apk`** (~3.8 MiB) from [**GitHub Releases**](https://github.com/zwaetschge/pizza-tower-android/releases/latest) and install it on an Android 10+ (`arm64-v8a`, Vulkan 1.1+) device.
2. Open **Pizza Tower** (launcher automatically follows your Android system language: English or German) and import your legally owned PC folder of *Pizza Tower* (~300 MB) using **Select Folder**, **Select ZIP Pack**, or USB copy into:
   ```text
   Android/data/ch.plum.pizzatower/files/game/
   ```
3. Tap **Play**. On first launch, the on-device Cranelift ARM64 JIT compiles encountered x86-64 functions (`PizzaTower.exe` + `fmod.dll` + `fmodstudio.dll` + `fmod-gamemaker.dll`) into a persistent cache (`files/user/jit_cache/`). Subsequent launches reload the cached ARM64 code almost instantly.

---

## Features & Controls

- **Graphics**: Direct3D 11 (DXBC shaders) → DXVK Native 1.9.2b → Vulkan (`ANativeWindow`), rendering at Pizza Tower's native 1:1 `960×540` pixel-art canvas for edge-to-edge fullscreen with zero borders (plus optional full display resolution toggle in launcher).
- **Vulkan driver selection**: `Auto | System | Custom (<driver>)` in the launcher. A driver pack (Adrenotools `.zip` with `meta.json` + `.so`, or a plain ARM64 `.so`) is imported through the system file picker, unpacked into the app-internal `drivers/` directory, and can be removed again with one tap. A driver that cannot create a Vulkan instance is logged and the port falls back to the system driver instead of crashing (`runtime/src/vk_driver.c` + DXVK entry-point redirection in `gfx/dxvk/prepare.py`).
- **Diagnostics**: **Copy log** puts a 6-line header (APK/JIT, device, GPU, active Vulkan driver + path, render size, game dir) plus the filtered `runtime.log` tail on the clipboard; the same driver line is the first entry of `files/user/runtime.log`. **Export log (GitHub)** saves the same report — full filtered log, no length limit — as `pizzatower-log-<timestamp>.txt` via the system file picker (SAF, no storage permission), ready to attach to a GitHub issue.
- **Audio**: Full native **FMOD Studio** (`fmod.dll` + `fmodstudio.dll` + `fmod-gamemaker.dll`) loading `Master.bank`, `music.bank`, `sfx.bank`, and `Master.strings.bank` through WASAPI (`runtime/src/wasapi.c`) → SDL3 stereo float audio (`0 of 1000 blocks short`).
- **Controls**:
  - **Hardware Controllers**: Native Bluetooth/USB gamepad support via SDL3 → XInput with Pizza Tower's authentic controller button prompts.
  - **On-Screen Platformer Pad**: Smooth 8-way slide D-Pad / stick on the left; large ergonomic **JUMP (A)**, **GRAB (X)**, **MACH RUN (RT+RB)**, **TAUNT (Y)**, **B**, and **MENU (Start)** buttons on the right, plus a top-right toggle button.

---

## Building From Source

Requires Docker (or Linux with Rust + `aarch64-linux-android`, Java 17, Python 3, `glslang-tools`, and Android SDK/NDK `27.3.13750724` + CMake `3.31.6`):

```sh
./build.sh --lazy
# Output: out/PizzaTower-Android-Lazy-<version>.apk   (on-device Cranelift JIT)
```

`./build.sh` builds the Docker image on first use, so a fresh clone needs only Docker plus the
arguments passed through (`JOBS=…`, `PIZZATOWER_KEYSTORE…` for your own release key). On Windows use
Git Bash or WSL2 inside the repository directory.

### Self-Build AOT (harvested ARM64 code cache)

The prebuilt APK compiles the guest code on the device. To skip that (weak/mid-range SoCs, instant
first start), bake a cache that was compiled once on your own device into your own APK:

1. Install the Lazy APK, import your copy, and play for a while (the JIT cache grows while you play;
   the launcher status shows its size).
2. Launcher → **Export AOT cache (for self-build)** → save `ptjit-v1-aarch64-<hash>.bin` on the phone
   or PC.
3. Build your own APK with that cache inside:

```sh
./build.sh --aot ptjit-v1-aarch64-<hash>.bin
# Output: out/PizzaTower-Android-AOT-<version>.apk
```

The cache is baked into `assets/jit_cache/` and installed into `files/user/jit_cache/` on first
start. It is machine code compiled from **your** game copy, so it never enters this repository
(`.gitignore`, and `audit-clean-tree.py` skips that directory) and it is **not** part of any
published APK — only your own build contains it. A cache that does not match your `PizzaTower.exe`
is ignored by the runtime, and the Lazy JIT keeps compiling every function the harvested cache does
not contain, so an AOT build never loses compatibility.

### Pre-Release Clean-Tree Audit

```sh
python3 scripts/audit-clean-tree.py
```

---

## Architecture Overview

- **`jit/`** — Clean-room Rust Cranelift ARM64/x86-64 JIT (`iced-x86 1.22` + `cranelift-codegen 0.138`) with W^X-safe per-function emission, `.pdata` C++ EH3/EH4 frame tagging, and an ASLR-safe relocatable binary disk cache (`PIZZATJ1`).
- **`runtime/`** — Win64-to-POSIX compatibility runtime: multi-module PE loader (`PizzaTower.exe`, `fmod.dll`, `fmodstudio.dll`, `fmod-gamemaker.dll`), shared single-thread `WaitableTimer` dispatcher (`k32_sync.c`), UCRT/`VCRUNTIME140` + GMS2/FMOD compatibility exports (`pt_compat.c`, `gms2_compat.c`), WASAPI audio (`wasapi.c`), XInput + `dinput8.dll` stub (`xinput.c`), and offline Steam stub (`steam.c`).
- **`gfx/`** — D3D11/DXGI bridge (`hp_d3d11.cpp`) and DXVK Native 1.9.2b Android WSI (`gfx/dxvk/`).
- **`android/`** — Android app (`ch.plum.pizzatower`), SDL3 native entry (`android_main.c`), EN/DE localized launcher (`Launcher.java`), SAF folder / ZIP64 importer (`GameImporter.java`), and platformer touch overlay (`PadView.java`).

## License & Legal

Code in this repository is licensed under the **MIT License** ([LICENSE](LICENSE)). Third-party open-source components (Cranelift, `iced-x86`, DXVK Native, SDL3) are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

*Pizza Tower* is © Tour De Pizza. This project is an independent, unofficial open-source compatibility port and is not affiliated with or endorsed by the game's developers.
