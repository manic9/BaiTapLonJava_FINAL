package com.esports.manager.util;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.ColorPicker;
import javafx.stage.Window;
import javafx.collections.ListChangeListener;

import java.util.Objects;

/** Applies the app stylesheet to the ColorPicker's separate popup scene. */
public final class ColorPickerStyler {
    private static final String CSS_PATH = "/com/esports/manager/css/dark-theme.css";

    private ColorPickerStyler() {}

    public static void apply(ColorPicker picker) {
        String stylesheet = Objects.requireNonNull(
                ColorPickerStyler.class.getResource(CSS_PATH), CSS_PATH).toExternalForm();
        ListChangeListener<Window> popupListener = change ->
                Platform.runLater(() -> stylePopupScenes(stylesheet));
        boolean[] wasAttachedToScene = {false};
        Window.getWindows().addListener(popupListener);
        picker.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                wasAttachedToScene[0] = true;
            } else if (wasAttachedToScene[0]) {
                Window.getWindows().removeListener(popupListener);
            }
        });
        picker.setOnShown(event -> Platform.runLater(() -> stylePopupScenes(stylesheet)));
    }

    private static void stylePopupScenes(String stylesheet) {
        for (Window window : Window.getWindows()) {
            Scene scene = window.getScene();
            if (scene == null || !isColorPickerPopup(scene)) continue;
            if (!scene.getStylesheets().contains(stylesheet)) {
                scene.getStylesheets().add(stylesheet);
            }
        }
    }

    private static boolean isColorPickerPopup(Scene scene) {
        var root = scene.getRoot();
        return root.getStyleClass().contains("color-palette")
                || root.getStyleClass().contains("custom-color-dialog")
                || root.lookup(".color-palette") != null
                || root.lookup(".custom-color-dialog") != null;
    }
}
