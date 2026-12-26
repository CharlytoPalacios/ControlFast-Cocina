package com.example.controlfastcocinaapp.dao;

import com.example.controlfastcocinaapp.model.modelo_pedido.EstadoPedido;
import com.example.controlfastcocinaapp.model.modelo_pedido.Pedido;

import java.util.Locale;

public class PedidoSalidaDAO {

    /**
     * Genera el JSON de salida cuando el pedido es despachado en cocina (PEDIDO_LISTO).
     */
    public String aJsonPedidoListo(Pedido pedido) {
        if (pedido == null) {
            throw new IllegalArgumentException("No se puede serializar un pedido nulo.");
        }

        String estado = (pedido.getEstado() != null)
                ? pedido.getEstado().name()
                : EstadoPedido.LISTO.name();

        String tiempoTotal = (pedido.getTiempoTotalPreparacion() != null)
                ? pedido.getTiempoTotalPreparacion()
                : "00:00 min";

        long timestampEmision = System.currentTimeMillis();

        return String.format(
                Locale.US,
                "{\"tipoEvento\":\"PEDIDO_LISTO\",\"idPedido\":%d,\"idMesa\":%d,\"nombreProducto\":\"%s\",\"precioProducto\":%.2f,\"estado\":\"%s\",\"tiempoPreparacionTotal\":\"%s\",\"timestampEmision\":%d}",
                pedido.getIdPedido(),
                pedido.getNumeroMesa(),
                escaparJson(pedido.getNombreProducto()),
                pedido.getPrecioProducto(),
                escaparJson(estado),
                escaparJson(tiempoTotal),
                timestampEmision
        );
    }

    /**
     * Genera una respuesta JSON estándar (OK / ERROR) para contestar peticiones HTTP.
     */
    public String aJsonRespuestaEstado(String status, String mensaje, int idPedido) {
        return String.format(
                Locale.US,
                "{\"status\":\"%s\",\"mensaje\":\"%s\",\"idPedido\":%d,\"timestamp\":%d}",
                escaparJson(status),
                escaparJson(mensaje),
                idPedido,
                System.currentTimeMillis()
        );
    }

    private String escaparJson(String texto) {
        if (texto == null) return "";
        return texto
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}