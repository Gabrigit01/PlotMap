package com.plotmap.controller;

import com.plotmap.model.PointData;
import com.plotmap.service.ExcelReader;
import com.plotmap.service.KMLGenerator;
import com.plotmap.service.StyleManager;
import com.plotmap.util.Icons;
import com.plotmap.util.WindowLayout;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class MainController {

    @FXML private BorderPane workspaceRoot;
    @FXML private VBox sidebar;
    @FXML private TextField sourceField;
    @FXML private TextField destinationField;
    @FXML private Label pageTitle;
    @FXML private Label pageSubtitle;
    @FXML private Label statusLabel;
    @FXML private Label statusDot;
    @FXML private Label pointsLabel;
    @FXML private Label stylesLabel;
    @FXML private Label mapStatus;
    @FXML private Button importButton;
    @FXML private Button destinationButton;
    @FXML private Button generateButton;
    @FXML private Button configureStylesButton;
    @FXML private Button navImport;
    @FXML private Button navData;
    @FXML private Button navMap;
    @FXML private Button navStyles;
    @FXML private Button navExport;
    @FXML private MenuItem configureStylesMenuItem;
    @FXML private ProgressIndicator progressIndicator;
    @FXML private TableView<PointData> pointsTable;
    @FXML private TableColumn<PointData, String> nameColumn;
    @FXML private TableColumn<PointData, Double> longitudeColumn;
    @FXML private TableColumn<PointData, Double> latitudeColumn;
    @FXML private TableColumn<PointData, String> descriptionColumn;
    @FXML private TableColumn<PointData, String> typeColumn;
    @FXML private TableColumn<PointData, String> genreColumn;
    @FXML private TableColumn<PointData, String> info1Column;
    @FXML private TableColumn<PointData, String> info2Column;
    @FXML private TabPane previewTabs;
    @FXML private Tab mapTab;
    @FXML private WebView mapWebView;

    private final ExcelReader excelReader = new ExcelReader();
    private final KMLGenerator kmlGenerator = new KMLGenerator();
    private StyleManager styleManager;
    private MapController mapController;
    private List<PointData> points = List.of();
    private Path sourceFile;
    private Path destinationFile;
    private boolean busy;
    private boolean preferencesLoadFailed;

    @FXML
    private void initialize() {
        sidebar.prefWidthProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(190, Math.min(300, workspaceRoot.getWidth() * 0.195)),
                workspaceRoot.widthProperty()));
        configureTable();
        initializeStyles();
        mapController = new MapController(mapWebView, mapStatus, this::openStyles);
        refreshMap();
        previewTabs.getSelectionModel().selectedItemProperty().addListener(
                (obs, previous, selected) -> updateNavigation());
        openMap();
        updateNavigation();
        refreshStyles();
        updatePointCount();
        updateControls();
    }

    private void updateNavigation() {
        boolean mapSelected = previewTabs.getSelectionModel().getSelectedItem() == mapTab;
        navData.getStyleClass().remove("nav-active");
        navMap.getStyleClass().remove("nav-active");
        if (mapSelected) {
            navMap.getStyleClass().add("nav-active");
            pageTitle.setText("Espace cartographique");
            pageSubtitle.setText("Visualisez vos données avant de les exporter.");
        } else {
            navData.getStyleClass().add("nav-active");
            pageTitle.setText("Données Excel");
            pageSubtitle.setText("Consultez les informations géographiques importées.");
        }
        if (mapController != null) mapController.setActive(mapSelected);
    }

    private void initializeStyles() {
        try {
            styleManager = new StyleManager();
            try {
                styleManager.loadStyles();
                preferencesLoadFailed = false;
                setStatus("Prêt", false);
            } catch (IOException exception) {
                preferencesLoadFailed = true;
                setStatus("Styles par défaut", true);
                Platform.runLater(() -> showAlert(Alert.AlertType.WARNING, "Préférences",
                        "Impossible de charger les styles enregistrés.", exception.getMessage()));
            }
        } catch (IOException exception) {
            setStatus("Styles indisponibles", true);
            Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Initialisation",
                    "Impossible d'initialiser les styles.", exception.getMessage()));
        }
    }

    private void refreshMap() {
        if (mapController != null) mapController.update(points, styleManager);
    }

    private void configureTable() {
        nameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getName()));
        longitudeColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getLongitude()));
        latitudeColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getLatitude()));
        descriptionColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getDescription()));
        typeColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getType()));
        genreColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getGenre()));
        info1Column.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getInfo1()));
        info2Column.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getInfo2()));
        pointsTable.setPlaceholder(new Label("Importez un fichier Excel pour afficher vos données."));
    }

    @FXML
    private void openData() {
        previewTabs.getSelectionModel().selectFirst();
    }

    @FXML
    private void openMap() {
        previewTabs.getSelectionModel().select(mapTab);
    }

    @FXML
    private void importExcel() {
        if (busy) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Importer un fichier Excel");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Fichiers Excel (*.xls, *.xlsx)", "*.xls", "*.xlsx"));
        File selected = chooser.showOpenDialog(getWindow());
        if (selected == null) return;
        Path path = selected.toPath().toAbsolutePath().normalize();
        Task<List<PointData>> task = new Task<>() {
            @Override
            protected List<PointData> call() throws Exception {
                return excelReader.read(path);
            }
        };
        executeTask(task, "Importation...", imported -> {
            points = List.copyOf(imported);
            sourceFile = path;
            sourceField.setText(path.getFileName().toString());
            sourceField.setTooltip(new Tooltip(path.toString()));
            pointsTable.getItems().setAll(points);
            updatePointCount();
            refreshMap();
            openMap();
            setStatus("Prêt", false);
        }, "Erreur d'importation");
    }

    private void updatePointCount() {
        int count = points.size();
        pointsLabel.getStyleClass().remove("badge-ready");
        if (count > 0) {
            pointsLabel.setText("✓  " + count + (count == 1 ? " point importé" : " points importés"));
            pointsLabel.getStyleClass().add("badge-ready");
        } else pointsLabel.setText("0 point");
    }

    @FXML
    private void chooseDestination() {
        if (busy) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Enregistrer le fichier KML");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fichiers KML (*.kml)", "*.kml"));
        if (sourceFile != null) {
            String filename = sourceFile.getFileName().toString();
            int index = filename.lastIndexOf('.');
            if (index > 0) filename = filename.substring(0, index);
            chooser.setInitialFileName(filename + ".kml");
        } else chooser.setInitialFileName("plotmap.kml");
        File selected = chooser.showSaveDialog(getWindow());
        if (selected == null) return;
        Path path = selected.toPath();
        if (!path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".kml")) {
            path = path.resolveSibling(path.getFileName() + ".kml");
        }
        destinationFile = path.toAbsolutePath().normalize();
        destinationField.setText(destinationFile.getFileName().toString());
        destinationField.setTooltip(new Tooltip(destinationFile.toString()));
        setStatus("Destination prête", false);
        updateControls();
    }

    @FXML
    private void generateKml() {
        if (busy || points.isEmpty() || sourceFile == null || destinationFile == null || styleManager == null) return;
        Path output = destinationFile;
        if (Files.isDirectory(output)) {
            showAlert(Alert.AlertType.ERROR, "Destination incorrecte", "La destination doit être un fichier KML.", output.toString());
            return;
        }
        if (Files.exists(output) && !confirm("Remplacer le fichier", "Un fichier KML existe déjà.",
                "Souhaitez-vous le remplacer ?")) return;
        List<PointData> data = List.copyOf(points);
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                kmlGenerator.generate(data, styleManager, output);
                return null;
            }
        };
        executeTask(task, "Exportation...", result -> {
            setStatus("Exportation réussie", false);
            Alert alert = createAlert(Alert.AlertType.INFORMATION, "Exportation réussie",
                    data.size() + " point(s) exporté(s).", "Fichier :\n" + output
                            + "\n\nConservez le dossier d'images associé au fichier KML.");
            alert.setGraphic(Icons.image(Icons.Type.SUCCESS, 36));
            alert.showAndWait();
        }, "Erreur de génération");
    }

    @FXML
    private void openStyles() {
        if (busy || styleManager == null) return;
        if (preferencesLoadFailed && !confirm("Préférences", "Les anciennes préférences sont illisibles.",
                "L'enregistrement de nouveaux styles pourra remplacer les anciennes préférences.\n\nContinuer ?")) return;
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/plotmap/view/styles-view.fxml"));
            Parent root = loader.load();
            StyleController controller = loader.getController();
            controller.configure(styleManager);

            Stage stage = new Stage();
            Window owner = getWindow();
            stage.setTitle("Plot Map — Styles cartographiques");
            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);
            stage.getIcons().add(Icons.applicationIcon());
            stage.setResizable(true);
            stage.setScene(WindowLayout.secondaryScene(root));
            WindowLayout.fit(stage, owner, 940, 760, 420, 320);
            stage.showAndWait();

            refreshStyles();
            if (controller.hasSavedChanges()) {
                preferencesLoadFailed = false;
                refreshMap();
                setStatus("Styles actualisés", false);
            }
            updateControls();
        } catch (IOException | RuntimeException exception) {
            showAlert(Alert.AlertType.ERROR, "Configuration indisponible",
                    "Impossible d'ouvrir la fenêtre des styles.", exception.getMessage());
        }
    }

    private <T> void executeTask(Task<T> task, String message, Consumer<T> onSuccess, String errorTitle) {
        busy = true;
        setStatus(message, false);
        updateControls();
        task.setOnSucceeded(event -> {
            busy = false;
            updateControls();
            try {
                onSuccess.accept(task.getValue());
            } finally {
                updateControls();
            }
        });
        task.setOnFailed(event -> {
            busy = false;
            Throwable error = task.getException();
            setStatus(errorTitle, true);
            updateControls();
            showAlert(Alert.AlertType.ERROR, errorTitle, "Le traitement n'a pas pu être terminé.",
                    error == null ? "Erreur inconnue." : error.getMessage());
        });
        task.setOnCancelled(event -> {
            busy = false;
            setStatus("Traitement annulé", false);
            updateControls();
        });
        Thread worker = new Thread(task, "plotmap-worker");
        worker.setDaemon(true);
        worker.start();
    }

    private void setStatus(String message, boolean error) {
        statusLabel.setText(message);
        statusLabel.setTooltip(new Tooltip(message));
        statusLabel.getStyleClass().removeAll("status-error", "status-working");
        statusDot.getStyleClass().removeAll("status-error", "status-working");
        if (error) {
            statusLabel.getStyleClass().add("status-error");
            statusDot.getStyleClass().add("status-error");
            statusDot.setText("!");
        } else if (busy) {
            statusLabel.getStyleClass().add("status-working");
            statusDot.getStyleClass().add("status-working");
            statusDot.setText("…");
        } else statusDot.setText("✓");
    }

    private void refreshStyles() {
        stylesLabel.setText(styleManager == null ? "Styles indisponibles"
                : styleManager.getStyles().size() + " style(s) personnalisé(s)");
    }

    private void updateControls() {
        boolean stylesUnavailable = busy || styleManager == null;
        importButton.setDisable(busy);
        destinationButton.setDisable(busy);
        navImport.setDisable(busy);
        navExport.setDisable(busy);
        navStyles.setDisable(stylesUnavailable);
        configureStylesButton.setDisable(stylesUnavailable);
        configureStylesMenuItem.setDisable(stylesUnavailable);
        generateButton.setDisable(busy || points.isEmpty() || sourceFile == null || destinationFile == null || styleManager == null);
        progressIndicator.setVisible(busy);
        progressIndicator.setManaged(busy);
        statusDot.setVisible(!busy);
        statusDot.setManaged(!busy);
        if (mapController != null) mapController.setBusy(stylesUnavailable);
    }

    public boolean isBusy() {
        return busy;
    }

    @FXML
    private void showAbout() {
        Alert alert = createAlert(Alert.AlertType.INFORMATION, "À propos de Plot Map", "Plot Map — Version 1.0.0",
                "Conversion et visualisation géographique.\n\nProjet Java SIL3/RIT3\nUATM GASA FORMATION\n"
                        + "Année académique 2026-2027\n\nCartographie : Leaflet et OpenStreetMap.");
        alert.setGraphic(Icons.logo(88, true));
        alert.showAndWait();
    }

    @FXML
    private void exitApplication() {
        if (!busy) Platform.exit();
    }

    private Window getWindow() {
        return sourceField.getScene().getWindow();
    }

    private Alert createAlert(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.initOwner(getWindow());
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content == null ? "" : content);
        return alert;
    }

    private boolean confirm(String title, String header, String message) {
        return createAlert(Alert.AlertType.CONFIRMATION, title, header, message)
                .showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void showAlert(Alert.AlertType type, String title, String header, String content) {
        createAlert(type, title, header, content).showAndWait();
    }
}
