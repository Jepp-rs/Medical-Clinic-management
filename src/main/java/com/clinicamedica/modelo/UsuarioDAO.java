package com.clinicamedica.modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UsuarioDAO {

    private static final String SQL_AUTENTICAR = 
        "SELECT usuario, clave, rol FROM usuarios WHERE usuario = ?";

    public Usuario autenticar(String usuarioIngresado, String contrasenaIngresada) throws Exception {
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(SQL_AUTENTICAR)) {

            stmt.setString(1, usuarioIngresado);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String passBD = rs.getString("clave");
                    if (passBD.equals(contrasenaIngresada)) {
                        Usuario user = new Usuario();
                        user.setUsuario(rs.getString("usuario"));
                        user.setContrasena(passBD);
                        user.setRol(rs.getString("rol"));
                        return user;
                    } else {
                        throw new Exception("Contraseña incorrecta.");
                    }
                } else {
                    throw new Exception("El usuario '" + usuarioIngresado + "' no existe.");
                }
            }
        } catch (SQLException e) {
            throw new Exception("Error al conectar con la base de datos: " + e.getMessage(), e);
        }
    }
}