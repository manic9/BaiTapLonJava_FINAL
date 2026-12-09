package com.esports.manager.util;

import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;

import java.util.Objects;

/** Applies the application theme to JavaFX popup scenes. */
public final class ContextMenuStyler {
    private static final String CSS_PATH = "/com/esports/manager/css/dark-theme.css";

    private ContextMenuStyler() {}

    public static void apply(ContextMenu menu) {
        if (!menu.getStyleClass().contains("context-menu-dark")) {
            menu.getStyleClass().add("context-menu-dark");
        }
        String stylesheet = Objects.requireNonNull(
                ContextMenuStyler.class.getResource(CSS_PATH), CSS_PATH).toExternalForm();
        menu.setOnShowing(event -> attachStylesheet(menu, stylesheet));
        menu.setOnShown(event -> attachStylesheet(menu, stylesheet));
    }

    private static void attachStylesheet(ContextMenu menu, String stylesheet) {
        Scene popupScene = menu.getScene();
        if (popupScene != null && !popupScene.getStylesheets().contains(stylesheet)) {
            popupScene.getStylesheets().add(stylesheet);
        }
    }
}
