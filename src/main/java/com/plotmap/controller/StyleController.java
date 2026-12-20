package com.plotmap.controller;

import com.plotmap.model.StyleConfig;
import com.plotmap.service.StyleManager;
import com.plotmap.util.Icons;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;

public class StyleController {
    @FXML private BorderPane root;
    @FXML private StackPane headerIcon;
    @FXML private Label headerSubtitle, styleCount, editorTitle, configurationStatus;
    @FXML private TabPane tabs;
    @FXML private Tab customTab, defaultTab;
    @FXML private ScrollPane customScroll;
    @FXML private GridPane customGrid;
    @FXML private VBox listCard, customEditor;
    @FXML private ListView<StyleConfig> stylesList;
    @FXML private TextField typeField, genreField, iconField, defaultIconField;
    @FXML private ColorPicker iconColorPicker, labelColorPicker, defaultIconColorPicker, defaultLabelColorPicker;
    @FXML private Label iconHex, labelHex, defaultIconHex, defaultLabelHex, labelPreview, defaultLabelPreview;
    @FXML private ImageView iconPreview, defaultIconPreview;
    @FXML private Button newButton, deleteButton, chooseIconButton, resetIconButton,
            chooseDefaultIconButton, resetDefaultIconButton, closeButton, saveButton;

    private StyleManager manager;
    private StyleConfig selected;
    private String customPath = "", defaultPath = "";
    private Path pendingCustom, pendingDefault;
    private boolean updating, customDirty, defaultDirty, savedChanges;
    private Image customImage, defaultImage;
    private Boolean compactLayout;

