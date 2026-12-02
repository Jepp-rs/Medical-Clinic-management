package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Cita;
import com.clinicamedica.modelo.CitaDAO;
import com.clinicamedica.modelo.Medico;
import com.clinicamedica.modelo.Paciente;
import com.clinicamedica.vista.frame_CEBPacientes;
import com.clinicamedica.vista.frame_CEBTurnos;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import javax.swing.JOptionPane;
import javax.swing.text.JTextComponent;

/**
 * Formulario de gestión de un turno.
 *  - actual == null  -> modo ALTA: solo se puede CARGAR.
 *  - actual != null  -> modo EDICIÓN: campos cargados, se puede EDITAR o BORRAR ese turno exacto.
 */
public class ControladorCEBTurnos {

    private final frame_CEBTurnos vista;
    private final CitaDAO dao = new CitaDAO();
    private final Runnable alCambiar;
    private final Cita actual;

    public ControladorCEBTurnos(frame_CEBTurnos vista, Cita actual, Runnable alCambiar) {
        this.vista = vista;
        this.actual = actual;
        this.alCambiar = alCambiar;

        if (actual != null) volcar(actual);       // primero los datos...
        configurarCampos();                       // ...y después los filtros
        configurarBotones();

        vista.getBotonCargarTurno().addActionListener(e -> cargar());
        vista.getBotonEditarTurno().addActionListener(e -> editar());
        vista.getBotonBorrarTurno().addActionListener(e -> borrar());
    }

    // ---------- Preparación ----------

    private void volcar(Cita c) {
        vista.setTitle("Turno de " + c.getPaciente().getNombre() + " " + c.getPaciente().getApellido());
        vista.getTextoPacienteNombre().setText(c.getPaciente().getNombre());
        vista.getTextoPacienteApellido().setText(c.getPaciente().getApellido());
        vista.getTextoMedicoNombre().setText(c.getMedico().getNombre());
        vista.getTextoMedicoApellido().setText(c.getMedico().getApellido());
        vista.setFechaHoraTurno(c.getFecha(), c.getHora());
    }

