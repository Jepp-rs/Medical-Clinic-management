package com.clinicamedica.modelo;

public record Sugerencia(String valor, String detalle) {

    public Sugerencia(String valor) {
        this(valor, null);
    }

    /** Lo que ve la persona en la lista desplegable. */
    @Override
    public String toString() {
        return (detalle == null || detalle.isBlank()) ? valor : valor + "   ·   " + detalle;
    }
}
