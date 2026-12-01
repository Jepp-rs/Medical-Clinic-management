package com.clinicamedica.modelo;

import java.util.Objects;

public class Medico {

    private int idMedico;
    private String matricula;
    private String nombre;
    private String apellido;
    private int idEspecialidad;       // Clave Foránea (ID numérico)
    private String especialidad;      // Nombre de la especialidad para UI y reportes
    private String telefono;
    private String correo;
    private String turno;
    private String estado;

    public Medico() {}

    public Medico(int idMedico, String matricula, String nombre, String apellido,
                  int idEspecialidad, String especialidad, String telefono, String correo,
                  String turno, String estado) {
        this.idMedico = idMedico;
        this.matricula = matricula;
        this.nombre = nombre;
        this.apellido = apellido;
        this.idEspecialidad = idEspecialidad;
        this.especialidad = especialidad;
        this.telefono = telefono;
        this.correo = correo;
        this.turno = turno;
        this.estado = estado;
    }

    public Medico(String matricula, String nombre, String apellido,
                  int idEspecialidad, String especialidad, String telefono, String correo,
                  String turno, String estado) {
        this.matricula = matricula;
        this.nombre = nombre;
        this.apellido = apellido;
        this.idEspecialidad = idEspecialidad;
        this.especialidad = especialidad;
        this.telefono = telefono;
        this.correo = correo;
        this.turno = turno;
        this.estado = estado;
    }

    public int getIdMedico() { return idMedico; }
    public void setIdMedico(int idMedico) { this.idMedico = idMedico; }

    public String getMatricula() { return matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public int getIdEspecialidad() { return idEspecialidad; }
    public void setIdEspecialidad(int idEspecialidad) { this.idEspecialidad = idEspecialidad; }

    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getTurno() { return turno; }
    public void setTurno(String turno) { this.turno = turno; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Medico)) return false;
        Medico medico = (Medico) o;
        return Objects.equals(matricula, medico.matricula);
    }

    @Override
    public int hashCode() {
        return Objects.hash(matricula);
    }

    @Override
    public String toString() {
        return "Medico{" +
                "idMedico=" + idMedico +
                ", matricula='" + matricula + '\'' +
                ", nombre='" + nombre + '\'' +
                ", apellido='" + apellido + '\'' +
                ", idEspecialidad=" + idEspecialidad +
                ", especialidad='" + especialidad + '\'' +
                ", telefono='" + telefono + '\'' +
                ", correo='" + correo + '\'' +
                ", turno='" + turno + '\'' +
                ", estado='" + estado + '\'' +
                '}';
    }
}