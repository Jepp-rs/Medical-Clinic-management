package com.clinicamedica.controlador;

import com.clinicamedica.modelo.ConexionSQL;
import com.clinicamedica.vista.frame_Roles;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

public class ControladorRoles {

    private final frame_Roles vista;

    public ControladorRoles(frame_Roles vista) {
        this.vista = vista;
    }

    /** Refresca los contadores y la tabla de usuarios. */
    public void actualizar() {
        try (Connection con = ConexionSQL.getConexion()) {
            cargarContadores(con);
            cargarUsuarios(con);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(vista,
                    "No se pudieron cargar los roles:\n" + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarContadores(Connection con) throws SQLException {
        int admins = 0, recepcionistas = 0, medicos = 0;

        String sql = "SELECT UPPER(rol) AS rol, COUNT(*) AS total "
                   + "FROM usuarios GROUP BY UPPER(rol)";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int total = rs.getInt("total");
                switch (rs.getString("rol")) {
                    case "ADMINISTRADOR": admins = total; break;
                    case "RECEPCIONISTA": recepcionistas = total; break;
                    case "MEDICO":        medicos = total; break;
                    default: break;
                }
            }
        }

        vista.setCantidadAdministradores(String.valueOf(admins));
        vista.setCantidadRecepsionistas(String.valueOf(recepcionistas));
        vista.setCantidadMedicos(String.valueOf(medicos));
    }

    private void cargarUsuarios(Connection con) throws SQLException {
        String sql = "SELECT usuario, rol "
                   + "FROM usuarios ORDER BY rol, usuario";

        DefaultTableModel modelo = (DefaultTableModel) vista.getListaRoles().getModel();
        modelo.setRowCount(0);

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                modelo.addRow(new Object[]{
                    rs.getString("usuario"),
                    rs.getString("rol"),
                });
            }
        }
    }
}