package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Paciente;
import com.clinicamedica.modelo.PacienteDAO;
import com.clinicamedica.vista.frame_CEBPacientes;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import javax.swing.JOptionPane;

/**
 * Formulario de gestión de un paciente.
 *  - actual == null  -> modo ALTA: solo se puede CARGAR.
 *  - actual != null  -> modo EDICIÓN: campos cargados, se puede EDITAR o BORRAR.
 */
public class ControladorCEBPacientes {

    private final frame_CEBPacientes vista;
    private final PacienteDAO dao = new PacienteDAO();
    private final Runnable alCambiar;
    private final Paciente actual;

    public ControladorCEBPacientes(frame_CEBPacientes vista, Paciente actual, Runnable alCambiar) {
        this.vista = vista;
        this.actual = actual;
        this.alCambiar = alCambiar;

        if (actual != null) volcar(actual);       // primero los datos...
        configurarCampos();                       // ...y después los filtros
        configurarBotones();

        vista.getBotonCargarPaciente().addActionListener(e -> cargar());
        vista.getBotonEditarPaciente().addActionListener(e -> editar());
        vista.getBotonBorrarPaciente().addActionListener(e -> borrar());
    }

    // ---------- Preparación ----------

    private void volcar(Paciente p) {
        vista.setTitle("Paciente: " + p.getNombre() + " " + p.getApellido());
        vista.getTextoNombre().setText(p.getNombre());
        vista.getTextoApellido().setText(p.getApellido());
        vista.getTextoDni().setText(p.getDni());
        vista.getTextoTelefono().setText(p.getTelefono());
        vista.getTextoCorreo().setText(p.getCorreo());
        vista.getTextoGrupoSanguineo().setText(p.getGrupoSanguineo());
    }

    private void configurarCampos() {
        if (actual == null) vista.setTitle("Nuevo paciente");

        Validador.soloLetras(vista.getTextoNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getTextoApellido(), Validador.MAX_NOMBRE);
        Validador.soloDigitos(vista.getTextoDni(), Validador.MAX_DNI);
        Validador.telefono(vista.getTextoTelefono(), Validador.MAX_TELEFONO);
        Validador.sinEspacios(vista.getTextoCorreo(), Validador.MAX_CORREO);
        Validador.grupoSanguineo(vista.getTextoGrupoSanguineo());

        vista.getTextoNombre().setToolTipText("Solo letras");
        vista.getTextoApellido().setToolTipText("Solo letras");
        vista.getTextoDni().setToolTipText("7 u 8 números, sin puntos");
        vista.getTextoTelefono().setToolTipText("Entre 8 y 15 números");
        vista.getTextoCorreo().setToolTipText("Ej: nombre@dominio.com (opcional)");
        vista.getTextoGrupoSanguineo().setToolTipText("A+, A-, B+, B-, AB+, AB-, O+ u O- (opcional)");
    }

    private void configurarBotones() {
        boolean edicion = actual != null;
        vista.getBotonCargarPaciente().setEnabled(!edicion);
        vista.getBotonEditarPaciente().setEnabled(edicion);
        vista.getBotonBorrarPaciente().setEnabled(edicion);
    }

    // ---------- Acciones ----------

    private void cargar() {
        try {
            Paciente p = leerFormulario();
            if (p == null) return;

            dao.insertar(p);
            JOptionPane.showMessageDialog(vista, "Paciente cargado correctamente.");
            alCambiar.run();
            vista.dispose();
        } catch (SQLException ex) {
            error(ex);
        }
    }

    private void editar() {
        try {
            Paciente p = leerFormulario();
            if (p == null) return;

            dao.actualizar(p);
            JOptionPane.showMessageDialog(vista, "Paciente editado correctamente.");
            alCambiar.run();
            vista.dispose();
        } catch (SQLException ex) {
            error(ex);
        }
    }

    private void borrar() {
        int r = JOptionPane.showConfirmDialog(vista,
                "¿Borrar al paciente " + actual.getNombre() + " " + actual.getApellido()
                        + " (DNI " + actual.getDni() + ")?",
                "Confirmar", JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;

        try {
            dao.eliminar(actual.getIdPaciente());
            JOptionPane.showMessageDialog(vista, "Paciente borrado correctamente.");
            alCambiar.run();
            vista.dispose();
        } catch (SQLIntegrityConstraintViolationException ex) {
            JOptionPane.showMessageDialog(vista,
                    "No se puede borrar: el paciente tiene turnos o historial asociados.\n"
                            + "Borrá primero esos registros.",
                    "Atención", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            error(ex);
        }
    }

    // ---------- Lectura y validación ----------

    // Devuelve el paciente listo para guardar, o null (avisando) si hay algún problema
    private Paciente leerFormulario() throws SQLException {
        if (Validador.hayErrores(vista,
                Validador.nombre(vista.getTextoNombre(), "Nombre", true),
                Validador.nombre(vista.getTextoApellido(), "Apellido", true),
                Validador.dni(vista.getTextoDni(), true),
                Validador.telefono(vista.getTextoTelefono(), false),
                Validador.correo(vista.getTextoCorreo(), false),
                Validador.grupoSanguineo(vista.getTextoGrupoSanguineo(), false))) {
            return null;
        }

        String dni = vista.getTextoDni().getText().trim();

        // El DNI no puede pertenecer a otro paciente
        Paciente conEseDni = dao.buscarPorDni(dni);
        boolean esOtro = conEseDni != null
                && (actual == null || conEseDni.getIdPaciente() != actual.getIdPaciente());
        if (esOtro) {
            JOptionPane.showMessageDialog(vista,
                    "Ya existe un paciente con ese DNI: " + conEseDni.getNombre() + " " + conEseDni.getApellido() + ".",
                    "DNI repetido", JOptionPane.WARNING_MESSAGE);
            vista.getTextoDni().requestFocusInWindow();
            vista.getTextoDni().selectAll();
            return null;
        }

        Paciente p = new Paciente();
        p.setNombre(Validador.normalizar(vista.getTextoNombre().getText()));
        p.setApellido(Validador.normalizar(vista.getTextoApellido().getText()));
        p.setDni(dni);
        p.setTelefono(vista.getTextoTelefono().getText().trim());
        p.setCorreo(vista.getTextoCorreo().getText().trim());
        p.setGrupoSanguineo(vista.getTextoGrupoSanguineo().getText().trim().toUpperCase());

        // Al editar se conservan los datos que este formulario no muestra
        // (antes se perdían: fecha de nacimiento, peso y altura quedaban en blanco)
        if (actual != null) {
            p.setIdPaciente(actual.getIdPaciente());
            p.setFechaNacimiento(actual.getFechaNacimiento());
            p.setPeso(actual.getPeso());
            p.setAltura(actual.getAltura());
        }
        return p;
    }

    private void error(SQLException ex) {
        ex.printStackTrace();
        JOptionPane.showMessageDialog(vista, "Error de base de datos: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
    }
}
