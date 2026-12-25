package com.example.controlfastcocinaapp.model.modelo_pedido.cronometro;

/**
 * Gestiona la medición de tiempo transcurrido individual para cada comanda en cocina.
 */
public class CronometroPedido {

    private long tiempoInicio;
    private long tiempoFin;
    private boolean enEjecucion;

    /**
     * Constructor por defecto. Inicia la medición del tiempo inmediatamente.
     */
    public CronometroPedido() {
        this.tiempoInicio = System.currentTimeMillis();
        this.enEjecucion = true;
    }

    /**
     * Retorna la cantidad total de segundos transcurridos desde la creación del pedido.
     *
     * @return Segundos transcurridos en formato long.
     */
    public long getSegundosTranscurridos() {
        long referenciaFin = enEjecucion ? System.currentTimeMillis() : tiempoFin;
        return (referenciaFin - tiempoInicio) / 1000;
    }

    /**
     * Detiene la medición del tiempo del pedido.
     */
    public void detener() {
        if (enEjecucion) {
            this.tiempoFin = System.currentTimeMillis();
            this.enEjecucion = false;
        }
    }

    /**
     * Devuelve el tiempo transcurrido formateado en minutos y segundos (ej: "04:15 min").
     *
     * @return Representación legible del tiempo para la interfaz y los DTOs.
     */
    public String getTiempoFormateado() {
        long totalSegundos = getSegundosTranscurridos();
        long minutos = totalSegundos / 60;
        long segundos = totalSegundos % 60;
        return String.format("%02d:%02d min", minutos, segundos);
    }

    // ==========================================
    //           GETTERS Y SETTERS
    // ==========================================

    public long getTiempoInicio() {
        return tiempoInicio;
    }

    public void setTiempoInicio(long tiempoInicio) {
        this.tiempoInicio = tiempoInicio;
    }

    public boolean isEnEjecucion() {
        return enEjecucion;
    }


}