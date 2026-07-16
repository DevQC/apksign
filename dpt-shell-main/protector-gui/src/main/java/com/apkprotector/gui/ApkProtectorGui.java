package com.apkprotector.gui;

import com.apkprotector.core.ProtectorServices;
import com.apkprotector.core.model.ProtectRequest;
import com.apkprotector.core.model.ProtectionReport;
import com.apkprotector.core.model.SigningOptions;
import com.apkprotector.core.pipeline.ProtectionPipeline;
import com.apkprotector.core.process.ProcessRunner;
import com.apkprotector.dpt.DptAdapter;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.nio.file.Path;
import java.time.Duration;

public class ApkProtectorGui extends Application {
    private TextField apkField;
    private TextField outputField;
    private TextField dptField;
    private TextField sdkField;
    private TextField keystoreField;
    private TextField aliasField;
    private PasswordField keystorePasswordField;
    private PasswordField keyPasswordField;
    private CheckBox v1;
    private CheckBox v2;
    private CheckBox v3;
    private CheckBox v4;
    private Label stageLabel;
    private ProgressBar progress;
    private TextArea logs;
    private Button startButton;
    private Button cancelButton;
    private Button openOutputButton;
    private Task<ProtectionReport> currentTask;

    @Override
    public void start(Stage stage) {
        stage.setTitle("APK Protector");
        GridPane root = new GridPane();
        root.setPadding(new Insets(16));
        root.setHgap(10);
        root.setVgap(10);
        root.getColumnConstraints().add(new ColumnConstraints(140));
        ColumnConstraints fill = new ColumnConstraints();
        fill.setHgrow(Priority.ALWAYS);
        root.getColumnConstraints().add(fill);

        apkField = addPicker(root, 0, "APK", stage, false, "*.apk");
        outputField = addPicker(root, 1, "Output", stage, true, null);
        dptField = addPicker(root, 2, "DPT JAR", stage, false, "*.jar");
        sdkField = addPicker(root, 3, "Android SDK", stage, true, null);
        keystoreField = addPicker(root, 4, "Keystore", stage, false, "*.jks");
        aliasField = addText(root, 5, "Alias", false);
        keystorePasswordField = (PasswordField) addText(root, 6, "Keystore Password", true);
        keyPasswordField = (PasswordField) addText(root, 7, "Key Password", true);

        HBox signingBox = new HBox(12);
        v1 = new CheckBox("v1");
        v2 = new CheckBox("v2");
        v3 = new CheckBox("v3");
        v4 = new CheckBox("v4");
        v1.setSelected(true);
        v2.setSelected(true);
        v3.setSelected(true);
        signingBox.getChildren().addAll(v1, v2, v3, v4);
        root.add(new Label("Sign Schemes"), 0, 8);
        root.add(signingBox, 1, 8);

        HBox actions = new HBox(8);
        Button doctorButton = new Button("检查环境");
        startButton = new Button("开始加固");
        cancelButton = new Button("取消");
        openOutputButton = new Button("打开输出目录");
        cancelButton.setDisable(true);
        openOutputButton.setDisable(true);
        actions.getChildren().addAll(doctorButton, startButton, cancelButton, openOutputButton);
        root.add(actions, 1, 9);

        stageLabel = new Label("Ready");
        progress = new ProgressBar(0);
        progress.setMaxWidth(Double.MAX_VALUE);
        root.add(new Label("阶段"), 0, 10);
        root.add(stageLabel, 1, 10);
        root.add(new Label("进度"), 0, 11);
        root.add(progress, 1, 11);

        logs = new TextArea();
        logs.setEditable(false);
        logs.setPrefRowCount(14);
        root.add(logs, 0, 12, 2, 1);
        GridPane.setVgrow(logs, Priority.ALWAYS);

        doctorButton.setOnAction(event -> append("Java: " + System.getProperty("java.version")));
        startButton.setOnAction(event -> startProtect());
        cancelButton.setOnAction(event -> {
            if (currentTask != null) {
                currentTask.cancel();
                append("Cancelled by user.");
            }
        });
        openOutputButton.setOnAction(event -> openOutput());

        Scene scene = new Scene(root, 820, 620);
        stage.setScene(scene);
        stage.show();
    }

