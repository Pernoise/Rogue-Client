# Rogue Client HUD (Fabric mod)

Standalone Gradle project, deliberately NOT part of the launcher build (it needs Fabric Loom and a
Minecraft toolchain). Its jar goes into `src/main/resources/defaultmodpack/<mcVersion>/mods/`.

## Build (needs internet for Fabric/Mojang)
    ./gradlew build        # -> build/libs/RogueClient-HUD-0.1.0+mc1.21.11.jar
    ./gradlew runClient    # test in a dev client

Verify `yarn_mappings`, `loader_version` and `loom_version` in gradle.properties at https://fabricmc.net/develop/.

## Offline logic tests (JDK + Gson only, no Minecraft)
    javac -cp gson.jar -d out $(find src/main/java -path '*mc*' -prune -o -name '*.java' -print) tools/*.java
    for t in CoreSmokeTest ConfigSmokeTest MenuSmokeTest ModulesSmokeTest; do java -cp out:gson.jar $t; done

## Layout
    style/   StyleKey, StyleValues, HudStyle (global -> override resolution), HudTheme, HudColors
    core/    HudModule, TextHudModule, HudOption, HudManager, ClickTracker, HudCanvas/HudContext interfaces
    render/  HudPanel (shared background/border/shadow/rounded corners)
    ui/      MenuController (sidebar + pages), Ui (immediate-mode widgets), StyleEditor, ClientPage,
             SettingsPage, AboutPage, LinksPage, LayoutEditor (drag/snap/scale) - pure Java
    config/  HudConfig (+ migrations): config/rogueclient/hud.json
    modules/ FPS, CPS, Keystrokes, Armor Status, Potion Effects, Clock, Ping, Coordinates, Direction, Sprint,
         Reach, Combo, Hit Counter, Totem Counter, Memory, Crosshair
    mc/      Minecraft-version-specific code only: McCanvas, McContext, RogueHudClient,
             RogueMenuScreen (thin Screen adapter), MenuKey (Right Shift polling), BrowserOpener

## Fonts
The menu uses the launcher's font (JetBrains Mono, OFL - see `src/main/resources/licenses/OFL-JetBrainsMono.txt`).
Text is attached to a font in exactly one place: `mc/FontCompat`. Glyph size/position are tuned in
`assets/rogueclient_hud/font/launcher.json` (`size`, `shift`). HUD modules default to Minecraft's font; every module
(or the global style) can switch to the launcher font in its Text section.

## Title-screen background
`mc/mixin/TitleBackgroundMixin` swaps Minecraft's rotating panorama for two flat images
(`assets/rogueclient_hud/textures/gui/title/panorama_1/2.png`, 1920x1080) with a slow pan and a dip to ebony black between them
(maths in `render/PanoramaLayout`, tested offline). The mixin config is `"required": false` with `require = 0`, so on a Minecraft
version where the target method differs the game still starts and simply keeps the vanilla panorama.
To check the target signature for a version:
    J=$(find ~/.gradle/caches/fabric-loom -name '*yarn*.jar' | grep -v sources | head -1)
    javap -p -cp "$J" net.minecraft.client.gui.RotatingCubeMapRenderer

## Main-menu title and quotes
`LogoDrawerMixin` replaces Minecraft's logo with the Rogue Client icon + name (`render/TitleArt`), and `SplashTextMixin` removes the
yellow splash. Under the title a random quote from `assets/rogueclient_hud/quotes.json` (a copy of the launcher's file, plus the
launcher's three extra quotes) is shown in italic bold, wrapped like the launcher. A new quote is picked each time the title
screen opens and every 30 s. Both mixins are fail-safe (`require = 0`): if a Minecraft version changes the target, the vanilla
logo simply stays.

Title font: JetBrains Mono Bold (the launcher's body font, OFL), defined in `assets/rogueclient_hud/font/title.json` (`size` sets the letter height).

## Adding a module
1. Extend `TextHudModule` (one or more lines), `IconTextHudModule` (icon + text) or `HudModule` (custom drawing).
2. Add options with `addOption(HudOption...)` (bool / int / choice / color) - they get UI, persistence and reset for free.
3. Need new game data? Add a default method to `HudContext` and implement it in `mc/McContext`.
4. `hud.register(new YourModule())` in `RogueHudClient`.

## Swapping into the launcher's modpack
    ./tools/install-into-pack.sh           # dry run
    ./tools/install-into-pack.sh --apply   # build, copy the jar, git rm the replaced HUD mods

## Buttons
`ButtonMixin` draws Minecraft buttons in the launcher style. Sliders, text fields and checkboxes stay vanilla.
