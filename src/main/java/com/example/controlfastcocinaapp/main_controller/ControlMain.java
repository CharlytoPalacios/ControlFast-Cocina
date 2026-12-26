package com.example.controlfastcocinaapp.main_controller;

import com.example.controlfastcocinaapp.api.ServidorCocinaHttp;
import com.example.controlfastcocinaapp.dao.PedidoEntradaDAO;
import com.example.controlfastcocinaapp.dao.PedidoSalidaDAO;
import com.example.controlfastcocinaapp.model.modelo_pedido.Pedido;
import com.example.controlfastcocinaapp.model.modelo_pedido.ValidarDespachoCocina;
import com.example.controlfastcocinaapp.model.modelo_pedido.alerta_pedido.EvaluadorAlerta;
import com.example.controlfastcocinaapp.model.modelo_pedido.alerta_pedido.NivelAlerta;
import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;

public class ControlMain {

    private static final int PUERTO_HTTP_LAN = 8080;

    // Cuando tengas la tablet Kotlin lista, indica su URL receptora (ej: "http://192.168.1.45:8081/api/pedidos/listo").
    // Si queda vacía, el JSON igual se imprime en consola y queda disponible en GET /api/pedidos/listos.
    private static final String URL_NOTIFICACION_GARZON = "";

    @FXML private FlowPane contenedorPedidos;
    @FXML private TextField txtInputId;
    @FXML private HBox alertaNuevoPedido;
    @FXML private Label lblMensajeValidacion;

    private final ValidarDespachoCocina validadorDespacho = new ValidarDespachoCocina();
    private final PedidoEntradaDAO pedidoEntradaDAO = new PedidoEntradaDAO();
    private final PedidoSalidaDAO pedidoSalidaDAO = new PedidoSalidaDAO();
    private final ServidorCocinaHttp servidorHttp = new ServidorCocinaHttp();
    private final Map<Integer, VBox> mapaTarjetasUI = new HashMap<>();
    private final Object lockPedidos = new Object();
    private final Queue<String> colaNotificaciones = new ArrayDeque<>();

    private AnimationTimer bucleRefresco;
    private PauseTransition pausaToast;
    private PauseTransition pausaMensaje;
    private boolean mostrandoToast = false;
    private boolean toastManagedInicial = true;
    private boolean mensajeManagedInicial = true;

    @FXML
    public void initialize() {
        if (alertaNuevoPedido != null) {
            toastManagedInicial = alertaNuevoPedido.isManaged();
        }
        if (lblMensajeValidacion != null) {
            mensajeManagedInicial = lblMensajeValidacion.isManaged();
        }

        configurarEntradaId();
        configurarFocoYCierre();
        iniciarServidorLan();
        iniciarBucleRefrescoVisual();
    }

