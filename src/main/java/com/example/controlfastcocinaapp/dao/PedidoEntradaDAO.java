package com.example.controlfastcocinaapp.dao;

import com.example.controlfastcocinaapp.model.modelo_pedido.Pedido;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PedidoEntradaDAO {

    /**
     * Recibe un JSON en texto plano, realiza validaciones detalladas con bloques if/else
     * y devuelve un objeto Pedido listo para entrar a cocina.
     */
    public Pedido desdeJson(String json) {
        // 0. Validar que el cuerpo JSON exista y no esté compuesto solo por espacios
        if (json == null) {
            throw new IllegalArgumentException("El JSON recibido es nulo.");
        }
        String jsonLimpio = json.trim();
        if (jsonLimpio.isEmpty()) {
            throw new IllegalArgumentException("El JSON recibido está vacío.");
        }
        if (!jsonLimpio.startsWith("{") || !jsonLimpio.endsWith("}")) {
            throw new IllegalArgumentException("El cuerpo recibido no tiene formato de objeto JSON válido.");
        }

        // 1. Validar tipoEvento o accion si viene informado
        String tipoEvento = extraerTextoOpcional(jsonLimpio, "tipoEvento");
        if (tipoEvento.trim().isEmpty()) {
            tipoEvento = extraerTextoOpcional(jsonLimpio, "accion");
        }
        if (!tipoEvento.trim().isEmpty()) {
            if (!"CREAR_PEDIDO".equalsIgnoreCase(tipoEvento.trim())) {
                throw new IllegalArgumentException("Evento no soportado: " + tipoEvento + ". Se esperaba CREAR_PEDIDO.");
            }
        }

        // 2. Extraer y validar ID del pedido
        int idPedido = extraerEnteroObligatorio(jsonLimpio, "idPedido");
        if (idPedido <= 0) {
            throw new IllegalArgumentException("idPedido debe ser mayor a 0. Valor recibido: " + idPedido);
        }

        // 3. Extraer y validar número de mesa (soporta 'idMesa' o 'numeroMesa')
        int numeroMesa = extraerEnteroOpcional(jsonLimpio, "idMesa", -1);
        if (numeroMesa == -1) {
            numeroMesa = extraerEnteroObligatorio(jsonLimpio, "numeroMesa");
        }
        if (numeroMesa <= 0) {
            throw new IllegalArgumentException("numeroMesa / idMesa debe ser mayor a 0. Valor recibido: " + numeroMesa);
        }

        // 4. Extraer y validar nombre del producto (soporta 'nombreProducto', 'plato' o 'nombrePlato')
        String nombreProducto = extraerTextoOpcional(jsonLimpio, "nombreProducto");
        if (nombreProducto.trim().isEmpty()) {
            nombreProducto = extraerTextoOpcional(jsonLimpio, "plato");
        }
        if (nombreProducto.trim().isEmpty()) {
            nombreProducto = extraerTextoOpcional(jsonLimpio, "nombrePlato");
        }
        if (nombreProducto.trim().isEmpty()) {
            throw new IllegalArgumentException("Falta el nombre del producto (nombreProducto).");
        }

        // 5. Extraer especificaciones (soporta 'especificaciones' o 'descripcionProducto')
        String especificaciones = extraerTextoOpcional(jsonLimpio, "especificaciones");
        if (especificaciones.trim().isEmpty()) {
            especificaciones = extraerTextoOpcional(jsonLimpio, "descripcionProducto");
        }
        if (especificaciones.trim().isEmpty()) {
            especificaciones = "";
        } else {
            especificaciones = especificaciones.trim();
        }

        // 6. Extraer y validar precio (opcional, por defecto 0.0)
        double precioProducto = extraerDecimalOpcional(jsonLimpio, "precioProducto", 0.0);
        if (Double.isNaN(precioProducto) || Double.isInfinite(precioProducto)) {
            throw new IllegalArgumentException("precioProducto no es un número válido.");
        }
        if (precioProducto < 0.0) {
            throw new IllegalArgumentException("precioProducto no puede ser negativo. Valor recibido: " + precioProducto);
        }

        return new Pedido(idPedido, numeroMesa, nombreProducto.trim(), especificaciones, precioProducto);
    }

    private int extraerEnteroObligatorio(String json, String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            throw new IllegalArgumentException("La clave de búsqueda no puede estar vacía.");
        }
        Pattern pattern = Pattern.compile("\"" + clave + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            String valorTexto = matcher.group(1);
            try {
                return Integer.parseInt(valorTexto);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("El campo '" + clave + "' no cabe en un entero válido: " + valorTexto);
            }
        } else {
            throw new IllegalArgumentException("Falta campo numérico obligatorio: " + clave);
        }
    }

    private int extraerEnteroOpcional(String json, String clave, int porDefecto) {
        if (clave == null || clave.trim().isEmpty()) {
            return porDefecto;
        }
        Pattern pattern = Pattern.compile("\"" + clave + "\"\\s*:\\s*(-?\\d+)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            String valorTexto = matcher.group(1);
            try {
                return Integer.parseInt(valorTexto);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("El campo '" + clave + "' no es un entero válido: " + valorTexto);
            }
        } else {
            return porDefecto;
        }
    }

    private double extraerDecimalOpcional(String json, String clave, double porDefecto) {
        if (clave == null || clave.trim().isEmpty()) {
            return porDefecto;
        }
        Pattern pattern = Pattern.compile("\"" + clave + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            String valorTexto = matcher.group(1);
            try {
                return Double.parseDouble(valorTexto);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("El campo '" + clave + "' no es un decimal válido: " + valorTexto);
            }
        } else {
            return porDefecto;
        }
    }

    private String extraerTextoOpcional(String json, String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            return "";
        }
        Pattern pattern = Pattern.compile("\"" + clave + "\"\\s*:\\s*\"((?:\\\\\"|[^\"])*)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            String texto = matcher.group(1);
            if (texto != null) {
                return texto.replace("\\\"", "\"").trim();
            } else {
                return "";
            }
        } else {
            return "";
        }
    }
}