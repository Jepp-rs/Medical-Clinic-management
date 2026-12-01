package com.clinicamedica.modelo;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public class Cita {
    
    private int id;
    private LocalDate fecha;
    private LocalTime hora;
    private String estado;
    private Paciente paciente;
    private Medico medico;

    public Cita() {}

    public Cita(int id, LocalDate fecha, LocalTime hora, String estado, 
                Paciente paciente, Medico medico) {
        this.id = id;
        this.fecha = fecha;
        this.hora = hora;
        this.estado = estado;
        this.paciente = paciente;
        this.medico = medico;
    }

    public Cita(LocalDate fecha, LocalTime hora, String estado, 
                Paciente paciente, Medico medico) {
        this.fecha = fecha;
        this.hora = hora;
        this.estado = estado;
        this.paciente = paciente;
        this.medico = medico;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public LocalTime getHora() { return hora; }
    public void setHora(LocalTime hora) { this.hora = hora; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public Paciente getPaciente() { return paciente; }
    public void setPaciente(Paciente paciente) { this.paciente = paciente; }

    public Medico getMedico() { return medico; }
    public void setMedico(Medico medico) { this.medico = medico; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Cita)) return false;
        Cita cita = (Cita) o;
        return id == cita.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        String dniPaciente = (paciente != null) ? paciente.getDni() : "N/A";
        String matriculaMedico = (medico != null) ? medico.getMatricula() : "N/A";

        return "Cita{" +
                "id=" + id +
                ", fecha=" + fecha +
                ", hora=" + hora +
                ", estado='" + estado + '\'' +
                ", pacienteDni='" + dniPaciente + '\'' +
                ", medicoMatricula='" + matriculaMedico + '\'' +
                '}';
    }
}