    private void configurarEntradaId() {
        if (txtInputId == null) {
            return;
        }

        txtInputId.setEditable(true);
        txtInputId.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal == null) {
                return;
            }
            String limpio = newVal.replaceAll("[^\\d]", "");
            if (limpio.length() > 4) {
                limpio = limpio.substring(0, 4);
            }
            if (!limpio.equals(newVal)) {
                txtInputId.setText(limpio);
            }
        });

        txtInputId.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                procesarValidacionDespacho();
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                txtInputId.clear();
                event.consume();
            }
        });
    }

    private void configurarFocoYCierre() {
        Platform.runLater(() -> {
            if (txtInputId != null) {
                txtInputId.requestFocus();
            }
            if (contenedorPedidos != null && contenedorPedidos.getScene() != null) {
                Scene scene = contenedorPedidos.getScene();
                scene.setOnMouseClicked(e -> {
                    if (txtInputId != null) {
                        txtInputId.requestFocus();
                    }
                });
                if (scene.getWindow() != null) {
                    scene.getWindow().setOnCloseRequest(e -> {
                        if (bucleRefresco != null) {
                            bucleRefresco.stop();
                        }
                        if (pausaToast != null) {
                            pausaToast.stop();
                        }
                        if (pausaMensaje != null) {
                            pausaMensaje.stop();
                        }
                        servidorHttp.detener();
                    });
                }
            }
        });
    }

    private void iniciarServidorLan() {
        try {
            servidorHttp.iniciar(PUERTO_HTTP_LAN, this::recibirJsonPedido);
        } catch (IOException e) {
            mostrarMensaje("No se pudo abrir el puerto " + PUERTO_HTTP_LAN + ": " + e.getMessage(), false);
        }
    }

    /**
     * Punto de entrada desde el servidor HTTP (hilo secundario).
     * Convierte y valida el JSON usando PedidoEntradaDAO, registra el pedido y actualiza la UI.
     */
    public Pedido recibirJsonPedido(String jsonEntrante) {
        if (jsonEntrante == null || jsonEntrante.trim().isEmpty()) {
            throw new IllegalArgumentException("El JSON recibido está vacío.");
        }

        Pedido pedido = pedidoEntradaDAO.desdeJson(jsonEntrante);
        if (pedido == null) {
            throw new IllegalArgumentException("PedidoEntradaDAO no pudo construir el pedido.");
        }

        synchronized (lockPedidos) {
            if (validadorDespacho.getComandasEnPantalla().containsKey(pedido.getIdPedido())) {
                throw new IllegalArgumentException(
                        "El pedido #" + pedido.getIdPedido() + " ya se encuentra activo en cocina."
                );
            }
            validadorDespacho.registrarNuevoPedido(pedido);
        }

        Platform.runLater(() -> {
            dibujarTarjetaPedido(pedido);
            encolarNotificacionNuevoPedido(pedido);
        });

        return pedido;
    }

    private void procesarValidacionDespacho() {
        if (txtInputId == null) {
            return;
        }

        String textoRaw = txtInputId.getText();
        String texto;
        if (textoRaw != null) {
            texto = textoRaw.trim();
        } else {
            texto = "";
        }

        if (texto.isEmpty()) {
            mostrarMensaje("Ingresa un ID de pedido.", false);
            return;
        }

        try {
            int id = Integer.parseInt(texto);
            if (id <= 0) {
                mostrarMensaje("El ID debe ser mayor a 0.", false);
                return;
            }

            Optional<Pedido> despachado;
            synchronized (lockPedidos) {
                despachado = validadorDespacho.validarYDespachar(id);
            }

            if (despachado.isPresent()) {
                Pedido pedidoFinalizado = despachado.get();
                removerTarjeta(id);

                // Generar el JSON PEDIDO_LISTO con PedidoSalidaDAO y emitirlo
                String jsonSalida = pedidoSalidaDAO.aJsonPedidoListo(pedidoFinalizado);
                System.out.println("JSON PEDIDO_LISTO generado: " + jsonSalida);

                servidorHttp.registrarPedidoListo(jsonSalida);
                servidorHttp.enviarJsonPorPost(URL_NOTIFICACION_GARZON, jsonSalida);

                mostrarMensaje("Pedido #" + id + " despachado y notificado.", true);
            } else {
                mostrarMensaje("Error: el pedido #" + id + " no está activo.", false);
            }
        } catch (NumberFormatException e) {
            mostrarMensaje("ID inválido.", false);
        } finally {
            txtInputId.clear();
            txtInputId.requestFocus();
        }
    }

    public void agregarNuevoPedidoVisual(Pedido pedido) {
        if (pedido == null) {
            return;
        }

        boolean registrado;
        synchronized (lockPedidos) {
            if (validadorDespacho.getComandasEnPantalla().containsKey(pedido.getIdPedido())) {
                registrado = false;
            } else {
                validadorDespacho.registrarNuevoPedido(pedido);
                registrado = true;
            }
        }

        if (registrado) {
            Platform.runLater(() -> {
                dibujarTarjetaPedido(pedido);
                encolarNotificacionNuevoPedido(pedido);
            });
        }
    }

    private void dibujarTarjetaPedido(Pedido pedido) {
        if (pedido == null || contenedorPedidos == null) {
            return;
        }
        if (mapaTarjetasUI.containsKey(pedido.getIdPedido())) {
            return;
        }

        EvaluadorAlerta.AlertaResultado resultado = EvaluadorAlerta.evaluar(pedido);
        VBox tarjeta = GeneradorTarjetaUI.crearTarjetaPedido(pedido, resultado.getNivel());
        mapaTarjetasUI.put(pedido.getIdPedido(), tarjeta);
        contenedorPedidos.getChildren().add(tarjeta);
    }

    public void removerTarjeta(int idPedido) {
        VBox tarjeta = mapaTarjetasUI.remove(idPedido);
        if (tarjeta != null && contenedorPedidos != null) {
            contenedorPedidos.getChildren().remove(tarjeta);
        }
    }

    private void iniciarBucleRefrescoVisual() {
        bucleRefresco = new AnimationTimer() {
            private long ultimo = 0;

            @Override
            public void handle(long now) {
                if (now - ultimo >= 1_000_000_000L) {
                    actualizarTarjetas();
                    ultimo = now;
                }
            }
        };
        bucleRefresco.start();
    }

    private void actualizarTarjetas() {
        List<Pedido> pedidosActivos;
        synchronized (lockPedidos) {
            pedidosActivos = new ArrayList<>(validadorDespacho.getComandasEnPantalla().values());
        }

        for (Pedido pedido : pedidosActivos) {
            VBox tarjeta = mapaTarjetasUI.get(pedido.getIdPedido());
            if (tarjeta == null) {
                continue;
            }

            EvaluadorAlerta.AlertaResultado resultado = EvaluadorAlerta.evaluar(pedido);
            NivelAlerta nivel = resultado.getNivel();

            // 1. Cambio de color con switch clásico compatible con Java 8 y 21
            tarjeta.getStyleClass().removeAll("tarjeta-verde", "tarjeta-amarillo", "tarjeta-rojo");
            if (nivel == null) {
                tarjeta.getStyleClass().add("tarjeta-verde");
            } else {
                switch (nivel) {
                    case VERDE_NORMAL:
                        tarjeta.getStyleClass().add("tarjeta-verde");
                        break;
                    case AMARILLO_ADVERTENCIA:
                        tarjeta.getStyleClass().add("tarjeta-amarillo");
                        break;
                    case ROJO_CRITICO:
                        tarjeta.getStyleClass().add("tarjeta-rojo");
                        break;
                    default:
                        tarjeta.getStyleClass().add("tarjeta-verde");
                        break;
                }
            }

            // 2. Actualización del cronómetro con instanceof y casteo clásico
            if (tarjeta.getChildren().size() > 1 && tarjeta.getChildren().get(1) instanceof Text) {
                Text txtTiempo = (Text) tarjeta.getChildren().get(1);
                txtTiempo.setText(resultado.getTiempoFormateado());
            }
        }
    }

    private void encolarNotificacionNuevoPedido(Pedido pedido) {
        if (pedido == null) {
            return;
        }
        String mensaje = "Nuevo pedido #" + pedido.getIdPedido()
                + " | Mesa " + pedido.getNumeroMesa()
                + " - " + pedido.getNombreProducto();
        System.out.println(mensaje);

        colaNotificaciones.offer(mensaje);
        if (!mostrandoToast) {
            procesarSiguienteNotificacion();
        }
    }

    private void procesarSiguienteNotificacion() {
        String mensaje = colaNotificaciones.poll();
        if (mensaje == null) {
            mostrandoToast = false;
            ocultarToast();
            return;
        }

        mostrandoToast = true;
        mostrarEnToast(mensaje);
        mostrarMensaje(mensaje, "#FFE600", 3);

        if (pausaToast != null) {
            pausaToast.stop();
        }
        pausaToast = new PauseTransition(Duration.seconds(3));
        pausaToast.setOnFinished(e -> procesarSiguienteNotificacion());
        pausaToast.play();
    }

    private void mostrarEnToast(String mensaje) {
        if (alertaNuevoPedido == null) {
            return;
        }
        actualizarTextoToast(mensaje);
        alertaNuevoPedido.setManaged(true);
        alertaNuevoPedido.setVisible(true);
        alertaNuevoPedido.setOpacity(1.0);
        alertaNuevoPedido.toFront();
    }

    private void ocultarToast() {
        if (alertaNuevoPedido == null) {
            return;
        }
        alertaNuevoPedido.setVisible(false);
        if (!toastManagedInicial) {
            alertaNuevoPedido.setManaged(false);
        }
    }

    private void actualizarTextoToast(String mensaje) {
        Node nodoTexto = buscarUltimoTexto(alertaNuevoPedido);
        if (nodoTexto instanceof Label) {
            ((Label) nodoTexto).setText(mensaje);
            return;
        }
        if (nodoTexto instanceof Text) {
            ((Text) nodoTexto).setText(mensaje);
            return;
        }

        Label lblToast = new Label(mensaje);
        lblToast.setStyle("-fx-text-fill: #FFE600; -fx-font-size: 16px; -fx-font-weight: bold;");
        alertaNuevoPedido.getChildren().add(lblToast);
    }

    private Node buscarUltimoTexto(Pane contenedor) {
        for (int i = contenedor.getChildren().size() - 1; i >= 0; i--) {
            Node nodo = contenedor.getChildren().get(i);
            if (nodo instanceof Label || nodo instanceof Text) {
                return nodo;
            }
            if (nodo instanceof Pane) {
                Node encontrado = buscarUltimoTexto((Pane) nodo);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }

    private void mostrarMensaje(String texto, boolean exito) {
        String colorHex;
        if (exito) {
            colorHex = "#2ECC71";
        } else {
            colorHex = "#FF5C5C";
        }
        mostrarMensaje(texto, colorHex, 3);
    }

    private void mostrarMensaje(String texto, String colorHex, int segundos) {
        if (lblMensajeValidacion == null) {
            return;
        }
        lblMensajeValidacion.setText(texto);
        lblMensajeValidacion.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 15px; -fx-font-weight: bold;");
        lblMensajeValidacion.setManaged(true);
        lblMensajeValidacion.setVisible(true);
        lblMensajeValidacion.setOpacity(1.0);
        lblMensajeValidacion.toFront();

        if (pausaMensaje != null) {
            pausaMensaje.stop();
        }
        pausaMensaje = new PauseTransition(Duration.seconds(segundos));
        pausaMensaje.setOnFinished(e -> {
            lblMensajeValidacion.setVisible(false);
            if (!mensajeManagedInicial) {
                lblMensajeValidacion.setManaged(false);
            }
        });
        pausaMensaje.play();
    }
}