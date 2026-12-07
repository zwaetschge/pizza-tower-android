# Pizza Tower — Android (`arm64-v8a`)

> **English:** [README.md](README.md)

Ein inoffizieller Clean-Room-Android-Port (`arm64-v8a`) mit On-Device-Lazy-JIT für die PC-Version von ***Pizza Tower*** (Tour De Pizza, GameMaker Studio 2 Win64 + FMOD Studio, v`1.1.28`).

> [!IMPORTANT]
> **Bring Your Own Game (BYOG):** Dieses Repository und die **Lazy-JIT**-APK enthalten **keinerlei urheberrechtlich geschützte Spieldateien, Assets oder Spielcode**. Du benötigst deine eigene legale PC-Version von *Pizza Tower* und importierst deren Dateien direkt auf deinem Android-Gerät.

<p align="center">
  <img src="docs/shot_save_select.jpg" alt="Pizza Tower Spielstand-Auswahl (v1.1.28)" width="48%" />
  <img src="docs/shot_intro_tower.jpg" alt="Pizza Tower Intro (Peppino & Gustavo)" width="48%" />
</p>
<p align="center">
  <img src="docs/shot_mach_run.jpg" alt="Pizza Tower Live Mach Run mit grünen Nachbildern" width="48%" />
  <img src="docs/shot_hub_gate.jpg" alt="Pizza Tower Eingang & John-Gutter-Tor" width="48%" />
</p>

---

## Schnellstart

1. Lade **`PizzaTower-Android-Lazy-0.1.0.apk`** (~3,8 MiB) von [**GitHub Releases**](https://github.com/zwaetschge/pizza-tower-android/releases/latest) herunter und installiere sie auf einem Android-10+-Gerät (`arm64-v8a`, Vulkan 1.1+).
2. Öffne **Pizza Tower** (der Launcher folgt automatisch der Android-Systemsprache: Deutsch oder Englisch) und importiere deinen PC-Ordner von *Pizza Tower* (~300 MB) über **Ordner wählen**, **Datenpaket (ZIP)** oder USB-Kopie nach:
   ```text
   Android/data/ch.plum.pizzatower/files/game/
   ```
3. Tippe auf **Spielen**. Beim ersten Start kompiliert der Cranelift-ARM64-JIT die benötigten Funktionen (`PizzaTower.exe` + FMOD-DLLs) in einen dauerhaften Cache (`files/user/jit_cache/`).

---

## Steuerung & Features

- **Grafik**: Direct3D 11 → DXVK Native 1.9.2b → Vulkan (`ANativeWindow`), standardmäßig im nativen `960×540`-Vollbild ohne schwarze Ränder (optional volle Bildschirmauflösung im Launcher).
- **Vulkan-Treiber-Auswahl**: `Auto | System | Eigener (<Treiber>)` im Launcher. Ein Treiberpaket (Adrenotools-`.zip` mit `meta.json` + `.so`, oder eine einzelne ARM64-`.so`) wird über den System-Dateidialog importiert, ins app-interne `drivers/`-Verzeichnis entpackt und lässt sich mit einem Tipp entfernen. Ein Treiber, der keine Vulkan-Instanz erzeugen kann, wird geloggt und der Port fällt auf den System-Treiber zurück statt abzustürzen (`runtime/src/vk_driver.c` + DXVK-Einstiegspunkt-Umleitung in `gfx/dxvk/prepare.py`).
- **Diagnose**: **Log kopieren** legt einen 6-zeiligen Kopf (APK/JIT, Gerät, GPU, aktiver Vulkan-Treiber + Pfad, Renderauflösung, Spielverzeichnis) plus den gefilterten `runtime.log`-Schwanz in die Zwischenablage; dieselbe Treiberzeile ist der erste Eintrag in `files/user/runtime.log`.
- **Audio**: Volles **FMOD Studio** (`Master.bank`, `music.bank`, `sfx.bank`, `Master.strings.bank`) über WASAPI → SDL3-Stereo-Audio ohne Aussetzer (`0 of 1000 blocks short`).
- **Steuerung**:
  - **Hardware-Controller**: Bluetooth-/USB-Gamepads direkt über SDL3 → XInput mit nativen Controller-Icons.
  - **On-Screen-Platformer-Pad**: 8-Wege-Steuerkreuz/-Slidepad links; große Tasten für **SPRUNG (A)**, **GRIFF (X)**, **MACH (RT+RB)**, **TAUNT (Y)**, **B** und **MENÜ (Start)** rechts + Ausblenden-Button oben rechts.

## Selbst bauen

```sh
./build.sh --lazy
# Ausgabe: out/PizzaTower-Android-Lazy-0.1.0.apk
```

## Lizenz & Rechtliches

Der Code in diesem Repository steht unter der **MIT-Lizenz** ([LICENSE](LICENSE)). *Pizza Tower* ist © Tour De Pizza.