    private TextField addPicker(GridPane root, int row, String label, Stage stage, boolean directory, String extension) {
        TextField field = new TextField();
        Button browse = new Button("...");
        browse.setOnAction(event -> {
            if (directory) {
                DirectoryChooser chooser = new DirectoryChooser();
                var file = chooser.showDialog(stage);
                if (file != null) {
                    field.setText(file.getAbsolutePath());
                }
            } else {
                FileChooser chooser = new FileChooser();
                if (extension != null) {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(extension, extension));
                }
                var file = chooser.showOpenDialog(stage);
                if (file != null) {
                    field.setText(file.getAbsolutePath());
                }
            }
        });
        HBox rowBox = new HBox(8, field, browse);
        HBox.setHgrow(field, Priority.ALWAYS);
        root.add(new Label(label), 0, row);
        root.add(rowBox, 1, row);
        return field;
    }

    private TextField addText(GridPane root, int row, String label, boolean password) {
        TextField field = password ? new PasswordField() : new TextField();
        root.add(new Label(label), 0, row);
        root.add(field, 1, row);
        return field;
    }

    private void startProtect() {
        startButton.setDisable(true);
        cancelButton.setDisable(false);
        progress.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
        logs.clear();

        currentTask = new Task<>() {
            @Override
            protected ProtectionReport call() throws Exception {
                ProtectionPipeline pipeline = ProtectorServices.pipeline(new DptAdapter(new ProcessRunner()));
                return pipeline.protect(buildRequest(), (stage, message) -> Platform.runLater(() -> {
                    stageLabel.setText(stage);
                    append("[" + stage + "] " + message);
                }));
            }
        };
        currentTask.setOnSucceeded(event -> {
            progress.setProgress(1);
            startButton.setDisable(false);
            cancelButton.setDisable(true);
            openOutputButton.setDisable(false);
            append("Success: " + currentTask.getValue().getOutputApk());
        });
        currentTask.setOnFailed(event -> {
            progress.setProgress(0);
            startButton.setDisable(false);
            cancelButton.setDisable(true);
            append("Failed: " + currentTask.getException().getMessage());
        });
        currentTask.setOnCancelled(event -> {
            progress.setProgress(0);
            startButton.setDisable(false);
            cancelButton.setDisable(true);
            stageLabel.setText("cancelled");
        });
        Thread worker = new Thread(currentTask, "apk-protector-gui");
        worker.setDaemon(true);
        worker.start();
    }

    private ProtectRequest buildRequest() {
        SigningOptions signing = new SigningOptions();
        signing.setKeystore(Path.of(keystoreField.getText()));
        signing.setAlias(aliasField.getText());
        signing.setKeystorePassword(keystorePasswordField.getText().toCharArray());
        signing.setKeyPassword(keyPasswordField.getText().isBlank()
                ? signing.getKeystorePassword()
                : keyPasswordField.getText().toCharArray());
        signing.setV1(v1.isSelected());
        signing.setV2(v2.isSelected());
        signing.setV3(v3.isSelected());
        signing.setV4(v4.isSelected());

        ProtectRequest request = new ProtectRequest();
        request.setInputApk(Path.of(apkField.getText()));
        request.setOutputDirectory(Path.of(outputField.getText()));
        request.setDptJar(Path.of(dptField.getText()));
        request.setAndroidSdk(sdkField.getText().isBlank() ? null : Path.of(sdkField.getText()));
        request.setSigningOptions(signing);
        request.setDptTimeout(Duration.ofMinutes(15));
        return request;
    }

    private void append(String line) {
        logs.appendText(line + System.lineSeparator());
    }

    private void openOutput() {
        try {
            Desktop.getDesktop().open(Path.of(outputField.getText()).toFile());
        } catch (Exception e) {
            append("Cannot open output directory: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
