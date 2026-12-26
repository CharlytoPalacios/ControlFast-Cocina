package com.example.controlfastcocinaapp.model.modelo_pedido.alerta_pedido;

import com.example.controlfastcocinaapp.model.modelo_pedido.cronometro.CronometroPedido;
import com.example.controlfastcocinaapp.model.modelo_pedido.Pedido;

/**
 * Procesa el tiempo del cronómetro y emite la alerta y mensaje correspondientes.
 */
public class EvaluadorAlerta {

    // Umbrales en segundos (3 min = 180s, 5 min = 300s)
    private static final long UMBRAL_AMARILLO_SEGUNDOS = 180;
    private static final long UMBRAL_ROJO_SEGUNDOS = 300;

    /**
     * Evalúa la comanda recibiendo directamente el objeto Pedido.
     *
     * @param pedido Instancia del pedido a evaluar.
     * @return AlertaResultado con el estado visual y mensaje.
     */
    public static AlertaResultado evaluar(Pedido pedido) {
        if (pedido == null || pedido.getCronometro() == null) {
            return new AlertaResultado(NivelAlerta.VERDE_NORMAL, "Pedido sin datos", "00:00 min", false);
        }
        return evaluar(pedido.getCronometro(), pedido.getIdPedido());
    }

    /**
     * Evalúa el cronómetro activo según el ID del pedido (int).
     */
    public static AlertaResultado evaluar(CronometroPedido cronometro, int idPedido) {
        return evaluar(cronometro, String.valueOf(idPedido));
    }

    /**
     * Evalúa el cronómetro activo y retorna el resultado de la alerta.
     */
    public static AlertaResultado evaluar(CronometroPedido cronometro, String idPedido) {
        if (cronometro == null) {
            return new AlertaResultado(NivelAlerta.VERDE_NORMAL, "Sin cronómetro activo", "00:00 min", false);
        }

        long segundos = cronometro.getSegundosTranscurridos();
        NivelAlerta nivel;
        String mensaje;
        boolean requiereParpadeoVisual = false;

        if (segundos < UMBRAL_AMARILLO_SEGUNDOS) {
            nivel = NivelAlerta.VERDE_NORMAL;
            mensaje = "Pedido #" + idPedido + " a tiempo. Preparación en flujo normal.";
        } else if (segundos < UMBRAL_ROJO_SEGUNDOS) {
            nivel = NivelAlerta.AMARILLO_ADVERTENCIA;
            mensaje = "⚠️ ATENCIÓN: Pedido #" + idPedido + " supera los 3 minutos en cocina.";
        } else {
            nivel = NivelAlerta.ROJO_CRITICO;
            mensaje = "🚨 ALERTA CRÍTICA: Pedido #" + idPedido + " retrasado (+5 min). Priorizar despacho.";
            requiereParpadeoVisual = true;
        }

        return new AlertaResultado(nivel, mensaje, cronometro.getTiempoFormateado(), requiereParpadeoVisual);
    }

    /**
     * DTO interno para estructurar la respuesta de la alerta.
     */
    public static class AlertaResultado {
        private final NivelAlerta nivel;
        private final String mensaje;
        private final String tiempoFormateado;
        private final boolean requiereParpadeoVisual;

        public AlertaResultado(NivelAlerta nivel, String mensaje, String tiempoFormateado, boolean requiereParpadeoVisual) {
            this.nivel = nivel;
            this.mensaje = mensaje;
            this.tiempoFormateado = tiempoFormateado;
            this.requiereParpadeoVisual = requiereParpadeoVisual;
        }

        public NivelAlerta getNivel() {
            return nivel;
        }

        public String getMensaje() {
            return mensaje;
        }

        public String getTiempoFormateado() {
            return tiempoFormateado;
        }

        public boolean isRequiereParpadeoVisual() {
            return requiereParpadeoVisual;
        }
    }
}