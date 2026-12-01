package com.clinicamedica.modelo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PacienteDAO {

    private static final String SQL_INSERTAR =
        "INSERT INTO pacientes (dni, nombre, apellido, telefono, correo, fecha_nacimiento, grupo_sanguineo, peso, altura, obra_social) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR =
        "UPDATE pacientes SET dni = ?, nombre = ?, apellido = ?, telefono = ?, correo = ?, " +
        "fecha_nacimiento = ?, grupo_sanguineo = ?, peso = ?, altura = ?, obra_social = ? WHERE id_paciente = ?";

    private static final String SQL_ELIMINAR =
        "DELETE FROM pacientes WHERE id_paciente = ?";

    private static final String SQL_BUSCAR_POR_ID =
        "SELECT * FROM pacientes WHERE id_paciente = ?";

    private static final String SQL_BUSCAR_POR_DNI =
        "SELECT * FROM pacientes WHERE dni = ?";

    private static final String SQL_LISTAR_TODOS =
        "SELECT * FROM pacientes ORDER BY apellido, nombre";

   
    public void insertar(Paciente p) throws SQLException {
        try (Connection consulta = ConexionSQL.getConexion();
             PreparedStatement stmt = consulta.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {

            setearParametros(stmt, p);
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setIdPaciente(keys.getInt(1));
                }
            }
        }
    }

    public void actualizar(Paciente p) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_ACTUALIZAR)) {

            setearParametros(stmt, p);
            stmt.setInt(11, p.getIdPaciente());
            stmt.executeUpdate();
        }
    }


    public void eliminar(int idPaciente) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_ELIMINAR)) {

            stmt.setInt(1, idPaciente);
            stmt.executeUpdate();
        }
    }


    public Paciente buscarPorId(int idPaciente) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_BUSCAR_POR_ID)) {

            stmt.setInt(1, idPaciente);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearPaciente(rs);
                }
            }
        }
        return null;
    }


    public Paciente buscarPorDni(String dni) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_BUSCAR_POR_DNI)) {

            stmt.setString(1, dni);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearPaciente(rs);
                }
            }
        }
        return null;
    }


    public List<Paciente> listarTodos() throws SQLException {
        List<Paciente> pacientes = new ArrayList<>();

        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_LISTAR_TODOS);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                pacientes.add(mapearPaciente(rs));
            }
        }
        return pacientes;
    }


    private void setearParametros(PreparedStatement stmt, Paciente p) throws SQLException {
        stmt.setString(1, p.getDni());
        stmt.setString(2, p.getNombre());
        stmt.setString(3, p.getApellido());
        stmt.setString(4, p.getTelefono());
        stmt.setString(5, p.getCorreo());
        stmt.setDate(6, p.getFechaNacimiento() != null ? Date.valueOf(p.getFechaNacimiento()) : null);
        stmt.setString(7, p.getGrupoSanguineo());
        stmt.setDouble(8, p.getPeso());
        stmt.setDouble(9, p.getAltura());
        stmt.setString(10, p.getObraSocial());
    }

    private Paciente mapearPaciente(ResultSet rs) throws SQLException {
        Paciente p = new Paciente();
        p.setIdPaciente(rs.getInt("id_paciente"));
        p.setDni(rs.getString("dni"));
        p.setNombre(rs.getString("nombre"));
        p.setApellido(rs.getString("apellido"));
        p.setTelefono(rs.getString("telefono"));
        p.setCorreo(rs.getString("correo"));

        Date fecha = rs.getDate("fecha_nacimiento");
        p.setFechaNacimiento(fecha != null ? fecha.toLocalDate() : null);

        p.setGrupoSanguineo(rs.getString("grupo_sanguineo"));
        p.setPeso(rs.getDouble("peso"));
        p.setAltura(rs.getDouble("altura"));
        p.setObraSocial(rs.getString("obra_social"));
        return p;
    }
}