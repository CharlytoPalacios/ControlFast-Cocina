package com.example.controlfastcocinaapp.model.modelo_pedido;

import com.example.controlfastcocinaapp.model.modelo_pedido.cronometro.CronometroPedido;

/**
 * Entidad que representa la comanda activa desplegada en el monitor de cocina.
 */
public class Pedido {

    private int idPedido;
    private int numeroMesa;
    private String nombreProducto;
    private String especificaciones;
    private double precioProducto;
    private CronometroPedido cronometro;
    private EstadoPedido estado;
    private String tiempoTotalPreparacion;

    /**
     * Constructor vacío por defecto.
     */
    public Pedido() {
        this.cronometro = new CronometroPedido();
        this.estado = EstadoPedido.EN_PREPARACION;
        this.tiempoTotalPreparacion = "00:00 min";
    }

    /**
     * Constructor completo parametrizado.
     */
    public Pedido(int idPedido, int numeroMesa, String nombreProducto, String especificaciones, double precioProducto) {
        this.idPedido = idPedido;
        this.numeroMesa = numeroMesa;
        this.nombreProducto = nombreProducto;
        this.especificaciones = especificaciones;
        this.precioProducto = precioProducto;
        this.cronometro = new CronometroPedido();
        this.estado = EstadoPedido.EN_PREPARACION;
        this.tiempoTotalPreparacion = "00:00 min";
    }

    /**
     * Cambia el estado del pedido a LISTO y obtiene la marca final de tiempo.
     *
     * @return Formato de cadena con el tiempo transcurrido final.
     */
    public String marcarComoListo() {
        this.estado = EstadoPedido.LISTO;
        if (this.cronometro != null) {
            this.cronometro.detener(); // Detiene la medición activa
            this.tiempoTotalPreparacion = this.cronometro.getTiempoFormateado(); // Obtiene el string "MM:SS min"
        }
        return this.tiempoTotalPreparacion;
    }

    // ==========================================
    //           GETTERS Y SETTERS
    // ==========================================

    public int getIdPedido() {
        return idPedido;
    }

    public void setIdPedido(int idPedido) {
        this.idPedido = idPedido;
    }

    public int getNumeroMesa() {
        return numeroMesa;
    }

    public void setNumeroMesa(int numeroMesa) {
        this.numeroMesa = numeroMesa;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public void setNombreProducto(String nombreProducto) {
        this.nombreProducto = nombreProducto;
    }

    public String getEspecificaciones() {
        return especificaciones;
    }

    public void setEspecificaciones(String especificaciones) {
        this.especificaciones = especificaciones;
    }

    public double getPrecioProducto() {
        return precioProducto;
    }

    public void setPrecioProducto(double precioProducto) {
        this.precioProducto = precioProducto;
    }

    public CronometroPedido getCronometro() {
        return cronometro;
    }

    public void setCronometro(CronometroPedido cronometro) {
        this.cronometro = cronometro;
    }

    public EstadoPedido getEstado() {
        return estado;
    }

    public void setEstado(EstadoPedido estado) {
        this.estado = estado;
    }

    public String getTiempoTotalPreparacion() {
        return tiempoTotalPreparacion;
    }

    public void setTiempoTotalPreparacion(String tiempoTotalPreparacion) {
        this.tiempoTotalPreparacion = tiempoTotalPreparacion;
    }


}