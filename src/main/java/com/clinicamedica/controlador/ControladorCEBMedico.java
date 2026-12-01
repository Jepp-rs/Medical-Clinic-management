package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Especialidades;
import com.clinicamedica.modelo.Medico;
import com.clinicamedica.modelo.MedicoDAO;
import com.clinicamedica.vista.frame_CEBMedicos;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import javax.swing.JOptionPane;

/**
 * Formulario de gestión de un médico.
 *  - actual == null  -> modo ALTA: solo se puede CARGAR.
 *  - actual != null  -> modo EDICIÓN: campos cargados, se puede EDITAR o BORRAR.
 */
public class ControladorCEBMedico {

    private final frame_CEBMedicos vista;
    private final MedicoDAO dao = new MedicoDAO();
    private final Runnable alCambiar;
    private final Medico actual;

    public ControladorCEBMedico(frame_CEBMedicos vista, Medico actual, Runnable alCambiar) {
        this.vista = vista;
        this.actual = actual;
        this.alCambiar = alCambiar;

        // Cargar los ítems del ComboBox de especialidades antes de volcar los datos
        cargarComboEspecialidades();

        if (actual != null) volcar(actual);        // primero los datos...
        configurarCampos();                        // ...y después los filtros
        configurarBotones();

        vista.getBotonCargarMedico().addActionListener(e -> cargar());
        vista.getBotonEditarMedico().addActionListener(e -> editar());
        vista.getBotonBorrarMedico().addActionListener(e -> borrar());
    }

    // ---------- Preparación ----------

    private void cargarComboEspecialidades() {
        // Aquí debes poblar el JComboBox de especialidades en tu vista con los datos de la BD.
        // Ejemplo genérico si tu vista tiene un método para obtener el combo:
        // vista.getComboEspecialidades().removeAllItems();
        // List<Especialidad> lista = new EspecialidadDAO().listarTodas();
        // for(Especialidad e : lista) { vista.getComboEspecialidades().addItem(e); }
        // (Nota: Sobrescribe el método toString() en tu clase Especialidad para que muestre el nombre).
    }

    private void volcar(Medico m) {
        vista.setTitle("Médico: " + m.getNombre() + " " + m.getApellido());
        vista.getMedicoNombre().setText(m.getNombre());
        vista.getMedicoApellido().setText(m.getApellido());
        
        // Seleccionar en el ComboBox la especialidad correspondiente al ID del médico
        // selectItemByEspecialidadId(m.getIdEspecialidad());
        
        vista.getMedicoMatricula().setText(m.getMatricula());
        vista.getMedicoTelefono().setText(m.getTelefono());
        vista.getMedicoCorreo().setText(m.getCorreo());
    }

    private void configurarCampos() {
        if (actual == null) vista.setTitle("Nuevo médico");

        Validador.soloLetras(vista.getMedicoNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getMedicoApellido(), Validador.MAX_NOMBRE);
        Validador.codigo(vista.getMedicoMatricula(), Validador.MAX_MATRICULA);
        Validador.telefono(vista.getMedicoTelefono(), Validador.MAX_TELEFONO);
        Validador.sinEspacios(vista.getMedicoCorreo(), Validador.MAX_CORREO);

        vista.getMedicoNombre().setToolTipText("Solo letras");
        vista.getMedicoApellido().setToolTipText("Solo letras");
        vista.getMedicoMatricula().setToolTipText("3 a 15 caracteres: letras, números o guion");
        vista.getMedicoTelefono().setToolTipText("Entre 8 y 15 números (opcional)");
        vista.getMedicoCorreo().setToolTipText("Ej: nombre@dominio.com (opcional)");
    }

    private void configurarBotones() {
        boolean edicion = actual != null;
        vista.getBotonCargarMedico().setEnabled(!edicion);
        vista.getBotonEditarMedico().setEnabled(edicion);
        vista.getBotonBorrarMedico().setEnabled(edicion);
    }

    // ---------- Acciones ----------

    private void cargar() {
        try {
            Medico m = leerFormulario();
            if (m == null) return;

            dao.insertar(m);
            JOptionPane.showMessageDialog(vista, "Médico cargado correctamente.");
            alCambiar.run();
            vista.dispose();
        } catch (SQLException ex) {
            error(ex);
        }
    }

    private void editar() {
        try {
            Medico m = leerFormulario();
            if (m == null) return;

            dao.actualizar(m);
            JOptionPane.showMessageDialog(vista, "Médico editado correctamente.");
            alCambiar.run();
            vista.dispose();
        } catch (SQLException ex) {
            error(ex);
        }
    }

    private void borrar() {
        int r = JOptionPane.showConfirmDialog(vista,
                "¿Borrar al médico " + actual.getNombre() + " " + actual.getApellido()
                        + " (matrícula " + actual.getMatricula() + ")?",
                "Confirmar", JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;

        try {
            dao.eliminar(actual.getIdMedico());
            JOptionPane.showMessageDialog(vista, "Médico borrado correctamente.");
            alCambiar.run();
            vista.dispose();
        } catch (SQLIntegrityConstraintViolationException ex) {
            JOptionPane.showMessageDialog(vista,
                    "No se puede borrar: el médico tiene turnos asociados.\n"
                            + "Borrá o reasigná primero esos turnos.",
                    "Atención", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            error(ex);
        }
    }

    // ---------- Lectura y validación ----------

    private Medico leerFormulario() throws SQLException {
        if (Validador.hayErrores(vista,
                Validador.nombre(vista.getMedicoNombre(), "Nombre", true),
                Validador.nombre(vista.getMedicoApellido(), "Apellido", true),
                Validador.matricula(vista.getMedicoMatricula(), true),
                Validador.telefono(vista.getMedicoTelefono(), false),
                Validador.correo(vista.getMedicoCorreo(), false))) {
            return null;
        }

        String matricula = vista.getMedicoMatricula().getText().trim().toUpperCase();

        // La matrícula no puede pertenecer a otro médico
        Medico conEsaMatricula = dao.buscarPorMatricula(matricula);
        boolean esOtro = conEsaMatricula != null
                && (actual == null || conEsaMatricula.getIdMedico() != actual.getIdMedico());
        if (esOtro) {
            JOptionPane.showMessageDialog(vista,
                    "Ya existe un médico con esa matrícula: " + conEsaMatricula.getNombre()
                            + " " + conEsaMatricula.getApellido() + ".",
                    "Matrícula repetida", JOptionPane.WARNING_MESSAGE);
            vista.getMedicoMatricula().requestFocusInWindow();
            vista.getMedicoMatricula().selectAll();
            return null;
        }

        Medico m = new Medico();
        m.setNombre(Validador.normalizar(vista.getMedicoNombre().getText()));
        m.setApellido(Validador.normalizar(vista.getMedicoApellido().getText()));
        
        // Obtener el ID de la especialidad seleccionada en el ComboBox (ejemplo)
        // Especialidad espSeleccionada = (Especialidad) vista.getComboEspecialidades().getSelectedItem();
        // m.setIdEspecialidad(espSeleccionada.getIdEspecialidad());
        
        m.setMatricula(matricula);
        m.setTelefono(vista.getMedicoTelefono().getText().trim());
        m.setCorreo(vista.getMedicoCorreo().getText().trim());
        if (actual != null) m.setIdMedico(actual.getIdMedico());
        return m;
    }

    private void error(SQLException ex) {
        ex.printStackTrace();
        JOptionPane.showMessageDialog(vista, "Error de base de datos: " + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
    }
}