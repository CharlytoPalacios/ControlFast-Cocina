package com.example.controlfastcocinaapp.model.modelo_pedido;

import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

public class ValidarDespachoCocina {

    // Mapa rápido de búsquedas O(1) por idPedido
    private final Map<Integer, Pedido> comandasEnPantalla = new HashMap<>();

    /**
     * Registra un nuevo pedido que llega desde la red (API)
     */
    public void registrarNuevoPedido(Pedido pedido) {
        comandasEnPantalla.put(pedido.getIdPedido(), pedido);
    }

    /**
     * Valida el número de pedido digitado por el cocinero en el teclado numérico.
     * Retorna el objeto Pedido si es válido para notificarlo a la LAN y quitarlo de la vista.
     */
    public Optional<Pedido> validarYDespachar(int idPedidoIngresado) {
        // 1. Validar si el pedido digitado realmente existe en la cocina
        if (!comandasEnPantalla.containsKey(idPedidoIngresado)) {
            System.err.println("⚠️ Teclado: El pedido #" + idPedidoIngresado + " no está en cocina o ya fue retirado.");
            return Optional.empty();
        }

        // 2. Extraer el pedido y marcarlo como LISTO (frena cronómetro)
        Pedido pedidoCompletado = comandasEnPantalla.remove(idPedidoIngresado);
        pedidoCompletado.marcarComoListo();

        System.out.println("✅ Pedido #" + idPedidoIngresado + " validado con éxito. Tiempo total: "
                + pedidoCompletado.getTiempoTotalPreparacion());

        return Optional.of(pedidoCompletado);
    }

    public Map<Integer, Pedido> getComandasEnPantalla() {
        return comandasEnPantalla;
    }
}