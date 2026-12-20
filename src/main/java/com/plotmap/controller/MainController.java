package com.plotmap.controller;

import com.plotmap.model.PointData;
import com.plotmap.service.ExcelReader;
import com.plotmap.service.KMLGenerator;
import com.plotmap.service.StyleManager;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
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

    @FXML
    private BorderPane workspaceRoot;

    @FXML
    private VBox sidebar;

    @FXML
    private TextField sourceField;

    @FXML
    private TextField destinationField;

    @FXML
    private Label pageTitle;

    @FXML
    private Label pageSubtitle;

    @FXML
    private Label statusLabel;

    @FXML
    private Label statusDot;

    @FXML
    private Label pointsLabel;

    @FXML
    private Label stylesLabel;

    @FXML
    private Label mapStatus;

    @FXML
    private Button importButton;

    @FXML
    private Button destinationButton;

    @FXML
    private Button generateButton;

    @FXML
    private Button configureStylesButton;

    @FXML
    private Button navImport;

    @FXML
    private Button navData;

    @FXML
    private Button navMap;

    @FXML
    private Button navStyles;

    @FXML
    private Button navExport;

    @FXML
    private MenuItem configureStylesMenuItem;

    @FXML
    private ProgressIndicator progressIndicator;

    @FXML
    private TableView<PointData> pointsTable;

    @FXML
    private TableColumn<PointData, String> nameColumn;

    @FXML
    private TableColumn<PointData, Double> longitudeColumn;

    @FXML
    private TableColumn<PointData, Double> latitudeColumn;

    @FXML
    private TableColumn<PointData, String> descriptionColumn;

    @FXML
    private TableColumn<PointData, String> typeColumn;

    @FXML
    private TableColumn<PointData, String> genreColumn;

    @FXML
    private TableColumn<PointData, String> info1Column;

    @FXML
    private TableColumn<PointData, String> info2Column;

    @FXML
    private TabPane previewTabs;

    @FXML
    private Tab mapTab;

    @FXML
    private WebView mapWebView;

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

        configureResponsiveLayout();
        configureTable();
        initializeStyles();
        initializeMap();
        configureNavigation();
        refreshStyles();
        updatePointCount();
        updateControls();
    }

    private void configureResponsiveLayout() {

        sidebar.prefWidthProperty().bind(
                Bindings.createDoubleBinding(
                        () -> Math.max(
                                190,
                                Math.min(
                                        300,
                                        workspaceRoot.getWidth() * 0.195
                                )
                        ),
                        workspaceRoot.widthProperty()
                )
        );
    }

    private void configureNavigation() {

        previewTabs.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, previous, selected) ->
                        updateNavigation()
                );

        openMap();
        updateNavigation();
    }

    private void updateNavigation() {

        boolean mapSelected =
                previewTabs.getSelectionModel()
                        .getSelectedItem() == mapTab;

        navData.getStyleClass().remove("nav-active");
        navMap.getStyleClass().remove("nav-active");

        if (mapSelected) {

            navMap.getStyleClass().add("nav-active");

            pageTitle.setText("Espace cartographique");

            pageSubtitle.setText(
                    "Visualisez vos données avant de les exporter."
            );

        } else {

            navData.getStyleClass().add("nav-active");

            pageTitle.setText("Données Excel");

            pageSubtitle.setText(
                    "Consultez les informations géographiques importées."
            );
        }

        if (mapController != null) {

            mapController.setActive(mapSelected);
        }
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

                Platform.runLater(() -> showAlert(
                        Alert.AlertType.WARNING,
                        "Préférences",
                        "Impossible de charger les styles enregistrés.",
                        exception.getMessage()
                ));
            }

        } catch (IOException exception) {

            setStatus("Styles indisponibles", true);

            Platform.runLater(() -> showAlert(
                    Alert.AlertType.ERROR,
                    "Initialisation",
                    "Impossible d'initialiser les styles.",
                    exception.getMessage()
            ));
        }
    }

    private void initializeMap() {

        mapController = new MapController(
                mapWebView,
                mapStatus,
                this::openStyles
        );

        refreshMap();
    }

    private void refreshMap() {

        if (mapController != null) {

            mapController.update(
                    points,
                    styleManager
            );
        }
    }

    private void configureTable() {

        nameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getName())
        );

        longitudeColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getLongitude())
        );

        latitudeColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().getLatitude())
        );

        descriptionColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getDescription())
        );

        typeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getType())
        );

        genreColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getGenre())
        );

        info1Column.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getInfo1())
        );

        info2Column.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().getInfo2())
        );

        pointsTable.setPlaceholder(
                new Label("Importez un fichier Excel pour afficher vos données.")
        );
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

        if (busy) {
            return;
        }

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Importer un fichier Excel");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Fichiers Excel (*.xls, *.xlsx)",
                        "*.xls",
                        "*.xlsx"
                )
        );

        File selectedFile = chooser.showOpenDialog(getWindow());

        if (selectedFile == null) {
            return;
        }

        Path selectedPath = selectedFile.toPath()
                .toAbsolutePath()
                .normalize();

        Task<List<PointData>> task = new Task<>() {

            @Override
            protected List<PointData> call() throws Exception {

                return excelReader.read(selectedPath);
            }
        };

        executeTask(
                task,
                "Importation...",

                importedPoints -> {

                    points = List.copyOf(importedPoints);

                    sourceFile = selectedPath;

                    sourceField.setText(
                            sourceFile.getFileName().toString()
                    );

                    sourceField.setTooltip(
                            new Tooltip(sourceFile.toString())
                    );

                    pointsTable.getItems().setAll(points);

                    updatePointCount();

                    refreshMap();

                    openMap();

                    setStatus("Prêt", false);
                },

                "Erreur d'importation"
        );
    }

    private void updatePointCount() {

        int count = points.size();

        pointsLabel.getStyleClass().remove("badge-ready");

        if (count > 0) {

            pointsLabel.setText(
                    "✓  " + count
                            + (count == 1
                            ? " point importé"
                            : " points importés")
            );

            pointsLabel.getStyleClass().add("badge-ready");

        } else {

            pointsLabel.setText("0 point");
        }
    }

    @FXML
    private void chooseDestination() {

        if (busy) {
            return;
        }

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Enregistrer le fichier KML");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Fichiers KML (*.kml)",
                        "*.kml"
                )
        );

        if (sourceFile != null) {

            String filename = sourceFile.getFileName().toString();

            int index = filename.lastIndexOf('.');

            if (index > 0) {

                filename = filename.substring(0, index);
            }

            chooser.setInitialFileName(filename + ".kml");

        } else {

            chooser.setInitialFileName("plotmap.kml");
        }

        File selectedFile = chooser.showSaveDialog(getWindow());

        if (selectedFile == null) {
            return;
        }

        Path selectedPath = selectedFile.toPath();

        if (!selectedPath.getFileName()
                .toString()
                .toLowerCase(Locale.ROOT)
                .endsWith(".kml")) {

            selectedPath = selectedPath.resolveSibling(
                    selectedPath.getFileName() + ".kml"
            );
        }

        destinationFile = selectedPath
                .toAbsolutePath()
                .normalize();

        destinationField.setText(
                destinationFile.getFileName().toString()
        );

        destinationField.setTooltip(
                new Tooltip(destinationFile.toString())
        );

        setStatus("Destination prête", false);

        updateControls();
    }

    @FXML
    private void generateKml() {

        if (busy
                || points.isEmpty()
                || sourceFile == null
                || destinationFile == null
                || styleManager == null) {

            return;
        }

        Path output = destinationFile;

        if (Files.isDirectory(output)) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Destination incorrecte",
                    "La destination doit être un fichier KML.",
                    output.toString()
            );

            return;
        }

        if (Files.exists(output)) {

            Alert confirmation = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            confirmation.initOwner(getWindow());

            confirmation.setTitle("Remplacer le fichier");

            confirmation.setHeaderText(
                    "Un fichier KML existe déjà."
            );

            confirmation.setContentText(
                    "Souhaitez-vous le remplacer ?"
            );

            if (confirmation.showAndWait()
                    .orElse(ButtonType.CANCEL) != ButtonType.OK) {

                return;
            }
        }

        List<PointData> data = List.copyOf(points);

        Task<Void> task = new Task<>() {

            @Override
            protected Void call() throws Exception {

                kmlGenerator.generate(
                        data,
                        styleManager,
                        output
                );

                return null;
            }
        };

        executeTask(
                task,
                "Exportation...",

                result -> {

                    setStatus("Exportation réussie", false);

                    showAlert(
                            Alert.AlertType.INFORMATION,
                            "Exportation réussie",
                            data.size() + " point(s) exporté(s).",
                            "Fichier :\n" + output
                                    + "\n\nConservez le dossier d'images "
                                    + "associé au fichier KML."
                    );
                },

                "Erreur de génération"
        );
    }

    @FXML
    private void openStyles() {

        if (busy || styleManager == null) {
            return;
        }

        if (preferencesLoadFailed) {

            Alert confirmation = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            confirmation.initOwner(getWindow());

            confirmation.setTitle("Préférences");

            confirmation.setHeaderText(
                    "Les anciennes préférences sont illisibles."
            );

            confirmation.setContentText(
                    "L'enregistrement de nouveaux styles pourra "
                            + "remplacer les anciennes préférences.\n\n"
                            + "Continuer ?"
            );

            if (confirmation.showAndWait()
                    .orElse(ButtonType.CANCEL) != ButtonType.OK) {

                return;
            }
        }

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/com/plotmap/view/styles-view.fxml"
                    )
            );

            Parent root = loader.load();

            StyleController controller = loader.getController();

            controller.configure(styleManager);

            Scene scene = new Scene(root, 940, 730);

            scene.getStylesheets().addAll(
                    sourceField.getScene().getStylesheets()
            );

            Stage stage = new Stage();

            stage.setTitle("Plot Map — Styles cartographiques");

            stage.initOwner(getWindow());

            stage.initModality(Modality.WINDOW_MODAL);

            stage.setMinWidth(780);

            stage.setMinHeight(600);

            stage.setScene(scene);

            stage.showAndWait();

            refreshStyles();

            if (controller.hasSavedChanges()) {

                preferencesLoadFailed = false;

                refreshMap();

                setStatus("Styles actualisés", false);
            }

            updateControls();

        } catch (IOException | RuntimeException exception) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Configuration indisponible",
                    "Impossible d'ouvrir la fenêtre des styles.",
                    exception.getMessage()
            );
        }
    }

    private <T> void executeTask(
            Task<T> task,
            String message,
            Consumer<T> onSuccess,
            String errorTitle
    ) {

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

            showAlert(
                    Alert.AlertType.ERROR,
                    errorTitle,
                    "Le traitement n'a pas pu être terminé.",
                    error == null
                            ? "Erreur inconnue."
                            : error.getMessage()
            );
        });

        task.setOnCancelled(event -> {

            busy = false;

            setStatus("Traitement annulé", false);

            updateControls();
        });

        Thread worker = new Thread(
                task,
                "plotmap-worker"
        );

        worker.setDaemon(true);

        worker.start();
    }

    private void setStatus(String message, boolean error) {

        statusLabel.setText(message);

        statusLabel.setTooltip(new Tooltip(message));

        statusLabel.getStyleClass().removeAll(
                "status-error",
                "status-working"
        );

        statusDot.getStyleClass().removeAll(
                "status-error",
                "status-working"
        );

        if (error) {

            statusLabel.getStyleClass().add("status-error");

            statusDot.getStyleClass().add("status-error");

            statusDot.setText("!");

        } else if (busy) {

            statusLabel.getStyleClass().add("status-working");

            statusDot.getStyleClass().add("status-working");

            statusDot.setText("…");

        } else {

            statusDot.setText("✓");
        }
    }

    private void refreshStyles() {

        if (styleManager == null) {

            stylesLabel.setText("Styles indisponibles");

            return;
        }

        stylesLabel.setText(
                styleManager.getStyles().size()
                        + " style(s) personnalisé(s)"
        );
    }

    private void updateControls() {

        boolean stylesUnavailable =
                busy || styleManager == null;

        importButton.setDisable(busy);

        destinationButton.setDisable(busy);

        navImport.setDisable(busy);

        navExport.setDisable(busy);

        navStyles.setDisable(stylesUnavailable);

        configureStylesButton.setDisable(stylesUnavailable);

        configureStylesMenuItem.setDisable(stylesUnavailable);

        generateButton.setDisable(
                busy
                        || points.isEmpty()
                        || sourceFile == null
                        || destinationFile == null
                        || styleManager == null
        );

        progressIndicator.setVisible(busy);

        progressIndicator.setManaged(busy);

        statusDot.setVisible(!busy);

        statusDot.setManaged(!busy);

        if (mapController != null) {

            mapController.setBusy(stylesUnavailable);
        }
    }

    public boolean isBusy() {

        return busy;
    }

    @FXML
    private void showAbout() {

        showAlert(
                Alert.AlertType.INFORMATION,
                "À propos de Plot Map",
                "Plot Map — Version 1.0.0",
                "Conversion et visualisation géographique.\n\n"
                        + "Projet Java SIL3/RIT3\n"
                        + "UATM GASA FORMATION\n"
                        + "Année académique 2026-2027\n\n"
                        + "Cartographie : Leaflet et OpenStreetMap."
        );
    }

    @FXML
    private void exitApplication() {

        if (!busy) {

            Platform.exit();
        }
    }

    private Window getWindow() {

        return sourceField.getScene().getWindow();
    }

    private void showAlert(
            Alert.AlertType type,
            String title,
            String header,
            String content
    ) {

        Alert alert = new Alert(type);

        alert.initOwner(getWindow());

        alert.setTitle(title);

        alert.setHeaderText(header);

        alert.setContentText(
                content == null ? "" : content
        );

        alert.getDialogPane().setMinHeight(
                javafx.scene.layout.Region.USE_PREF_SIZE
        );

        alert.showAndWait();
    }
}