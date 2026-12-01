package com.clinicamedica.controlador;

import com.clinicamedica.vista.frame_Inicio;
import java.sql.Connection;
import java.sql.PreparedStatement;
import com.clinicamedica.modelo.ConexionSQL;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

public class ControladorInicio {

    private final frame_Inicio vista;

    public ControladorInicio(frame_Inicio vista) {
    this.vista = vista;
    }

    public void actualizar() {
        try (Connection con = obtenerConexion()) {
            vista.setCantPacientes(contar(con, "SELECT COUNT(*) FROM pacientes"));
            vista.setCantMedicos(contar(con, "SELECT COUNT(*) FROM medicos"));
            vista.setCantCitas(contar(con, "SELECT COUNT(*) FROM citas"));
            cargarCitasHoy(con); // solo las de hoy
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(vista,
                    "No se pudieron cargar los datos del inicio:\n" + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private int contar(Connection con, String sql) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private void cargarCitasHoy(Connection con) throws SQLException {
        String sql = """
            SELECT CONCAT(p.nombre, ' ', p.apellido) AS paciente,
                   CONCAT(m.nombre, ' ', m.apellido) AS medico,
                   e.nombre AS especialidad,
                   c.hora,
                   c.estado
            FROM citas c
            INNER JOIN pacientes p     ON p.id_paciente = c.id_paciente
            INNER JOIN medicos m       ON m.id_medico = c.id_medico
            INNER JOIN especialidades e ON e.id_especialidad = m.id_especialidad
            WHERE c.fecha = CURDATE()
            ORDER BY c.hora
            """;

        DefaultTableModel modelo = (DefaultTableModel) vista.getListaCitasHoy().getModel();
        modelo.setRowCount(0); // limpia la tabla antes de cargar

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                modelo.addRow(new Object[]{
                    rs.getString("paciente"),
                    rs.getString("medico"),
                    rs.getString("especialidad"),
                    rs.getString("hora"),
                    rs.getString("estado")
                });
            }
        }
    }

    // ADAPTAR: usá la clase de conexión que ya tengas en tu proyecto
    private Connection obtenerConexion() throws SQLException {
        return ConexionSQL.getConexion();
    }
}