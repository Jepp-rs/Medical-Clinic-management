package com.clinicamedica.main;

import com.clinicamedica.modelo.ConexionSQL;
import com.clinicamedica.vista.frame_InicioSesion;
import com.clinicamedica.controlador.controladorLogin;
import com.clinicamedica.controlador.controladorLogin;
import java.sql.Connection;



public class Main {

    
    public static void main(String[] args) {
               
        try (Connection conn = ConexionSQL.getConexion()) {
            if (conn != null) {
                System.out.println("Se ha conectado a MariaDB");
            }
        } catch (Exception e) {
            System.err.println("Error al conectar: " + e.getMessage());
        }
        
        java.awt.EventQueue.invokeLater(new Runnable() {
            @Override
            public void run() {

                frame_InicioSesion vistaLogin = new frame_InicioSesion();
                
                controladorLogin controlador = new controladorLogin(vistaLogin);
                
                vistaLogin.setLocationRelativeTo(null);
                vistaLogin.setVisible(true);
            }
        });
    }
        
}