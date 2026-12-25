package com.example.controlfastcocinaapp.api;

import com.example.controlfastcocinaapp.dao.PedidoSalidaDAO;
import com.example.controlfastcocinaapp.model.modelo_pedido.Pedido;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.function.Function;

public class ServidorCocinaHttp {

    private final PedidoSalidaDAO pedidoSalidaDAO = new PedidoSalidaDAO();
    private final List<String> pedidosListosJson = new ArrayList<>();
    private HttpServer server;

    public void iniciar(int puerto, Function<String, Pedido> onJsonPedidoRecibido) throws IOException {
        if (onJsonPedidoRecibido == null) {
            throw new IllegalArgumentException("El manejador de JSON entrante no puede ser nulo.");
        }

        server = HttpServer.create(new InetSocketAddress(puerto), 0);
        server.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "cocina-http-" + puerto);
            t.setDaemon(true);
            return t;
        }));

        server.createContext("/api/pedidos", exchange -> manejarPeticionCrearPedido(exchange, onJsonPedidoRecibido));
        server.createContext("/api/pedidos/listos", this::manejarPeticionPedidosListos);
        server.start();
        System.out.println("Servidor Cocina HTTP iniciado en puerto " + puerto);
    }

    private void manejarPeticionCrearPedido(HttpExchange exchange, Function<String, Pedido> onJsonPedidoRecibido) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            String errorMetodo = pedidoSalidaDAO.aJsonRespuestaEstado("ERROR", "Método no permitido. Use POST.", 0);
            responder(exchange, 405, errorMetodo);
            return;
        }

        try {
            String body = leerCuerpoUtf8(exchange.getRequestBody());
            if (body == null || body.trim().isEmpty()) {
                String errorVacio = pedidoSalidaDAO.aJsonRespuestaEstado("ERROR", "El cuerpo JSON está vacío.", 0);
                responder(exchange, 400, errorVacio);
                return;
            }

            Pedido pedido = onJsonPedidoRecibido.apply(body);
            if (pedido == null) {
                String errorNulo = pedidoSalidaDAO.aJsonRespuestaEstado("ERROR", "No se pudo procesar el pedido.", 0);
                responder(exchange, 400, errorNulo);
                return;
            }

            String respuestaOk = pedidoSalidaDAO.aJsonRespuestaEstado(
                    "OK",
                    "Comanda recibida y cronómetro iniciado",
                    pedido.getIdPedido()
            );
            responder(exchange, 201, respuestaOk);
        } catch (IllegalArgumentException e) {
            String mensaje = "JSON inválido.";
            if (e.getMessage() != null && !e.getMessage().trim().isEmpty()) {
                mensaje = e.getMessage().trim();
            }
            String errorValidacion = pedidoSalidaDAO.aJsonRespuestaEstado("ERROR", mensaje, 0);
            responder(exchange, 400, errorValidacion);
        } catch (Exception e) {
            String mensaje = "Error interno del servidor.";
            if (e.getMessage() != null && !e.getMessage().trim().isEmpty()) {
                mensaje = "Error interno: " + e.getMessage().trim();
            }
            String errorInterno = pedidoSalidaDAO.aJsonRespuestaEstado("ERROR", mensaje, 0);
            responder(exchange, 500, errorInterno);
        }
    }

    private void manejarPeticionPedidosListos(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            String errorMetodo = pedidoSalidaDAO.aJsonRespuestaEstado("ERROR", "Método no permitido. Use GET.", 0);
            responder(exchange, 405, errorMetodo);
            return;
        }

        StringBuilder jsonArray = new StringBuilder();
        jsonArray.append("[");
        synchronized (pedidosListosJson) {
            for (int i = 0; i < pedidosListosJson.size(); i++) {
                if (i > 0) {
                    jsonArray.append(",");
                }
                jsonArray.append(pedidosListosJson.get(i));
            }
        }
        jsonArray.append("]");

        responder(exchange, 200, jsonArray.toString());
    }

    public void registrarPedidoListo(String jsonPedidoListo) {
        if (jsonPedidoListo == null || jsonPedidoListo.trim().isEmpty()) {
            return;
        }
        synchronized (pedidosListosJson) {
            pedidosListosJson.add(jsonPedidoListo);
        }
    }

    /**
     * Envía el JSON PEDIDO_LISTO por HTTP POST en un hilo secundario para no bloquear JavaFX.
     */
    public void enviarJsonPorPost(String urlDestino, String jsonPayload) {
        if (urlDestino == null || urlDestino.trim().isEmpty()) {
            return;
        }
        if (jsonPayload == null || jsonPayload.trim().isEmpty()) {
            return;
        }

        String urlLimpia = urlDestino.trim();
        Thread hiloEnvio = new Thread(() -> {
            HttpURLConnection conexion = null;
            try {
                URL url = URI.create(urlLimpia).toURL();
                conexion = (HttpURLConnection) url.openConnection();
                conexion.setRequestMethod("POST");
                conexion.setConnectTimeout(3000);
                conexion.setReadTimeout(3000);
                conexion.setDoOutput(true);
                conexion.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

                byte[] bytes = jsonPayload.getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conexion.getOutputStream()) {
                    os.write(bytes);
                }

                int codigoRespuesta = conexion.getResponseCode();
                System.out.println("Notificación PEDIDO_LISTO enviada a " + urlLimpia + " -> HTTP " + codigoRespuesta);
            } catch (Exception e) {
                System.err.println("No se pudo enviar PEDIDO_LISTO a " + urlLimpia + ": " + e.getMessage());
            } finally {
                if (conexion != null) {
                    conexion.disconnect();
                }
            }
        }, "cocina-envio-pedido-listo");
        hiloEnvio.setDaemon(true);
        hiloEnvio.start();
    }

    public void detener() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String leerCuerpoUtf8(InputStream is) throws IOException {
        if (is == null) {
            return "";
        }
        try (InputStream entrada = is; ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] bloque = new byte[1024];
            int leidos;
            while ((leidos = entrada.read(bloque)) != -1) {
                buffer.write(bloque, 0, leidos);
            }
            return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private void responder(HttpExchange exchange, int status, String json) throws IOException {
        String cuerpo;
        if (json != null) {
            cuerpo = json;
        } else {
            cuerpo = "{}";
        }
        byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
