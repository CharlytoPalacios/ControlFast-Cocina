package com.example.controlfastcocinaapp.prueba;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class PruebaPedidosCocina {

    private static final String URL_API_PEDIDOS = "http://localhost:8080/api/pedidos";
    private static final String URL_API_LISTOS = "http://localhost:8080/api/pedidos/listos";

    // Interruptor principal de prueba (true = activa, false = desactivada)
    private static boolean HABILITAR_PEDIDOS_PRUEBA = true;

    public static void main(String[] args) {
        ejecutar(HABILITAR_PEDIDOS_PRUEBA);
    }

    public static void ejecutar(boolean activar) {
        if (!activar) {
            System.out.println("Prueba de pedidos desactivada (boolean = false).");
            return;
        }

        String pedido14 = "{"
                + "\"tipoEvento\":\"CREAR_PEDIDO\","
                + "\"idPedido\":14,"
                + "\"idMesa\":3,"
                + "\"nombreProducto\":\"Bistec a lo Pobre\","
                + "\"especificaciones\":\"Término 3/4, extra papas\","
                + "\"precioProducto\":9500.0"
                + "}";

        String pedido15 = "{"
                + "\"tipoEvento\":\"CREAR_PEDIDO\","
                + "\"idPedido\":15,"
                + "\"idMesa\":5,"
                + "\"nombreProducto\":\"Hamburguesa Control Fast\","
                + "\"especificaciones\":\"Sin cebolla, queso doble\","
                + "\"precioProducto\":7800.0"
                + "}";

        enviarPost(pedido14);
        enviarPost(pedido15);
        consultarListos();
    }

    public static void setHabilitarPedidosPrueba(boolean habilitar) {
        HABILITAR_PEDIDOS_PRUEBA = habilitar;
    }

    public static boolean isHabilitarPedidosPrueba() {
        return HABILITAR_PEDIDOS_PRUEBA;
    }

    private static void enviarPost(String json) {
        HttpURLConnection conexion = null;
        try {
            URL url = URI.create(URL_API_PEDIDOS).toURL();
            conexion = (HttpURLConnection) url.openConnection();
            conexion.setRequestMethod("POST");
            conexion.setConnectTimeout(3000);
            conexion.setReadTimeout(3000);
            conexion.setDoOutput(true);
            conexion.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conexion.getOutputStream()) {
                os.write(bytes);
            }

            int codigo = conexion.getResponseCode();
            String respuesta = leerRespuesta(conexion, codigo);
            System.out.println("POST /api/pedidos -> HTTP " + codigo + " | " + respuesta);
        } catch (Exception e) {
            System.err.println("Error enviando pedido de prueba: " + e.getMessage());
        } finally {
            if (conexion != null) {
                conexion.disconnect();
            }
        }
    }

    private static void consultarListos() {
        HttpURLConnection conexion = null;
        try {
            URL url = URI.create(URL_API_LISTOS).toURL();
            conexion = (HttpURLConnection) url.openConnection();
            conexion.setRequestMethod("GET");
            conexion.setConnectTimeout(3000);
            conexion.setReadTimeout(3000);

            int codigo = conexion.getResponseCode();
            String respuesta = leerRespuesta(conexion, codigo);
            System.out.println("GET /api/pedidos/listos -> HTTP " + codigo + " | " + respuesta);
        } catch (Exception e) {
            System.err.println("Error consultando pedidos listos: " + e.getMessage());
        } finally {
            if (conexion != null) {
                conexion.disconnect();
            }
        }
    }

    private static String leerRespuesta(HttpURLConnection conexion, int codigo) {
        InputStream stream = null;
        if (codigo >= 400) {
            stream = conexion.getErrorStream();
        } else {
            try {
                stream = conexion.getInputStream();
            } catch (Exception e) {
                stream = conexion.getErrorStream();
            }
        }

        if (stream == null) {
            return "";
        }

        try (InputStream in = stream; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int leidos;
            while ((leidos = in.read(buffer)) != -1) {
                out.write(buffer, 0, leidos);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}