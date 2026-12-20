package com.plotmap.controller;

import com.plotmap.model.StyleConfig;
import com.plotmap.service.StyleManager;

import javafx.fxml.FXML;

import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.Locale;
import java.util.Objects;

public class StyleController {

    @FXML
    private ListView<StyleConfig> stylesList;

    @FXML
    private TextField typeField;

    @FXML
    private TextField genreField;

    @FXML
    private TextField iconField;

    @FXML
    private ColorPicker iconColorPicker;

    @FXML
    private ColorPicker labelColorPicker;

    @FXML
    private ImageView iconPreview;

    @FXML
    private Label labelPreview;

    @FXML
    private Button deleteButton;

    @FXML
    private TextField defaultIconField;

    @FXML
    private ColorPicker defaultIconColorPicker;

    @FXML
    private ColorPicker defaultLabelColorPicker;

    @FXML
    private ImageView defaultIconPreview;

    @FXML
    private Label defaultLabelPreview;

    @FXML
    private Label configurationStatus;

    private StyleManager styleManager;

    private String iconPath = "";
    private String defaultIconPath = "";

    private Path pendingIcon;
    private Path pendingDefaultIcon;

    private boolean savedChanges;

    @FXML
    private void initialize() {

        stylesList.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, previous, selected) -> {

                    deleteButton.setDisable(selected == null);

                    if (selected != null) {
                        displayStyle(selected);
                    }
                });

        iconColorPicker.valueProperty().addListener(
                (observable, previous, current) ->
                        refreshPreview()
        );

        labelColorPicker.valueProperty().addListener(
                (observable, previous, current) ->
                        refreshPreview()
        );

        defaultIconColorPicker.valueProperty().addListener(
                (observable, previous, current) ->
                        refreshDefaultPreview()
        );

        defaultLabelColorPicker.valueProperty().addListener(
                (observable, previous, current) ->
                        refreshDefaultPreview()
        );

        deleteButton.setDisable(true);
    }

    public void configure(StyleManager styleManager) {

        this.styleManager = Objects.requireNonNull(styleManager);

        refreshStylesList();

        newStyle();

        displayDefaultStyle();

        configurationStatus.setText(
                "Les préférences sont enregistrées localement."
        );
    }

    private void refreshStylesList() {

        stylesList.getItems().setAll(
                styleManager.getStyles()
        );

        stylesList.setPlaceholder(
                new Label("Aucun style personnalisé")
        );
    }

    @FXML
    private void newStyle() {

        stylesList.getSelectionModel().clearSelection();

        typeField.clear();
        genreField.clear();

        typeField.setEditable(true);
        genreField.setEditable(true);

        iconPath = "";
        pendingIcon = null;

        iconField.setText("Icône standard");

        StyleConfig defaultStyle =
                styleManager.getDefaultStyle();

        iconColorPicker.setValue(
                Color.web(defaultStyle.getIconColor())
        );

        labelColorPicker.setValue(
                Color.web(defaultStyle.getLabelColor())
        );

        deleteButton.setDisable(true);

        refreshPreview();
    }

    private void displayStyle(StyleConfig style) {

        typeField.setText(style.getType());
        genreField.setText(style.getGenre());

        typeField.setEditable(false);
        genreField.setEditable(false);

        pendingIcon = null;

        iconPath = style.getIconPath();

        iconField.setText(displayIconName(iconPath));

        iconColorPicker.setValue(
                Color.web(style.getIconColor())
        );

        labelColorPicker.setValue(
                Color.web(style.getLabelColor())
        );

        refreshPreview();
    }

    private void displayDefaultStyle() {

        StyleConfig style =
                styleManager.getDefaultStyle();

        pendingDefaultIcon = null;

        defaultIconPath = style.getIconPath();

        defaultIconField.setText(
                displayIconName(defaultIconPath)
        );

        defaultIconColorPicker.setValue(
                Color.web(style.getIconColor())
        );

        defaultLabelColorPicker.setValue(
                Color.web(style.getLabelColor())
        );

        refreshDefaultPreview();
    }

    @FXML
    private void chooseIcon() {

        Path selected = selectImage();

        if (selected != null) {

            pendingIcon = selected;

            iconField.setText(
                    selected.getFileName().toString()
            );

            refreshPreview();
        }
    }

    @FXML
    private void chooseDefaultIcon() {

        Path selected = selectImage();

        if (selected != null) {

            pendingDefaultIcon = selected;

            defaultIconField.setText(
                    selected.getFileName().toString()
            );

            refreshDefaultPreview();
        }
    }

    @FXML
    private void resetIcon() {

        iconPath = "";
        pendingIcon = null;

        iconField.setText("Icône standard");

        refreshPreview();
    }

    @FXML
    private void resetDefaultIcon() {

        defaultIconPath = "";
        pendingDefaultIcon = null;

        defaultIconField.setText("Icône standard");

        refreshDefaultPreview();
    }

    private Path selectImage() {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Sélectionner une icône");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Images PNG et JPEG",
                        "*.png",
                        "*.jpg",
                        "*.jpeg"
                )
        );

        File selected = chooser.showOpenDialog(getWindow());

        if (selected == null) {
            return null;
        }

        Path path = selected.toPath();

        try {

            loadImage(path);

            return path;

        } catch (IOException exception) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Image invalide",
                    exception.getMessage()
            );

            return null;
        }
    }

    @FXML
    private void saveStyle() {

        String type = typeField.getText().trim();

        String genre = genreField.getText().trim();

        if (type.isBlank() || genre.isBlank()) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Informations manquantes",
                    "Le type et le genre sont obligatoires."
            );

            return;
        }

        StyleConfig previous = findStyle(type, genre);

        StyleConfig selected =
                stylesList.getSelectionModel().getSelectedItem();

        if (previous != null && selected == null) {

            boolean confirmed = confirm(
                    "Style existant",
                    "Cette combinaison existe déjà. "
                            + "Souhaitez-vous remplacer son style ?"
            );

            if (!confirmed) {
                return;
            }
        }

        Path importedIcon = null;

        try {

            if (pendingIcon != null) {

                importedIcon =
                        styleManager.importIcon(pendingIcon);
            }

            String savedIconPath = importedIcon == null
                    ? iconPath
                    : importedIcon.toString();

            StyleConfig style = new StyleConfig(
                    type,
                    genre,
                    savedIconPath,
                    toHex(iconColorPicker.getValue()),
                    toHex(labelColorPicker.getValue())
            );

            loadImage(styleManager.resolveIcon(style));

            styleManager.addOrUpdateStyle(style);

            try {

                styleManager.saveStyles();

            } catch (IOException | RuntimeException exception) {

                if (previous == null) {

                    styleManager.removeStyle(type, genre);

                } else {

                    styleManager.addOrUpdateStyle(previous);
                }

                throw exception;
            }

            savedChanges = true;

            pendingIcon = null;

            refreshStylesList();

            stylesList.getSelectionModel().select(style);

            configurationStatus.setText(
                    "Style enregistré : " + type + " / " + genre
            );

        } catch (IOException | RuntimeException exception) {

            deleteUnusedIcon(importedIcon);

            showAlert(
                    Alert.AlertType.ERROR,
                    "Enregistrement impossible",
                    exception.getMessage()
            );
        }
    }

    @FXML
    private void deleteStyle() {

        StyleConfig selected =
                stylesList.getSelectionModel().getSelectedItem();

        if (selected == null) {
            return;
        }

        boolean confirmed = confirm(
                "Supprimer le style",
                "Supprimer la configuration "
                        + selected.getType()
                        + " / "
                        + selected.getGenre()
                        + " ?"
        );

        if (!confirmed) {
            return;
        }

        styleManager.removeStyle(
                selected.getType(),
                selected.getGenre()
        );

        try {

            styleManager.saveStyles();

            savedChanges = true;

            refreshStylesList();

            newStyle();

            configurationStatus.setText(
                    "Le style a été supprimé."
            );

        } catch (IOException | RuntimeException exception) {

            styleManager.addOrUpdateStyle(selected);

            refreshStylesList();

            stylesList.getSelectionModel().select(selected);

            showAlert(
                    Alert.AlertType.ERROR,
                    "Suppression impossible",
                    exception.getMessage()
            );
        }
    }

    @FXML
    private void saveDefaultStyle() {

        StyleConfig previous =
                styleManager.getDefaultStyle();

        Path importedIcon = null;

        try {

            if (pendingDefaultIcon != null) {

                importedIcon = styleManager.importIcon(
                        pendingDefaultIcon
                );
            }

            String savedIconPath = importedIcon == null
                    ? defaultIconPath
                    : importedIcon.toString();

            StyleConfig style = new StyleConfig(
                    "",
                    "",
                    savedIconPath,
                    toHex(defaultIconColorPicker.getValue()),
                    toHex(defaultLabelColorPicker.getValue())
            );

            loadImage(styleManager.resolveIcon(style));

            styleManager.setDefaultStyle(style);

            try {

                styleManager.saveStyles();

            } catch (IOException | RuntimeException exception) {

                styleManager.setDefaultStyle(previous);

                throw exception;
            }

            savedChanges = true;

            displayDefaultStyle();

            configurationStatus.setText(
                    "Le style par défaut a été enregistré."
            );

        } catch (IOException | RuntimeException exception) {

            deleteUnusedIcon(importedIcon);

            showAlert(
                    Alert.AlertType.ERROR,
                    "Enregistrement impossible",
                    exception.getMessage()
            );
        }
    }

    private StyleConfig findStyle(String type, String genre) {

        for (StyleConfig style : styleManager.getStyles()) {

            if (style.getType().trim().equalsIgnoreCase(type)
                    && style.getGenre().trim()
                    .equalsIgnoreCase(genre)) {

                return style;
            }
        }

        return null;
    }

    private void refreshPreview() {

        if (styleManager == null) {
            return;
        }

        updatePreview(
                iconPreview,
                labelPreview,
                iconPath,
                pendingIcon,
                iconColorPicker.getValue(),
                labelColorPicker.getValue()
        );
    }

    private void refreshDefaultPreview() {

        if (styleManager == null) {
            return;
        }

        updatePreview(
                defaultIconPreview,
                defaultLabelPreview,
                defaultIconPath,
                pendingDefaultIcon,
                defaultIconColorPicker.getValue(),
                defaultLabelColorPicker.getValue()
        );
    }

    private void updatePreview(
            ImageView imageView,
            Label label,
            String path,
            Path pending,
            Color iconColor,
            Color labelColor
    ) {

        if (iconColor == null || labelColor == null) {
            return;
        }

        label.setTextFill(
                Color.web(toHex(labelColor))
        );

        try {

            Path imagePath;

            if (pending != null) {

                imagePath = pending;

            } else {

                StyleConfig previewStyle =
                        new StyleConfig(
                                "",
                                "",
                                path,
                                toHex(iconColor),
                                toHex(labelColor)
                        );

                imagePath =
                        styleManager.resolveIcon(previewStyle);
            }

            Image image = loadImage(imagePath);

            imageView.setImage(
                    tintImage(image, iconColor)
            );

        } catch (IOException | RuntimeException exception) {

            imageView.setImage(null);
        }
    }

    private Image loadImage(Path path) throws IOException {

        if (!Files.isRegularFile(path)
                || !Files.isReadable(path)) {

            throw new IOException(
                    "L'image sélectionnée est inaccessible."
            );
        }

        Image image = new Image(
                path.toUri().toString(),
                96,
                96,
                true,
                true,
                false
        );

        if (image.isError()
                || image.getPixelReader() == null) {

            throw new IOException(
                    "Le fichier ne contient pas une image valide."
            );
        }

        return image;
    }

    private Image tintImage(Image image, Color tint) {

        int width = (int) image.getWidth();

        int height = (int) image.getHeight();

        WritableImage result =
                new WritableImage(width, height);

        PixelReader reader = image.getPixelReader();

        PixelWriter writer = result.getPixelWriter();

        for (int y = 0; y < height; y++) {

            for (int x = 0; x < width; x++) {

                Color original = reader.getColor(x, y);

                Color tinted = new Color(
                        original.getRed() * tint.getRed(),
                        original.getGreen() * tint.getGreen(),
                        original.getBlue() * tint.getBlue(),
                        original.getOpacity()
                );

                writer.setColor(x, y, tinted);
            }
        }

        return result;
    }

    private String toHex(Color color) {

        return String.format(
                Locale.ROOT,
                "#%02X%02X%02X",
                Math.round(color.getRed() * 255),
                Math.round(color.getGreen() * 255),
                Math.round(color.getBlue() * 255)
        );
    }

    private String displayIconName(String path) {

        if (path == null || path.isBlank()) {
            return "Icône standard";
        }

        return Path.of(path).getFileName().toString();
    }

    private void deleteUnusedIcon(Path path) {

        if (path == null) {
            return;
        }

        try {

            Files.deleteIfExists(path);

        } catch (IOException ignored) {
        }
    }

    public boolean hasSavedChanges() {

        return savedChanges;
    }

    @FXML
    private void closeWindow() {

        getWindow().hide();
    }

    private Window getWindow() {

        return stylesList.getScene().getWindow();
    }

    private boolean confirm(String title, String content) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        alert.initOwner(getWindow());

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);

        return alert.showAndWait()
                .orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void showAlert(
            Alert.AlertType type,
            String title,
            String content
    ) {

        Alert alert = new Alert(type);

        alert.initOwner(getWindow());

        alert.setTitle(title);
        alert.setHeaderText(null);

        alert.setContentText(
                content == null ? "Erreur inconnue." : content
        );

        alert.showAndWait();
    }
}