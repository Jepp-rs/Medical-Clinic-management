package com.clinicamedica.modelo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

public class CitaDAO {

    private static final String SQL_INSERTAR =
        "INSERT INTO citas (fecha, hora, estado, id_paciente, id_medico) VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_ACTUALIZAR =
        "UPDATE citas SET fecha = ?, hora = ?, estado = ?, id_paciente = ?, id_medico = ? WHERE id_cita = ?";

    private static final String SQL_ELIMINAR =
        "DELETE FROM citas WHERE id_cita = ?";

    // Modificado: Agregamos el INNER JOIN con especialidades para traer el nombre y el ID sin la columna vieja
    private static final String SQL_BASE_SELECT =
        "SELECT c.id_cita, c.fecha, c.hora, c.estado, " +
        "p.id_paciente, p.dni, p.nombre AS p_nombre, p.apellido AS p_apellido, p.telefono AS p_telefono, p.correo AS p_correo, " +
        "p.fecha_nacimiento, p.grupo_sanguineo, p.peso, p.altura, " +
        "m.id_medico, m.matricula, m.nombre AS m_nombre, m.apellido AS m_apellido, m.id_especialidad, " +
        "e.nombre AS nombre_especialidad, m.telefono AS m_telefono, m.correo AS m_correo " +
        "FROM citas c " +
        "INNER JOIN pacientes p ON c.id_paciente = p.id_paciente " +
        "INNER JOIN medicos m ON c.id_medico = m.id_medico " +
        "INNER JOIN especialidades e ON m.id_especialidad = e.id_especialidad ";

    public boolean insertar(Cita c) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {

            setearParametros(stmt, c);
            int filasAfectadas = stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    c.setId(keys.getInt(1));
                }
            }
            return filasAfectadas > 0;
        }
    }

    public boolean actualizar(Cita c) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_ACTUALIZAR)) {

            setearParametros(stmt, c);
            stmt.setInt(6, c.getId());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean eliminar(int idCita) throws SQLException {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_ELIMINAR)) {

            stmt.setInt(1, idCita);
            return stmt.executeUpdate() > 0;
        }
    }

    public Cita buscarPorId(int idCita) throws SQLException {
        String sql = SQL_BASE_SELECT + "WHERE c.id_cita = ?";
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(sql)) {

            stmt.setInt(1, idCita);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapearCita(rs);
                }
            }
        }
        return null;
    }

    public Paciente buscarPacientePorNombre(String nombre, String apellido) throws SQLException {
        String sql = "SELECT id_paciente FROM pacientes WHERE nombre = ? AND apellido = ?";
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, nombre);
            stmt.setString(2, apellido);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Paciente p = new Paciente();
                    p.setIdPaciente(rs.getInt(1));
                    return p;
                }
            }
        }
        return null;
    }

    public Medico buscarMedicoPorNombre(String nombre, String apellido) throws SQLException {
        // Actualizado por si necesitas buscar médicos considerando también la relación o nombre exacto
        String sql = "SELECT id_medico FROM medicos WHERE nombre = ? AND apellido = ?";
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, nombre);
            stmt.setString(2, apellido);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Medico m = new Medico();
                    m.setIdMedico(rs.getInt(1));
                    return m;
                }
            }
        }
        return null;
    }
    
    public List<Cita> listarTodas() throws SQLException {
        List<Cita> citas = new ArrayList<>();
        String sql = SQL_BASE_SELECT + "ORDER BY c.fecha DESC, c.hora DESC";

        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                citas.add(mapearCita(rs));
            }
        }
        return citas;
    }
    
    // Sugerencias para el autocompletado (máximo 8). Si se pasa "nombre", el apellido se
    // filtra por ese nombre; si con ese filtro no hay nada, se buscan todos los apellidos.
    private List<String> sugerir(String tabla, String columna, String prefijo, String nombre) {
        List<String> r = consultarSugerencias(tabla, columna, prefijo, nombre);
        if (r.isEmpty() && nombre != null && !nombre.isEmpty()) {
            r = consultarSugerencias(tabla, columna, prefijo, null);
        }
        return r;
    }

    private List<String> consultarSugerencias(String tabla, String columna, String prefijo, String nombre) {
        List<String> r = new ArrayList<>();
        boolean filtrar = nombre != null && !nombre.isEmpty();
        String sql = "SELECT DISTINCT " + columna + " FROM " + tabla + " WHERE " + columna + " LIKE ?"
                   + (filtrar ? " AND nombre = ?" : "") + " ORDER BY " + columna + " LIMIT 8";
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, prefijo + "%");
            if (filtrar) stmt.setString(2, nombre);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) r.add(rs.getString(1));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return r;
    }

    public List<String> sugerirNombresPaciente(String p)   { return sugerir("pacientes", "nombre", p, null); }
    public List<String> sugerirNombresMedico(String p)     { return sugerir("medicos", "nombre", p, null); }
    public List<String> sugerirApellidosPaciente(String p, String nombre) { return sugerir("pacientes", "apellido", p, nombre); }
    public List<String> sugerirApellidosMedico(String p, String nombre)   { return sugerir("medicos", "apellido", p, nombre); }

    private void setearParametros(PreparedStatement stmt, Cita c) throws SQLException {
        stmt.setDate(1, c.getFecha() != null ? Date.valueOf(c.getFecha()) : null);
        stmt.setTime(2, c.getHora() != null ? Time.valueOf(c.getHora()) : null);
        stmt.setString(3, c.getEstado());
        stmt.setInt(4, c.getPaciente().getIdPaciente());
        stmt.setInt(5, c.getMedico().getIdMedico());
    }

    private Cita mapearCita(ResultSet rs) throws SQLException {
        // Mapeo de Paciente asociado
        Paciente p = new Paciente();
        p.setIdPaciente(rs.getInt("id_paciente"));
        p.setDni(rs.getString("dni"));
        p.setNombre(rs.getString("p_nombre"));
        p.setApellido(rs.getString("p_apellido"));
        p.setTelefono(rs.getString("p_telefono"));
        p.setCorreo(rs.getString("p_correo"));
        Date fechaNac = rs.getDate("fecha_nacimiento");
        p.setFechaNacimiento(fechaNac != null ? fechaNac.toLocalDate() : null);
        p.setGrupoSanguineo(rs.getString("grupo_sanguineo"));
        p.setPeso(rs.getDouble("peso"));
        p.setAltura(rs.getDouble("altura"));

        // Mapeo de Medico asociado con la nueva estructura relacional
        Medico m = new Medico();
        m.setIdMedico(rs.getInt("id_medico"));
        m.setMatricula(rs.getString("matricula"));
        m.setNombre(rs.getString("m_nombre"));
        m.setApellido(rs.getString("m_apellido"));
        m.setIdEspecialidad(rs.getInt("id_especialidad"));
        m.setEspecialidad(rs.getString("nombre_especialidad")); // Nombre obtenido por el JOIN
        m.setTelefono(rs.getString("m_telefono"));
        m.setCorreo(rs.getString("m_correo"));

        // Mapeo de Cita
        Cita c = new Cita();
        c.setId(rs.getInt("id_cita"));
        
        Date fecha = rs.getDate("fecha");
        c.setFecha(fecha != null ? fecha.toLocalDate() : null);

        Time hora = rs.getTime("hora");
        c.setHora(hora != null ? hora.toLocalTime() : null);

        c.setEstado(rs.getString("estado"));
        c.setPaciente(p);
        c.setMedico(m);

        return c;
    }
}