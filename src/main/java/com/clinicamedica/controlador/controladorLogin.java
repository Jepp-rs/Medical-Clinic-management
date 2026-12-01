package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Usuario;
import com.clinicamedica.modelo.UsuarioDAO;
import com.clinicamedica.vista.frame_InicioSesion;
import com.clinicamedica.vista.frame_MenuPrincipal;

import javax.swing.JOptionPane;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class controladorLogin implements ActionListener {

    private frame_InicioSesion vista;
    private UsuarioDAO usuarioDAO;

    public controladorLogin(frame_InicioSesion vista) {
        this.vista = vista;
        this.usuarioDAO = new UsuarioDAO();
        this.vista.getBotonIniciar().addActionListener(this);

        Validador.sinEspacios(vista.getTextUsuarioNombre(), 50);
        Validador.limitar(vista.getPasswordContraseña(), 50);
        vista.getTextUsuarioNombre().setToolTipText("Nombre de usuario (sin espacios)");
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBotonIniciar()) {
            autenticar();
        }
    }

    private void autenticar() {
        String userTexto = vista.getTextUsuarioNombre().getText().trim();
        String passTexto = new String(vista.getPasswordContraseña().getPassword()).trim();

        if (userTexto.isEmpty() || passTexto.isEmpty()) {
            JOptionPane.showMessageDialog(
                vista,
                "Error: Debe ingresar tanto el usuario como la contraseña.",
                "Campos Incompletos",
                JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        try {
            Usuario usuarioAutenticado = usuarioDAO.autenticar(userTexto, passTexto);

            if (usuarioAutenticado == null) {
                JOptionPane.showMessageDialog(vista,
                    "Usuario o contraseña incorrectos.",
                    "Acceso Denegado",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            usuarioAutenticado.setFechaHoraInicioSesion(LocalDateTime.now());
            registrarInicioEnTerminal(usuarioAutenticado);

            vista.dispose();

            frame_MenuPrincipal menu = new frame_MenuPrincipal();
            menu.setLocationRelativeTo(null);
            new ControladorMenu(menu, usuarioAutenticado).iniciar();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(vista,
                "Error de Autenticación: " + ex.getMessage(),
                "Acceso Denegado",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void registrarInicioEnTerminal(Usuario u) {
        DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        String fechaHoraStr = u.getFechaHoraInicioSesion().format(formato);

        System.out.println("==================================================");
        System.out.println("[REGISTRO DE AUDITORÍA DE ACCESO - SQL]");
        System.out.println("Usuario:    " + u.getUsuario());
        System.out.println("Rol:        " + u.getRol());
        System.out.println("Fecha/Hora: " + fechaHoraStr);
        System.out.println("==================================================");
    }
}   