    @FXML
    private void initialize() {
        headerIcon.getChildren().setAll(Icons.logo(40, false));
        graphic(chooseIconButton, Icons.Type.FOLDER);
        graphic(chooseDefaultIconButton, Icons.Type.FOLDER);
        graphic(resetIconButton, Icons.Type.PIN);
        graphic(resetDefaultIconButton, Icons.Type.PIN);
        graphic(saveButton, Icons.Type.CHECK);
        customTab.setGraphic(Icons.image(Icons.Type.STYLES, 20));
        defaultTab.setGraphic(Icons.image(Icons.Type.PIN, 20));
        stylesList.setPlaceholder(new Label("Aucun style personnalisé"));
        stylesList.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(StyleConfig style, boolean empty) {
                super.updateItem(style, empty);
                if (empty || style == null) { setText(null); setGraphic(null); return; }
                Label name = new Label(style.getType());
                name.getStyleClass().add("pm-style-list-name");
                name.setWrapText(true);
                Label genre = new Label(style.getGenre());
                genre.getStyleClass().add("pm-style-muted");
                genre.setWrapText(true);
                Region swatch = new Region();
                swatch.setMinSize(12, 12); swatch.setPrefSize(12, 12); swatch.setMaxSize(12, 12);
                swatch.setStyle("-fx-background-color: " + style.getIconColor() + "; -fx-background-radius: 8;");
                VBox text = new VBox(3, name, genre);
                text.setMinWidth(0); HBox.setHgrow(text, Priority.ALWAYS);
                HBox line = new HBox(9, swatch, text);
                line.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                setText(null); setGraphic(line);
            }
        });
        stylesList.getSelectionModel().selectedItemProperty().addListener((obs, before, after) -> {
            if (updating || manager == null) return;
            if (customDirty && !confirm("Modifications non enregistrées", "Abandonner les changements de ce style ?")) {
                updating = true;
                if (before == null) stylesList.getSelectionModel().clearSelection();
                else stylesList.getSelectionModel().select(before);
                updating = false;
                return;
            }
            loadCustom(after);
        });
        typeField.textProperty().addListener((o,a,b) -> changed(false));
        genreField.textProperty().addListener((o,a,b) -> changed(false));
        iconColorPicker.valueProperty().addListener((o,a,b) -> changed(false));
        labelColorPicker.valueProperty().addListener((o,a,b) -> changed(false));
        defaultIconColorPicker.valueProperty().addListener((o,a,b) -> changed(true));
        defaultLabelColorPicker.valueProperty().addListener((o,a,b) -> changed(true));
        tabs.getSelectionModel().selectedItemProperty().addListener((o,a,b) -> updateState());
        customScroll.viewportBoundsProperty().addListener((o,a,b) -> layout(b));
        root.heightProperty().addListener((o,a,b) -> {
            boolean show = b.doubleValue() >= 430;
            headerSubtitle.setVisible(show); headerSubtitle.setManaged(show);
        });
        root.sceneProperty().addListener((o,a,b) -> {
            if (b != null) {
                b.windowProperty().addListener((w,old,window) -> installClosePolicy(window));
                installClosePolicy(b.getWindow());
            }
        });
        updateState();
    }

    public void configure(StyleManager styleManager) {
        manager = styleManager;
        refreshList(null);
        loadCustom(null);
        loadDefault();
        installStandardGraphics();
        layout(customScroll.getViewportBounds());
        updateState();
    }

    public boolean hasSavedChanges() { return savedChanges; }

    private void layout(Bounds bounds) {
        boolean compact = bounds.getWidth() > 0 && bounds.getWidth() < 660;
        if (compactLayout != null && compactLayout == compact) return;
        compactLayout = compact;
        customGrid.getColumnConstraints().clear();
        ColumnConstraints first = new ColumnConstraints();
        first.setMinWidth(0);
        if (compact) {
            first.setPercentWidth(100);
            customGrid.getColumnConstraints().add(first);
            GridPane.setConstraints(listCard, 0, 0);
            GridPane.setConstraints(customEditor, 0, 1);
            stylesList.setPrefHeight(145);
        } else {
            first.setPercentWidth(31);
            ColumnConstraints second = new ColumnConstraints();
            second.setPercentWidth(69); second.setMinWidth(0);
            customGrid.getColumnConstraints().addAll(first, second);
            GridPane.setConstraints(listCard, 0, 0);
            GridPane.setConstraints(customEditor, 1, 0);
            stylesList.setPrefHeight(300);
        }
    }

    private void graphic(Button button, Icons.Type type) { button.setGraphic(Icons.image(type, 20)); }

    private void installStandardGraphics() {
        try {
            Image standard = tint(readImage(manager.getStandardIcon()), Color.web("#245EDB"));
            resetIconButton.setGraphic(markerGraphic(standard));
            resetDefaultIconButton.setGraphic(markerGraphic(standard));
            defaultTab.setGraphic(markerGraphic(standard));
        } catch (IOException ignored) { }
    }

    private ImageView markerGraphic(Image image) {
        ImageView view = new ImageView(image);
        view.setFitWidth(20); view.setFitHeight(20); view.setPreserveRatio(true);
        view.setSmooth(true); view.setMouseTransparent(true);
        return view;
    }

    private void installClosePolicy(Window window) {
        if (window == null || Boolean.TRUE.equals(window.getProperties().get("plotmap.style.close"))) return;
        window.getProperties().put("plotmap.style.close", true);
        window.addEventHandler(WindowEvent.WINDOW_CLOSE_REQUEST, event -> {
            if (!canClose()) event.consume();
        });
    }

    private void refreshList(StyleConfig select) {
        updating = true;
        stylesList.getItems().setAll(manager.getStyles());
        if (select == null) stylesList.getSelectionModel().clearSelection();
        else stylesList.getSelectionModel().select(select);
        styleCount.setText(stylesList.getItems().size() + " style(s)");
        updating = false;
    }

    private void loadCustom(StyleConfig style) {
        updating = true;
        selected = style;
        StyleConfig base = style == null ? manager.getDefaultStyle() : style;
        editorTitle.setText(style == null ? "Nouveau style" : "Modifier le style");
        typeField.setText(style == null ? "" : style.getType());
        genreField.setText(style == null ? "" : style.getGenre());
        typeField.setEditable(style == null); genreField.setEditable(style == null);
        pendingCustom = null;
        customPath = base.getIconPath();
        iconColorPicker.setValue(Color.web(base.getIconColor()));
        labelColorPicker.setValue(Color.web(base.getLabelColor()));
        customDirty = false;
        loadIcon(false);
        updating = false;
        updateState();
    }

    private void loadDefault() {
        updating = true;
        StyleConfig style = manager.getDefaultStyle();
        pendingDefault = null;
        defaultPath = style.getIconPath();
        defaultIconColorPicker.setValue(Color.web(style.getIconColor()));
        defaultLabelColorPicker.setValue(Color.web(style.getLabelColor()));
        defaultDirty = false;
        loadIcon(true);
        updating = false;
        updateState();
    }

    @FXML private void newStyle() {
        if (manager == null) return;
        if (customDirty && !confirm("Modifications non enregistrées", "Abandonner les changements de ce style ?")) return;
        updating = true; stylesList.getSelectionModel().clearSelection(); updating = false;
        loadCustom(null);
        typeField.requestFocus();
    }

    @FXML private void chooseIcon() { choose(false); }
    @FXML private void chooseDefaultIcon() { choose(true); }
    @FXML private void resetIcon() { reset(false); }
    @FXML private void resetDefaultIcon() { reset(true); }

    private void choose(boolean defaults) {
        if (manager == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choisir une icône cartographique");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images PNG", "*.png", "*.PNG"),
                new FileChooser.ExtensionFilter("Autres images", "*.jpg", "*.jpeg", "*.bmp", "*.gif", "*.JPG", "*.JPEG", "*.BMP", "*.GIF"));
        File file = chooser.showOpenDialog(root.getScene().getWindow());
        if (file == null) return;
        try {
            Path path = file.toPath();
            validateImage(path);
            Image image = readImage(path);
            if (defaults) { pendingDefault = path; defaultImage = image; }
            else { pendingCustom = path; customImage = image; }
            setIconName(defaults, path, false);
            changed(defaults);
        } catch (IOException | RuntimeException error) {
            alert(Alert.AlertType.ERROR, "Image non valide", error.getMessage());
        }
    }

    private void reset(boolean defaults) {
        if (manager == null) return;
        if (defaults) { pendingDefault = null; defaultPath = ""; }
        else { pendingCustom = null; customPath = ""; }
        loadIcon(defaults);
        changed(defaults);
    }

    private void validateImage(Path path) throws IOException {
        if (Files.size(path) > 20L * 1024 * 1024) throw new IOException("L’image dépasse 20 Mo.");
        try (ImageInputStream input = ImageIO.createImageInputStream(path.toFile())) {
            if (input == null) throw new IOException("Image illisible.");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Format d’image non pris en charge.");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || width > 4096 || height > 4096)
                    throw new IOException("Dimensions maximales : 4096 × 4096 pixels.");
            } finally { reader.dispose(); }
        }
    }

    private Image readImage(Path path) throws IOException {
        Image image = new Image(path.toUri().toString(), 128, 128, true, true);
        if (image.isError() || image.getPixelReader() == null) throw new IOException("Impossible de lire cette image.");
        return image;
    }

    private void loadIcon(boolean defaults) {
        String path = defaults ? defaultPath : customPath;
        Path pending = defaults ? pendingDefault : pendingCustom;
        Path actual = null;
        try {
            actual = pending != null ? pending : path.isBlank() ? manager.getStandardIcon() : Path.of(path);
            Image image = readImage(actual);
            if (defaults) defaultImage = image; else customImage = image;
            setIconName(defaults, actual, actual.toAbsolutePath().normalize().equals(manager.getStandardIcon()));
        } catch (IOException | RuntimeException error) {
            if (defaults) defaultImage = null; else customImage = null;
            TextField field = defaults ? defaultIconField : iconField;
            field.setText("Icône indisponible — choisir une image");
            field.setTooltip(actual == null ? null : new Tooltip(actual.toString()));
        }
        updatePreview(defaults);
    }

    private void setIconName(boolean defaults, Path path, boolean standard) {
        TextField field = defaults ? defaultIconField : iconField;
        field.setText(standard ? "Marqueur standard Plot Map (PNG)" : path.getFileName().toString());
        field.setTooltip(new Tooltip(path.toString()));
    }

    private void changed(boolean defaults) {
        if (updating || manager == null) return;
        if (defaults) defaultDirty = true; else customDirty = true;
        updatePreview(defaults);
        updateState();
    }

    private void updatePreview(boolean defaults) {
        Color marker = color(defaults ? defaultIconColorPicker : iconColorPicker, "#2563EB");
        Color label = color(defaults ? defaultLabelColorPicker : labelColorPicker, "#334155");
        (defaults ? defaultIconHex : iconHex).setText(hex(marker));
        (defaults ? defaultLabelHex : labelHex).setText(hex(label));
        (defaults ? defaultLabelPreview : labelPreview).setStyle("-fx-text-fill: " + hex(label) + ";");
        (defaults ? defaultLabelPreview : labelPreview).setText("Nom du point");
        Image image = defaults ? defaultImage : customImage;
        ImageView view = defaults ? defaultIconPreview : iconPreview;
        if (image == null) { view.setImage(null); return; }
        view.setImage(tint(image, marker));
    }

    private Image tint(Image image, Color marker) {
        int w = (int)image.getWidth(), h = (int)image.getHeight();
        WritableImage tinted = new WritableImage(w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            Color p = image.getPixelReader().getColor(x, y);
            tinted.getPixelWriter().setColor(x, y, new Color(p.getRed()*marker.getRed(),
                    p.getGreen()*marker.getGreen(), p.getBlue()*marker.getBlue(), p.getOpacity()));
        }
        return tinted;
    }

    private static Color color(ColorPicker picker, String fallback) {
        return picker.getValue() == null ? Color.web(fallback) : picker.getValue();
    }
    private static String hex(Color color) {
        return String.format(Locale.ROOT, "#%02X%02X%02X", Math.round(color.getRed()*255),
                Math.round(color.getGreen()*255), Math.round(color.getBlue()*255));
    }
    private static String normalize(String s) { return s == null ? "" : s.trim().toLowerCase(Locale.ROOT); }

    @FXML private void saveCurrent() {
        if (manager == null) return;
        if (tabs.getSelectionModel().getSelectedItem() == defaultTab) saveDefaultStyle();
        else saveStyle();
    }

    private void saveStyle() {
        String type = typeField.getText().trim(), genre = genreField.getText().trim();
        if (type.isBlank() || genre.isBlank()) {
            alert(Alert.AlertType.WARNING, "Champs obligatoires", "Renseignez le type et le genre."); return;
        }
        StyleConfig previous = manager.getStyles().stream().filter(s -> normalize(s.getType()).equals(normalize(type))
                && normalize(s.getGenre()).equals(normalize(genre))).findFirst().orElse(null);
        if (selected == null && previous != null && !confirm("Style déjà existant", "Remplacer le style « " + previous + " » ?")) return;
        Path imported = null;
        StyleConfig replacement = null;
        try {
            if (pendingCustom != null) { validateImage(pendingCustom); imported = manager.importIcon(pendingCustom); }
            replacement = new StyleConfig(type, genre, imported == null ? customPath : imported.toString(),
                    hex(color(iconColorPicker, "#2563EB")), hex(color(labelColorPicker, "#334155")));
            manager.resolveIcon(replacement);
            manager.addOrUpdateStyle(replacement);
            manager.saveStyles();
        } catch (IOException | RuntimeException error) {
            if (replacement != null) {
                if (previous == null) manager.removeStyle(type, genre); else manager.addOrUpdateStyle(previous);
            }
            deleteImported(imported);
            alert(Alert.AlertType.ERROR, "Enregistrement impossible", error.getMessage()); return;
        }
        savedChanges = true;
        refreshList(replacement); loadCustom(replacement);
        configurationStatus.setText("Style enregistré.");
    }

    private void saveDefaultStyle() {
        StyleConfig previous = manager.getDefaultStyle();
        Path imported = null;
        try {
            if (pendingDefault != null) { validateImage(pendingDefault); imported = manager.importIcon(pendingDefault); }
            StyleConfig replacement = new StyleConfig("", "", imported == null ? defaultPath : imported.toString(),
                    hex(color(defaultIconColorPicker, "#2563EB")), hex(color(defaultLabelColorPicker, "#334155")));
            manager.resolveIcon(replacement);
            manager.setDefaultStyle(replacement);
            manager.saveStyles();
        } catch (IOException | RuntimeException error) {
            manager.setDefaultStyle(previous); deleteImported(imported);
            alert(Alert.AlertType.ERROR, "Enregistrement impossible", error.getMessage()); return;
        }
        savedChanges = true;
        loadDefault();
        configurationStatus.setText("Style par défaut enregistré.");
    }

    @FXML private void deleteStyle() {
        if (manager == null || selected == null) return;
        StyleConfig previous = selected;
        if (!confirm("Supprimer le style", "Supprimer « " + previous + " » ? Les points concernés utiliseront le style par défaut.")) return;
        manager.removeStyle(previous.getType(), previous.getGenre());
        try { manager.saveStyles(); }
        catch (IOException | RuntimeException error) {
            manager.addOrUpdateStyle(previous); alert(Alert.AlertType.ERROR, "Suppression impossible", error.getMessage()); return;
        }
        savedChanges = true;
        refreshList(null); loadCustom(null);
        configurationStatus.setText("Style supprimé.");
    }

    private void deleteImported(Path file) {
        if (file != null) try { Files.deleteIfExists(file); } catch (IOException ignored) { }
    }

    private void updateState() {
        boolean defaults = tabs.getSelectionModel().getSelectedItem() == defaultTab;
        boolean dirty = defaults ? defaultDirty : customDirty;
        deleteButton.setDisable(selected == null);
        saveButton.setDisable(manager == null || !dirty);
        saveButton.setText(defaults ? "Enregistrer le style par défaut" : "Enregistrer le style");
        configurationStatus.setText(customDirty || defaultDirty ? "Modifications non enregistrées" : "Prêt");
    }

    private boolean canClose() {
        return !(customDirty || defaultDirty) || confirm("Modifications non enregistrées", "Fermer sans enregistrer les changements restants ?");
    }

    @FXML private void closeWindow() {
        if (canClose()) ((Stage) root.getScene().getWindow()).hide();
    }

    private boolean confirm(String title, String message) {
        return dialog(Alert.AlertType.CONFIRMATION, title, message).showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
    private void alert(Alert.AlertType type, String title, String message) {
        dialog(type, title, message).showAndWait();
    }
    private Alert dialog(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.initOwner(root.getScene().getWindow());
        alert.setTitle("Plot Map");
        alert.setHeaderText(title);
        alert.setContentText(message == null ? "Une erreur est survenue." : message);
        alert.setGraphic(Icons.image(type == Alert.AlertType.ERROR ? Icons.Type.ERROR
                : type == Alert.AlertType.WARNING ? Icons.Type.WARNING : Icons.Type.INFO, 36));
        return alert;
    }
}
