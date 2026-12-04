# Pizza Tower — Android Compatibility Port (`arm64-v8a`)

## Architecture
- **Engine**: GameMaker Studio 2 (Win64 PE32+, v`1.1.28`, Tour De Pizza) + **FMOD Studio** (`fmod.dll`, `fmodstudio.dll`, `fmod-gamemaker.dll`).
- **Clean-Room Lazy JIT (`./build.sh --lazy`, ~3.8 MiB APK)**: Contains ZERO copyrighted game files or lifted code. Compiles x86-64 functions from `PizzaTower.exe` and the three FMOD DLLs on-device via Cranelift ARM64 JIT (`jit/` -> `libptjit.a`) into a persistent ASLR-safe binary cache (`user/jit_cache/ptjit-v1-*.bin`).
- **Graphics**: Direct3D 11 -> DXVK Native 1.9.2b (`gfx/dxvk/`, `gfx/hp_d3d11.cpp`) -> Vulkan (`ANativeWindow`). Default `960x540` 1:1 native pixel-art fullscreen surface.
- **Audio**: Native FMOD Studio (`Master.bank`, `music.bank`, `sfx.bank`, `Master.strings.bank`) -> WASAPI (`runtime/src/wasapi.c`) -> SDL3 stereo float audio stream.
- **Controls**: Native XInput pad 0 (`runtime/src/xinput.c` + `dinput8.dll` stub), hardware Bluetooth/USB gamepads via SDL3, and ergonomic platformer touch overlay (`PadView.java` with 8-way slide pad + JUMP/GRAB/MACH/TAUNT/B/MENU).
- **Localization**: Android launcher, importer, and touch labels are fully localized in English (`res/values/strings.xml`) and German (`res/values-de/strings.xml`).

## Repository Rules
- Never commit copyrighted game files or build outputs (`build/`, `work/`, `out/`, `third_party/`, `jit/target/`, `*.apk`, `*.so`, `*.keystore`).
- Run `python3 scripts/audit-clean-tree.py` before every release; it must pass with 0 findings.
