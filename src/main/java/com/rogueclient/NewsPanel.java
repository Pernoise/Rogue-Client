package com.rogueclient;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

public class NewsPanel extends VBox {

    private Label titleLabel;
    private VBox cards;

    public NewsPanel() {
        setPrefWidth(300);
        applyPanelStyle();
        setPadding(new Insets(20, 20, 20, 20));
        setSpacing(10);

        titleLabel = new Label("NEWS");
        applyTitleStyle();

        cards = new VBox(8);
        rebuildCards();

        ScrollPane scroll = new ScrollPane(cards);
        scroll.getStyleClass().add("rocket-scroll");
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, javafx.scene.layout.Priority.ALWAYS);

        getChildren().addAll(titleLabel, scroll);

        ThemeManager.addListener(() -> Platform.runLater(this::applyTheme));
    }

    private void applyPanelStyle() {
        setStyle(
            "-fx-background-color: " + ThemedStyles.newsBg() + "; " +
            "-fx-border-color: " + ThemedStyles.border() + "; -fx-border-width: 0 0 0 1;"
        );
    }

    private void applyTitleStyle() {
        titleLabel.setStyle("-fx-text-fill: " + ThemedStyles.text() + "; -fx-font-size: 9; -fx-font-family: '" + ThemedStyles.font() + "';");
    }

    private void applyTheme() {
        applyPanelStyle();
        applyTitleStyle();
        rebuildCards();
    }

    private void rebuildCards() {
        cards.getChildren().clear();
        cards.getChildren().addAll(
            newsCard("25/12/2026", "New Rogue HUD is now installed automatically on Minecraft 1.21.11."),
            newsCard("25/12/2026", "HUD modules include FPS, CPS, clock, keystrokes, coordinates, armor and potion effects."),
            newsCard("25/12/2026", "Press Right Shift in game to open the mod menu and drag your HUD with the layout editor."),
            newsCard("25/12/2026", "New title screen with JetBrains Mono and launcher-style buttons."),
            newsCard("25/12/2026", "Old HUD mods are removed automatically to prevent overlapping displays."),
            newsCard("25/12/2026", "Launcher customization: change colors and fonts with a live preview."),
            newsCard("17/08/2026", "Rogue Client is officially out of beta — v1.0 released."),
            newsCard("17/08/2026", "Full version support added: every Minecraft version from 1.21.3 through 26.2 is now playable."),
            newsCard("17/08/2026", "HUD management now built in."),
            newsCard("12/08/2026", "Instances now fully isolated: mods, config, and saves no longer shared between versions."),
            newsCard("12/08/2026", "Fixed Java version mismatch crash on Minecraft 26.2."),
            newsCard("12/08/2026", "Default modpack support: bundled mods/config auto-sync on launch for supported versions."),
            newsCard("12/08/2026", "Upload Log button added for sharing crash logs."),
            newsCard("12/08/2026", "Copy Log button added to the Logs window."),
            newsCard("12/08/2026", "Launch log now detects common crashes (GPU driver, mismatched OptiFine) and shows a plain-language tip."),
            newsCard("12/08/2026", "Skin & Cape manager added: view and equip owned skins/capes from the launcher."),
            newsCard("12/08/2026", "Account tokens now encrypted at rest."),
            newsCard("12/08/2026", "1.8.9 added to the version list; loader is now chosen automatically per version."),
            newsCard("08/07/2026", "Microsoft login now working via browser OAuth flow."),
            newsCard("08/07/2026", "New launcher icon."),
            newsCard("06/07/2026", "Account avatar and username shown in left panel."),
            newsCard("06/07/2026", "Maximize button added to title bar."),
            newsCard("05/07/2026", "Discord RPC now working on Windows via named pipes."),
            newsCard("04/07/2026", "Store button removed."),
            newsCard("03/07/2026", "Windows installer with desktop shortcut support."),
            newsCard("03/07/2026", "Custom branded installer via Inno Setup."),
            newsCard("30/06/2026", "Live launch log window added."),
            newsCard("30/06/2026", "Memory leak fix, launcher closes when Minecraft exits."),
            newsCard("28/06/2026", "Custom title bar replacing system default."),
            newsCard("28/06/2026", "Hardcoded Java paths removed, works with any Java."),
            newsCard("28/06/2026", "Auto-detects platform for correct JavaFX natives."),
            newsCard("28/06/2026", "Linux AppImage build available."),
            newsCard("18/05/2026", "Rogue Client is now open for BETA testing."),
            newsCard("18/05/2026", "We want your feedback. Open a ticket on GitHub if you encounter any bugs."),
            newsCard("17/05/2026", "Ely.by authentication fully working."),
            newsCard("17/05/2026", "Discord RPC connected."),
            newsCard("17/05/2026", "Fabric loader support added."),
            newsCard("17/05/2026", "Forge 1.8.9 toggle added."),
            newsCard("17/05/2026", "Settings panel live, Java args and RAM allocation."),
            newsCard("17/05/2026", "Splash screen on launch."),
            newsCard("17/05/2026", "Account switcher with logout support."),
            newsCard("17/05/2026", "Version selector 1.19 to 26.1.2."),
                newsCard("17/05/2026", "Java path override in settings."),
                newsCard("14/9/2026", "Added a new screwdriver graphic to the settings panel. The devtools menu is now hidden on default."),
                newsCard("16/09/2026", "Turned the RAM Value text into an input field for more specificity.")
        );
    }

    private VBox newsCard(String date, String text) {
        VBox card = new VBox(4);
        card.setStyle(
            "-fx-border-color: " + ThemedStyles.border() + "; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 10;"
        );

        Label dateLabel = new Label(date);
        dateLabel.setStyle("-fx-text-fill: " + ThemedStyles.text() + "; -fx-font-size: 10; -fx-font-family: '" + ThemedStyles.font() + "';");

        Label textLabel = new Label(text);
        textLabel.setStyle("-fx-text-fill: " + ThemedStyles.text() + "; -fx-font-size: 11; -fx-font-family: '" + ThemedStyles.font() + "';");
        textLabel.setWrapText(true);

        card.getChildren().addAll(dateLabel, textLabel);
        return card;
    }
}
