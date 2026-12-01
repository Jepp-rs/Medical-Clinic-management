package com.clinicamedica.modelo;

import java.time.LocalDateTime;

public class Usuario {
    private String usuario;
    private String contrasena;
    private String rol;
    private LocalDateTime fechaHoraInicioSesion;

    // Constructor por defecto
    public Usuario() {
    }

    // Constructor principal
    public Usuario(String usuario, String contrasena, String rol) {
        this.usuario = usuario;
        this.contrasena = contrasena;
        this.rol = rol;
    }

    // Getters y Setters
    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public LocalDateTime getFechaHoraInicioSesion() {
        return fechaHoraInicioSesion;
    }

    public void setFechaHoraInicioSesion(LocalDateTime fechaHoraInicioSesion) {
        this.fechaHoraInicioSesion = fechaHoraInicioSesion;
    }
}