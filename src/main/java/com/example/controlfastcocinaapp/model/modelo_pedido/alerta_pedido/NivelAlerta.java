package com.example.controlfastcocinaapp.model.modelo_pedido.alerta_pedido;

/**
 * Define los niveles de urgencia y su estilo visual.
 */

public enum NivelAlerta {
    VERDE_NORMAL("#2ECC71", "Normal"),       // 0 a 3 minutos
    AMARILLO_ADVERTENCIA("#F1C40F", "Atención"), // 3 a 5 minutos
    ROJO_CRITICO("#E74C3C", "Retrasado");     // Más de 5 minutos

    private final String codigoColorHex;
    private final String etiqueta;

    NivelAlerta(String codigoColorHex, String etiqueta) {
        this.codigoColorHex = codigoColorHex;
        this.etiqueta = etiqueta;
    }

    public String getCodigoColorHex() {
        return codigoColorHex;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}