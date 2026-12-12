package com.clinicamedica.modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class MedicoDAO {

    private static final String SQL_INSERTAR =
        "INSERT INTO medicos (matricula, nombre, apellido, id_especialidad, telefono, correo, estado, turno) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR =
        "UPDATE medicos SET matricula = ?, nombre = ?, apellido = ?, id_especialidad = ?, " +
        "telefono = ?, correo = ?, estado = ?, turno = ? WHERE id_medico = ?";

    private static final String SQL_ELIMINAR =
        "DELETE FROM medicos WHERE id_medico = ?";

    private static final String SQL_BUSCAR_POR_ID =
        "SELECT m.id_medico, m.matricula, m.nombre, m.apellido, m.id_especialidad, " +
        "m.telefono, m.correo, m.estado, m.turno, e.nombre AS nombre_especialidad " +
        "FROM medicos m INNER JOIN especialidades e ON m.id_especialidad = e.id_especialidad " +
        "WHERE m.id_medico = ?";

    private static final String SQL_BUSCAR_POR_MATRICULA =
        "SELECT m.id_medico, m.matricula, m.nombre, m.apellido, m.id_especialidad, " +
        "m.telefono, m.correo, m.estado, m.turno, e.nombre AS nombre_especialidad " +
        "FROM medicos m INNER JOIN especialidades e ON m.id_especialidad = e.id_especialidad " +
        "WHERE m.matricula = ?";

    private static final String SQL_LISTAR_TODOS =
        "SELECT m.id_medico, m.matricula, m.nombre, m.apellido, m.id_especialidad, " +
        "m.telefono, m.correo, m.estado, m.turno, e.nombre AS nombre_especialidad " +
        "FROM medicos m INNER JOIN especialidades e ON m.id_especialidad = e.id_especialidad " +
        "ORDER BY m.apellido, m.nombre";

    private static final String SQL_BUSCAR_ESPECIALIDAD =
        "SELECT id_especialidad FROM especialidades WHERE nombre = ?";

    /** Id de la especialidad con ese nombre (sin distinguir mayúsculas ni tildes), o null si no existe. */
    public Integer buscarIdEspecialidad(String nombre) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_BUSCAR_ESPECIALIDAD)) {

            stmt.setString(1, nombre);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return null;
    }

    public boolean insertar(Medico m) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {

            setearParametros(stmt, m);
            int filasAfectadas = stmt.executeUpdate();

            if (filasAfectadas > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        m.setIdMedico(rs.getInt(1));
                    }
                }
                return true;
            }
            return false;
        }
    }

    public boolean actualizar(Medico m) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_ACTUALIZAR)) {

            setearParametros(stmt, m);
            stmt.setInt(9, m.getIdMedico());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean eliminar(int idMedico) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_ELIMINAR)) {

            stmt.setInt(1, idMedico);
            return stmt.executeUpdate() > 0;
        }
    }

    public Medico buscarPorId(int idMedico) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_BUSCAR_POR_ID)) {

            stmt.setInt(1, idMedico);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearMedico(rs);
                }
            }
        }
        return null;
    }

    public Medico buscarPorMatricula(String matricula) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_BUSCAR_POR_MATRICULA)) {

            stmt.setString(1, matricula);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearMedico(rs);
                }
            }
        }
        return null;
    }

    public List<Medico> listarTodos() throws SQLException {
        List<Medico> medicos = new ArrayList<>();

        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_LISTAR_TODOS);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                medicos.add(mapearMedico(rs));
            }
        }
        return medicos;
    }

    private void setearParametros(PreparedStatement stmt, Medico m) throws SQLException {
        stmt.setString(1, m.getMatricula());
        stmt.setString(2, m.getNombre());
        stmt.setString(3, m.getApellido());
        stmt.setInt(4, m.getIdEspecialidad());
        stmt.setString(5, m.getTelefono());
        stmt.setString(6, m.getCorreo());
        stmt.setString(7, m.getEstado() != null ? m.getEstado() : "ACTIVO");
        stmt.setString(8, m.getTurno());
    }

    private Medico mapearMedico(ResultSet rs) throws SQLException {
        Medico m = new Medico();
        m.setIdMedico(rs.getInt("id_medico"));
        m.setMatricula(rs.getString("matricula"));
        m.setNombre(rs.getString("nombre"));
        m.setApellido(rs.getString("apellido"));
        m.setIdEspecialidad(rs.getInt("id_especialidad"));
        m.setEspecialidad(rs.getString("nombre_especialidad"));
        m.setTelefono(rs.getString("telefono"));
        m.setCorreo(rs.getString("correo"));
        m.setEstado(rs.getString("estado"));
        m.setTurno(rs.getString("turno"));
        return m;
    }
}   