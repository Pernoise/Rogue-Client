# Rogue Client HUD (Fabric mod)

Standalone Gradle project, deliberately NOT part of the launcher build (it needs Fabric Loom and a
Minecraft toolchain). Its jar goes into `src/main/resources/defaultmodpack/<mcVersion>/mods/`.

## Build (needs internet for Fabric/Mojang)
    ./gradlew build        # -> build/libs/RogueClient-HUD-0.1.0+mc1.21.11.jar
    ./gradlew runClient    # test in a dev client

Verify `yarn_mappings`, `loader_version` and `loom_version` in gradle.properties at https://fabricmc.net/develop/.

## Offline logic tests (JDK + Gson only, no Minecraft)
    javac -cp gson.jar -d out $(find src/main/java -path '*mc*' -prune -o -name '*.java' -print) tools/*.java
    for t in CoreSmokeTest ConfigSmokeTest MenuSmokeTest; do java -cp out:gson.jar $t; done

## Layout
    style/   StyleKey, StyleValues, HudStyle (global -> override resolution), HudTheme, HudColors
    core/    HudModule, TextHudModule, HudOption, HudManager, ClickTracker, HudCanvas/HudContext interfaces
    render/  HudPanel (shared background/border/shadow/rounded corners)
    ui/      MenuController (sidebar + pages), Ui (immediate-mode widgets), StyleEditor, ClientPage,
             SettingsPage, AboutPage, LinksPage, LayoutEditor (drag/snap/scale) - pure Java
    config/  HudConfig (+ migrations): config/rogueclient/hud.json
    modules/ FpsModule, CpsModule, ClockModule
    mc/      Minecraft-version-specific code only: McCanvas, McContext, RogueHudClient,
             RogueMenuScreen (thin Screen adapter), MenuKey (Right Shift polling), BrowserOpener
