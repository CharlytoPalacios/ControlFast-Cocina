package com.example.controlfastcocinaapp;

import com.example.controlfastcocinaapp.main_controller.ControlMain;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class HelloApplication extends Application {

    private static final String RUTA_FXML = "coinca-view.fxml";
    private static final String RUTA_CSS = "estilo-cocina.css";
    private static final double ANCHO_INICIAL = 1280.0;
    private static final double ALTO_INICIAL = 720.0;
    private static final double ANCHO_MINIMO = 1024.0;
    private static final double ALTO_MINIMO = 600.0;

    @Override
    public void start(Stage stage) throws IOException {
        // 1. Verificar que coinca-view.fxml exista antes de cargarlo (evita "Location is not set")
        URL fxmlUrl = HelloApplication.class.getResource(RUTA_FXML);
        if (fxmlUrl == null) {
            throw new IllegalStateException(
                    "No se encontró '" + RUTA_FXML
                            + "' en src/main/resources/com/example/controlfastcocinaapp/. "
                            + "Revisa el nombre y ejecuta Build -> Rebuild Project."
            );
        }

        FXMLLoader fxmlLoader = new FXMLLoader(fxmlUrl);
        Parent root = fxmlLoader.load();

        // 2. Confirmar que el FXML quedó enlazado con main_controller.ControlMain
        Object controlador = fxmlLoader.getController();
        if (controlador == null || !(controlador instanceof ControlMain)) {
            throw new IllegalStateException(
                    "El archivo '" + RUTA_FXML
                            + "' no está enlazado correctamente con main_controller.ControlMain."
            );
        }

        Scene scene = new Scene(root, ANCHO_INICIAL, ALTO_INICIAL);

        // 3. Respaldo para cargar el CSS sin duplicarlo si ya está declarado en el FXML
        URL cssUrl = HelloApplication.class.getResource(RUTA_CSS);
        if (cssUrl != null) {
            String rutaCssExterna = cssUrl.toExternalForm();
            if (!scene.getStylesheets().contains(rutaCssExterna)) {
                scene.getStylesheets().add(rutaCssExterna);
            }
        } else {
            System.err.println(
                    "Advertencia: no se encontró '" + RUTA_CSS
                            + "' en src/main/resources/com/example/controlfastcocinaapp/."
            );
        }

        // 4. Configurar y mostrar la ventana principal
        // (ControlMain gestiona el cierre limpio del AnimationTimer y del puerto 8080)
        stage.setTitle("Control Fast - Monitor de Cocina");
        stage.setScene(scene);
        stage.setMinWidth(ANCHO_MINIMO);
        stage.setMinHeight(ALTO_MINIMO);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}