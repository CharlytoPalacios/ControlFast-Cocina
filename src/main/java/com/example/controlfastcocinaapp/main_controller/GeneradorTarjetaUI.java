package com.example.controlfastcocinaapp.main_controller;

import com.example.controlfastcocinaapp.model.modelo_pedido.Pedido;
import com.example.controlfastcocinaapp.model.modelo_pedido.alerta_pedido.NivelAlerta;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

public class GeneradorTarjetaUI {

    /**
     * Construye el contenedor VBox de la comanda con estilos dinámicos y validaciones explícitas.
     */
    public static VBox crearTarjetaPedido(Pedido pedido, NivelAlerta alerta) {
        if (pedido == null) {
            throw new IllegalArgumentException("No se puede crear una tarjeta UI con un pedido nulo.");
        }

        VBox tarjeta = new VBox(8);
        tarjeta.getStyleClass().add("tarjeta-pedido");

        // 1. Asignación de la clase de color por nivel de demora (switch clásico compatible con Java 8 y 21)
        if (alerta == null) {
            tarjeta.getStyleClass().add("tarjeta-verde");
        } else {
            switch (alerta) {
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

        // 2. Cabecera: Número de Mesa e ID Gigante
        HBox cabecera = new HBox(10);

        Text txtMesa = new Text("Mesa " + pedido.getNumeroMesa());
        txtMesa.getStyleClass().add("texto-mesa");

        Text txtId = new Text("#" + String.format("%03d", pedido.getIdPedido()));
        txtId.getStyleClass().add("texto-id-pedido");

        cabecera.getChildren().addAll(txtMesa, txtId);

        // 3. Cronómetro (validación explícita con if/else)
        String tiempoTexto;
        if (pedido.getCronometro() != null && pedido.getCronometro().getTiempoFormateado() != null) {
            String formateado = pedido.getCronometro().getTiempoFormateado().trim();
            if (!formateado.isEmpty()) {
                tiempoTexto = formateado;
            } else {
                tiempoTexto = "00:00 min";
            }
        } else {
            tiempoTexto = "00:00 min";
        }
        Text txtTiempo = new Text(tiempoTexto);
        txtTiempo.getStyleClass().add("texto-cronometro");

        // 4. Detalle del Producto (validaciones explícitas)
        VBox contenedorProductos = new VBox(4);

        String nombreProducto;
        if (pedido.getNombreProducto() != null && !pedido.getNombreProducto().trim().isEmpty()) {
            nombreProducto = pedido.getNombreProducto().trim();
        } else {
            nombreProducto = "Producto sin nombre";
        }
        Text txtNombrePlato = new Text("1x " + nombreProducto);
        txtNombrePlato.getStyleClass().add("texto-plato");

        String detalles;
        if (pedido.getEspecificaciones() != null) {
            String especificacionesLimpias = pedido.getEspecificaciones().trim();
            if (!especificacionesLimpias.isEmpty()) {
                detalles = especificacionesLimpias;
            } else {
                detalles = "Sin observaciones";
            }
        } else {
            detalles = "Sin observaciones";
        }
        Text txtObservaciones = new Text("   └─ Detalle: " + detalles);
        txtObservaciones.getStyleClass().add("texto-detalle-especificacion");

        contenedorProductos.getChildren().addAll(txtNombrePlato, txtObservaciones);

        // 5. Ensamble de la tarjeta
        tarjeta.getChildren().addAll(cabecera, txtTiempo, contenedorProductos);
        tarjeta.setPrefWidth(240);

        return tarjeta;
    }
}