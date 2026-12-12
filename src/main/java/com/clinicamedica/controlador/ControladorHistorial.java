package com.clinicamedica.controlador;

import com.clinicamedica.modelo.ConexionSQL;
import com.clinicamedica.modelo.SugerenciaDAO.Campo;
import com.clinicamedica.vista.panel_Historial;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JOptionPane;

public class ControladorHistorial {

    private final panel_Historial vista;

    public ControladorHistorial(panel_Historial vista) {
        this.vista = vista;
        this.iniciar();
    }

    private void iniciar() {
        // Configuración inicial de validaciones y componentes del panel
        Validador.documento(vista.getHistorialDNI());
        vista.getHistorialDNI().setToolTipText("DNI o documento extranjero del paciente (letras y números)");

        // Al escribir el documento se ofrece a qué paciente pertenece
        AutocompletadoCampos.grupo()
                .campo(vista.getHistorialDNI(), Campo.PAC_DOCUMENTO)
                .activar();

        // Listener del botón buscar
        vista.getBotonBuscarHistorial().addActionListener(e -> buscarHistorial());
    }

    private void buscarHistorial() {
        String dni = Validador.normalizarDocumento(vista.getHistorialDNI().getText());

        if (dni.isEmpty()) {
            JOptionPane.showMessageDialog(vista, 
                "Por favor, ingrese el DNI del paciente.", 
                "Campo Vacío", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        String sqlVerificarPaciente = "SELECT id_paciente, nombre, apellido FROM pacientes WHERE dni = ?";
        String sqlVerificarHistorial = "SELECT COUNT(*) FROM historial_clinico h JOIN pacientes p ON h.id_paciente = p.id_paciente WHERE p.dni = ?";

        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement psPac = con.prepareStatement(sqlVerificarPaciente)) {
            
            psPac.setString(1, dni);
            try (ResultSet rsPac = psPac.executeQuery()) {
                if (!rsPac.next()) {
                    JOptionPane.showMessageDialog(vista, 
                        "No se encontró ningún paciente registrado con el DNI: " + dni, 
                        "Paciente No Encontrado", 
                        JOptionPane.WARNING_MESSAGE);
                    return;
                }
                
                String nombrePaciente = rsPac.getString("nombre");
                String apellidoPaciente = rsPac.getString("apellido");
                
                try (PreparedStatement psHist = con.prepareStatement(sqlVerificarHistorial)) {
                    psHist.setString(1, dni);
                    try (ResultSet rsHist = psHist.executeQuery()) {
                        if (rsHist.next() && rsHist.getInt(1) > 0) {
                            GestorReportes.imprimirHistorialPorDNI(dni);
                        } else {
                            JOptionPane.showMessageDialog(vista, 
                                "El paciente " + nombrePaciente + " " + apellidoPaciente + 
                                " no posee ningún historial clínico registrado.", 
                                "Sin Historial", 
                                JOptionPane.INFORMATION_MESSAGE);
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(vista, 
                "Error al consultar la base de datos: " + ex.getMessage(), 
                "Error SQL", 
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
}