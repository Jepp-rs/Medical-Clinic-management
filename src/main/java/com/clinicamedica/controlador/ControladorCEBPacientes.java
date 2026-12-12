package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Paciente;
import com.clinicamedica.modelo.PacienteDAO;
import com.clinicamedica.modelo.SugerenciaDAO.Campo;
import com.clinicamedica.vista.frame_CEBPacientes;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;

public class ControladorCEBPacientes {

    private final frame_CEBPacientes vista;
    private final PacienteDAO dao = new PacienteDAO();
    private final Runnable alCambiar;
    private final Paciente actual;

    public ControladorCEBPacientes(frame_CEBPacientes vista, Paciente actual, Runnable alCambiar) {
        this.vista = vista;
        this.actual = actual;
        this.alCambiar = alCambiar;

        configurarObraSocial();                  
        if (actual != null) volcar(actual);       
        configurarCampos();                       
        configurarBotones();

        vista.getBotonCargarPaciente().addActionListener(e -> cargar());
        vista.getBotonEditarPaciente().addActionListener(e -> editar());
        vista.getBotonBorrarPaciente().addActionListener(e -> borrar());
    }

    //Preparación

    private void configurarObraSocial() {
        @SuppressWarnings("unchecked")
        JComboBox<String> combo = vista.getObraSocial();
        if (combo == null) return;

        combo.removeAllItems();
        combo.addItem("Particular");
        combo.addItem("OSDE");
        combo.addItem("PAMI");
        combo.addItem("GALENO");
        combo.addItem("SWISS MEDICAL");

    }

    private void volcar(Paciente p) {
        vista.setTitle("Paciente: " + p.getNombre() + " " + p.getApellido());
        vista.getTextoNombre().setText(p.getNombre());
        vista.getTextoApellido().setText(p.getApellido());
        vista.getTextoDni().setText(p.getDni());
        vista.getTextoTelefono().setText(p.getTelefono());
        vista.getTextoCorreo().setText(p.getCorreo());
        vista.getTextoGrupoSanguineo().setText(p.getGrupoSanguineo());
        seleccionarObraSocial(p);
    }

    private void seleccionarObraSocial(Paciente p) {
        @SuppressWarnings("unchecked")
        JComboBox<String> combo = vista.getObraSocial();
        if (combo == null || p == null) return;

        String osActual = p.getObraSocial();
        if (osActual == null || osActual.isBlank()) {
            if (combo.getItemCount() > 0) combo.setSelectedIndex(0);
            return;
        }

        String objetivo = osActual.trim();
        for (int i = 0; i < combo.getItemCount(); i++) {
            String item = combo.getItemAt(i);
            if (item != null && item.equalsIgnoreCase(objetivo)) {
                combo.setSelectedIndex(i);
                return;
            }
        }

        combo.addItem(objetivo);
        combo.setSelectedItem(objetivo);
    }

    private void configurarCampos() {
        if (actual == null) vista.setTitle("Nuevo paciente");

        Validador.soloLetras(vista.getTextoNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getTextoApellido(), Validador.MAX_NOMBRE);
        Validador.documento(vista.getTextoDni());
        Validador.telefono(vista.getTextoTelefono(), Validador.MAX_TELEFONO);
        Validador.sinEspacios(vista.getTextoCorreo(), Validador.MAX_CORREO);
        Validador.grupoSanguineo(vista.getTextoGrupoSanguineo());

        vista.getTextoNombre().setToolTipText("Solo letras");
        vista.getTextoApellido().setToolTipText("Solo letras");
        vista.getTextoDni().setToolTipText("DNI o documento extranjero (pasaporte, cédula...): "
                + Validador.MIN_DOCUMENTO + " a " + Validador.MAX_DOCUMENTO
                + " letras y números. Puntos y guiones se ignoran");
        vista.getTextoTelefono().setToolTipText("Entre 8 y 15 números");
        vista.getTextoCorreo().setToolTipText("Ej: nombre@dominio.com (opcional)");
        vista.getTextoGrupoSanguineo().setToolTipText("A+, A-, B+, B-, AB+, AB-, O+ u O- (opcional)");

        AutocompletadoCampos.grupo()
                .campo(vista.getTextoNombre(),   Campo.PAC_NOMBRE)
                .campo(vista.getTextoApellido(), Campo.PAC_APELLIDO)
                .campo(vista.getTextoDni(),      Campo.PAC_DOCUMENTO)
                .campo(vista.getTextoTelefono(), Campo.PAC_TELEFONO)
                .excluyendo(() -> actual != null ? actual.getIdPaciente() : null)
                .activar();
        AutocompletadoCampos.dominiosCorreo(vista.getTextoCorreo());
        AutocompletadoCampos.gruposSanguineos(vista.getTextoGrupoSanguineo());
    }

    private void configurarBotones() {
        boolean edicion = actual != null;
        vista.getBotonCargarPaciente().setEnabled(!edicion);
        vista.getBotonEditarPaciente().setEnabled(edicion);
        vista.getBotonBorrarPaciente().setEnabled(edicion);
    }

    //Acciones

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

    //Lectura y validación

    private Paciente leerFormulario() throws SQLException {
        if (Validador.hayErrores(vista,
                Validador.nombre(vista.getTextoNombre(), "Nombre", true),
                Validador.nombre(vista.getTextoApellido(), "Apellido", true),
                Validador.documento(vista.getTextoDni(), true),
                Validador.telefono(vista.getTextoTelefono(), false),
                Validador.correo(vista.getTextoCorreo(), false),
                Validador.grupoSanguineo(vista.getTextoGrupoSanguineo(), false))) {
            return null;
        }

        String dni = Validador.normalizarDocumento(vista.getTextoDni().getText());

        Paciente conEseDni = dao.buscarPorDni(dni);
        boolean esOtro = conEseDni != null
                && (actual == null || conEseDni.getIdPaciente() != actual.getIdPaciente());
        if (esOtro) {
            JOptionPane.showMessageDialog(vista,
                    "Ya existe un paciente con ese documento: " + conEseDni.getNombre() + " " + conEseDni.getApellido() + ".",
                    "Documento repetido", JOptionPane.WARNING_MESSAGE);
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

        if (vista.getObraSocial() != null) {
            Object seleccionada = vista.getObraSocial().getSelectedItem();
            String obraSocialTexto = seleccionada != null ? seleccionada.toString().trim() : "";
            // TODO: reemplazá setObraSocial por el setter real de texto en Paciente
            p.setObraSocial(obraSocialTexto);
        }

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