# Porting the Rogue HUD to every launcher version

Layout: `common/` is the shared core (HUD modules, styles, menu UI, config, title art). It is written in **Java 8**
(verified by `common/run-tests.sh`, which compiles it with `--release 8`) so it can run on Minecraft 1.8.9. Each platform
is a thin adapter that implements `HudCanvas` / `UiCanvas` (drawing), `HudContext` (game data) and the entry point.

## Platforms (versions the launcher ships)
| Platform | Versions | Status |
|---|---|---|
| Fabric, "modern" API generation C | 1.21.9, 1.21.10, 1.21.11 | working (this project, built and tested on 1.21.11) |
| Fabric, generation B (GUI render pipelines, `HudElementRegistry`) | 1.21.6, 1.21.7, 1.21.8 | next: closest to the current code, expected small diffs |
| Fabric, generation A (old render layers, different HUD API) | 1.21.3, 1.21.4, 1.21.5 | planned: new `mc/` adapter |
| Fabric, 26.x (unobfuscated, Mojang names) | 26.1, 26.1.2, 26.2 | planned: new `mc/` adapter + Loom variant |
| Forge | 1.8.9 (Forge 11.15.1.2318 + OptiFine) | planned: new module, Java 8, LWJGL 2, `GuiScreen`; see below |

Things I expect to differ per generation (to be confirmed with a real compile of each):
- HUD hook: `HudRenderCallback` / `HudLayerRegistrationCallback` / `HudElementRegistry` depending on the Fabric API version.
- Matrix stack and texture/item drawing calls in `McCanvas` and `GuiImages`; font reference in `FontCompat`.
- Mixin targets (`RotatingCubeMapRenderer.render`, `LogoDrawer.draw`, `PressableWidget.drawButton`) - all fail-safe, so a wrong
  target only means the vanilla look stays on that version.

## 1.8.9 specifics
- Platform features: no totems, no toggle-sprint option, no custom fonts (`PlatformFeatures.legacy189()`); the shared
  registry (`HudModules`) skips those modules and the UI hides the font setting.
- Key codes are LWJGL 2 (Right Shift = 54), not GLFW; set with `HudManager.configureKeys(...)`.
- Gson in 1.8.9 is 2.2.4: the config code only uses APIs that exist there.
- Rendering through `GlStateManager` / `FontRenderer` / `Gui.drawRect`; events through Forge (`RenderGameOverlayEvent`,
  `ClientTickEvent`, `AttackEntityEvent`); no mixins, so the title screen would be a replacement `GuiMainMenu` screen.
- Building needs a Java 8 toolchain and an old-Forge-capable Gradle setup, so it lives in its own Gradle build.
