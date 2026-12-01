package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Usuario;
import com.clinicamedica.vista.*;

import java.awt.CardLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

public class ControladorMenu {

    private final frame_MenuPrincipal vista;
    private final Usuario usuarioActual;
    private final CardLayout cards = new CardLayout();
    private final Map<JButton, String> destinos = new LinkedHashMap<>();
    private JButton botonActivo;
    private ControladorInicio ctrlInicio;
    private ControladorRoles ctrlRoles;
    

    public ControladorMenu(frame_MenuPrincipal vista, Usuario usuario) {
        this.vista = vista;
        this.usuarioActual = usuario;
    }

    public void iniciar() {
        vista.getPanelContenido().setLayout(cards);
        mostrarDatosUsuario();
        registrarPaneles();

        vista.getBotonCerrarSesion().addActionListener(e -> cerrarSesion());

        if (usuarioActual != null) {
            aplicarPermisos(usuarioActual.getRol());
        }

        mostrar(vista.getBotonInicio());
        vista.setVisible(true);
    }

    // ---------- Construcción ----------

    private void mostrarDatosUsuario() {
        if (usuarioActual == null) return;
        vista.setUsuarioNombre(usuarioActual.getUsuario());
        vista.setUsuarioRol(usuarioActual.getRol());
    }

    private void registrarPaneles() {
        frame_Inicio    pInicio    = new frame_Inicio();
        panel_Pacientes pPacientes = new panel_Pacientes();
        panel_Citas     pCitas     = new panel_Citas();
        panel_Historial pHistorial = new panel_Historial();
        panel_Medicos   pMedicos   = new panel_Medicos();
        panel_Reportes  pReportes  = new panel_Reportes();
        frame_Roles pRoles = new frame_Roles();

        // Controladores: cada uno enlazado a SU panel
        ctrlInicio = new ControladorInicio(pInicio);
        new ControladorPaciente(pPacientes);
        new ControladorTurnos(pCitas);
        new ControladorMedico(pMedicos);
        new ControladorHistorial(pHistorial);
        configurarReportes(pReportes);
        ctrlRoles = new ControladorRoles(pRoles);

        registrar(vista.getBotonInicio(),    "INICIO",    pInicio);
        registrar(vista.getBotonPacientes(), "PACIENTES", pPacientes);
        registrar(vista.getBotonTurnos(),    "TURNOS",    pCitas);
        registrar(vista.getBotonHistorial(), "HISTORIAL", pHistorial);
        registrar(vista.getBotonMedicos(),   "MEDICOS",   pMedicos);
        registrar(vista.getBotonRoles(),     "ROLES",     pRoles);
        registrar(vista.getBotonReportes(),  "REPORTES",  pReportes);
    }

    private void configurarReportes(panel_Reportes p) {
        p.getBotonReporte_UltimosAgregados().addActionListener(e ->
            GestorReportes.imprimirReporte_UltimosPacientesAgregados());
        p.getBotonReporte_PorEspecialidad().addActionListener(e ->
            GestorReportes.imprimirReporte_PorEspecialidad());
        p.getBotonReporte_PorEstado().addActionListener(e ->
            GestorReportes.imprimirReporte_MedPorEstado());
        p.getBotonReporte_MedPorEspecialidad().addActionListener(e ->
            GestorReportes.imprimirReporte_medPorEspecialidad());
    }

    // ---------- Permisos ----------

    /** Oculta botones según el rol. Edita los casos para definir qué ve cada rol. */
    private void aplicarPermisos(String rol) {
        if (rol == null) return;

        switch (rol.toUpperCase()) {
            case "ADMINISTRADOR":
                break; // ve todo

            case "MEDICO":
                ocultar(vista.getBotonRoles(), vista.getBotonMedicos(), vista.getBotonReportes());
                break;

            case "RECEPCIONISTA":
                ocultar(vista.getBotonRoles(), vista.getBotonMedicos(),
                        vista.getBotonHistorial(), vista.getBotonReportes());
                break;

            default: // rol desconocido: solo Inicio y Cerrar Sesión
                ocultar(vista.getBotonPacientes(), vista.getBotonTurnos(),
                        vista.getBotonHistorial(), vista.getBotonMedicos(),
                        vista.getBotonRoles(), vista.getBotonReportes());
                break;
        }
    }

    private void ocultar(JButton... botones) {
        JPanel panel = vista.getPanelBotones();
        for (JButton boton : botones) {
            panel.remove(boton);
            destinos.remove(boton);
        }
        panel.revalidate();
        panel.repaint();
    }

    // ---------- Navegación ----------

    private void registrar(JButton boton, String clave, JComponent panel) {
        destinos.put(boton, clave);
        vista.getPanelContenido().add(panel, clave);
        boton.addActionListener(e -> {
            if (boton == botonActivo && boton != vista.getBotonInicio()) {
                mostrar(vista.getBotonInicio());
            } else {
                mostrar(boton);
            }
        });
    }

   private void mostrar(JButton boton) {
        botonActivo = boton;
        cards.show(vista.getPanelContenido(), destinos.get(boton));
        vista.setBotonSeleccionado(boton);

        if (boton == vista.getBotonInicio()) {
            ctrlInicio.actualizar();
        } else if (boton == vista.getBotonRoles()) {
            ctrlRoles.actualizar();
        }
    }

    private void cerrarSesion() {
        int r = JOptionPane.showConfirmDialog(vista, "¿Cerrar sesión?", "Confirmar",
                JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            vista.dispose();
            frame_InicioSesion vistaLogin = new frame_InicioSesion();
            new controladorLogin(vistaLogin);
            vistaLogin.setLocationRelativeTo(null);
            vistaLogin.setVisible(true);
        }
    }
}