    private void configurarCampos() {
        if (actual == null) vista.setTitle("Nuevo turno");

        Validador.soloLetras(vista.getTextoPacienteNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getTextoPacienteApellido(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getTextoMedicoNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getTextoMedicoApellido(), Validador.MAX_NOMBRE);

        vista.getTextoPacienteNombre().setToolTipText("Nombre de un paciente ya registrado");
        vista.getTextoPacienteApellido().setToolTipText("Apellido de un paciente ya registrado");
        vista.getTextoMedicoNombre().setToolTipText("Nombre de un médico ya registrado");
        vista.getTextoMedicoApellido().setToolTipText("Apellido de un médico ya registrado");

        // Autocompletado: el apellido se filtra por el nombre ya escrito (si coincide con alguno)
        new Autocompletar(vista.getTextoPacienteNombre(),   dao::sugerirNombresPaciente);
        new Autocompletar(vista.getTextoPacienteApellido(),
                p -> dao.sugerirApellidosPaciente(p, vista.getTextoPacienteNombre().getText().trim()));
        new Autocompletar(vista.getTextoMedicoNombre(),     dao::sugerirNombresMedico);
        new Autocompletar(vista.getTextoMedicoApellido(),
                p -> dao.sugerirApellidosMedico(p, vista.getTextoMedicoNombre().getText().trim()));
    }

    private void configurarBotones() {
        boolean edicion = actual != null;
        vista.getBotonCargarTurno().setEnabled(!edicion);
        vista.getBotonEditarTurno().setEnabled(edicion);
        vista.getBotonBorrarTurno().setEnabled(edicion);
    }

    // ---------- Acciones ----------

    private void cargar() {
        try {
            Datos d = leerFormulario();
            if (d == null) return;

            Cita c = new Cita();
            c.setPaciente(d.paciente);
            c.setMedico(d.medico);
            c.setFecha(d.fecha);
            c.setHora(d.hora);
            c.setEstado("PENDIENTE");

            if (dao.insertar(c)) {
                info("Turno cargado correctamente.");
                alCambiar.run();
                vista.dispose();
            }
        } catch (SQLException ex) {
            error(ex);
        }
    }

    // Modifica exactamente el turno seleccionado (paciente, médico, fecha y hora); conserva su estado
    private void editar() {
        try {
            Datos d = leerFormulario();
            if (d == null) return;

            Cita c = new Cita();
            c.setId(actual.getId());
            c.setEstado(actual.getEstado());
            c.setPaciente(d.paciente);
            c.setMedico(d.medico);
            c.setFecha(d.fecha);
            c.setHora(d.hora);

            if (dao.actualizar(c)) {
                info("Turno editado correctamente.");
                alCambiar.run();
                vista.dispose();
            }
        } catch (SQLException ex) {
            error(ex);
        }
    }

    private void borrar() {
        String detalle = actual.getPaciente().getNombre() + " " + actual.getPaciente().getApellido()
                + " con " + actual.getMedico().getNombre() + " " + actual.getMedico().getApellido()
                + " el " + actual.getFecha().format(Validador.FECHA) + " a las " + actual.getHora().format(Validador.HORA);
        int r = JOptionPane.showConfirmDialog(vista, "¿Borrar el turno de " + detalle + "?",
                "Confirmar", JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;

        try {
            if (dao.eliminar(actual.getId())) {
                info("Turno borrado correctamente.");
                alCambiar.run();
                vista.dispose();
            }
        } catch (SQLException ex) {
            error(ex);
        }
    }

    // ---------- Lectura y validación ----------

    private static class Datos {
        Paciente paciente; Medico medico; LocalDate fecha; LocalTime hora;
    }

    // Lee y valida el formulario; devuelve null (y avisa) si hay algún problema
    private Datos leerFormulario() throws SQLException {
        if (Validador.hayErrores(vista,
                Validador.nombre(vista.getTextoPacienteNombre(), "Nombre del paciente", true),
                Validador.nombre(vista.getTextoPacienteApellido(), "Apellido del paciente", true),
                Validador.nombre(vista.getTextoMedicoNombre(), "Nombre del médico", true),
                Validador.nombre(vista.getTextoMedicoApellido(), "Apellido del médico", true))) {
            return null;
        }

        if (vista.getDatePicker().getDate() == null) {
            rechazar("Elegí una fecha válida (DD/MM/AAAA).", vista.getDatePicker().getComponentDateTextField());
            return null;
        }
        if (vista.getTimePicker().getTime() == null) {
            rechazar("Elegí una hora válida (HH:MM).", vista.getTimePicker().getComponentTimeTextField());
            return null;
        }

        Datos d = new Datos();
        d.fecha = vista.getDatePicker().getDate();
        d.hora = vista.getTimePicker().getTime().withSecond(0).withNano(0);

        String pNom = Validador.normalizar(vista.getTextoPacienteNombre().getText());
        String pApe = Validador.normalizar(vista.getTextoPacienteApellido().getText());
        String mNom = Validador.normalizar(vista.getTextoMedicoNombre().getText());
        String mApe = Validador.normalizar(vista.getTextoMedicoApellido().getText());

        // Si no se tocaron los nombres se reutiliza el paciente/médico del turno (por id),
        // así no se confunde con un homónimo. Solo se busca por nombre si cambiaron.
        d.paciente = (actual != null && igual(pNom, actual.getPaciente().getNombre())
                                     && igual(pApe, actual.getPaciente().getApellido()))
                ? actual.getPaciente()
                : dao.buscarPacientePorNombre(pNom, pApe);
        if (d.paciente == null) {
            ofrecerAltaPaciente(pNom, pApe);
            return null;
        }

        d.medico = (actual != null && igual(mNom, actual.getMedico().getNombre())
                                   && igual(mApe, actual.getMedico().getApellido()))
                ? actual.getMedico()
                : dao.buscarMedicoPorNombre(mNom, mApe);
        if (d.medico == null) {
            rechazar("No existe el médico " + mNom + " " + mApe
                    + ".\nRegistralo primero en la pestaña Médicos.", vista.getTextoMedicoNombre());
            return null;
        }

        // No se agenda en el pasado (al editar solo se controla si cambió la fecha u hora)
        boolean cambioHorario = actual == null
                || !d.fecha.equals(actual.getFecha())
                || !mismaHora(d.hora, actual.getHora());
        if (cambioHorario && LocalDateTime.of(d.fecha, d.hora).isBefore(LocalDateTime.now())) {
            rechazar("No se puede dar un turno en una fecha y hora que ya pasó.",
                    vista.getDatePicker().getComponentDateTextField());
            return null;
        }

        // Sin turnos superpuestos para el mismo médico ni para el mismo paciente
        for (Cita c : dao.listarTodas()) {
            if (actual != null && c.getId() == actual.getId()) continue;
            if (cancelada(c)) continue;
            if (!d.fecha.equals(c.getFecha()) || !mismaHora(d.hora, c.getHora())) continue;

            if (c.getMedico().getIdMedico() == d.medico.getIdMedico()) {
                rechazar("Ese médico ya tiene un turno en esa fecha y hora.", vista.getTimePicker().getComponentTimeTextField());
                return null;
            }
            if (c.getPaciente().getIdPaciente() == d.paciente.getIdPaciente()) {
                rechazar("Ese paciente ya tiene un turno en esa fecha y hora (con otro médico).",
                        vista.getTimePicker().getComponentTimeTextField());
                return null;
            }
        }
        return d;
    }

    // ---------- Auxiliares ----------

    // Avisa que el paciente no existe y, si el usuario quiere, abre el alta con nombre y apellido ya escritos
    private void ofrecerAltaPaciente(String nombre, String apellido) {
        Object[] opciones = {"Sí, cargarlo", "No"};
        int r = JOptionPane.showOptionDialog(vista,
                "El paciente " + nombre + " " + apellido + " no está registrado.\n¿Desea cargarlo ahora?",
                "Paciente no registrado", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, opciones, opciones[0]);
        if (r != 0) {
            vista.getTextoPacienteNombre().requestFocusInWindow();
            return;
        }

        frame_CEBPacientes ceb = new frame_CEBPacientes();
        new ControladorCEBPacientes(ceb, null, () -> { });
        ceb.getTextoNombre().setText(nombre);
        ceb.getTextoApellido().setText(apellido);
        ceb.pack();
        ceb.setLocationRelativeTo(vista);
        ceb.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                vista.toFront();   // al terminar, se vuelve al turno para apretar CARGAR
            }
        });
        ceb.setVisible(true);
    }

    private static boolean igual(String a, String b) {
        return b != null && a.equalsIgnoreCase(Validador.normalizar(b));
    }

    private static boolean mismaHora(LocalTime a, LocalTime b) {
        return b != null && a.truncatedTo(ChronoUnit.MINUTES).equals(b.truncatedTo(ChronoUnit.MINUTES));
    }

    private static boolean cancelada(Cita c) {
        return c.getEstado() != null && c.getEstado().toUpperCase().startsWith("CANCEL");
    }

    private void rechazar(String mensaje, JTextComponent campo) {
        JOptionPane.showMessageDialog(vista, mensaje, "Atención", JOptionPane.WARNING_MESSAGE);
        campo.requestFocusInWindow();
        campo.selectAll();
    }

    private void info(String m) { JOptionPane.showMessageDialog(vista, m); }

    private void error(SQLException ex) {
        ex.printStackTrace();
        JOptionPane.showMessageDialog(vista, "Error de base de datos: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
    }
}
