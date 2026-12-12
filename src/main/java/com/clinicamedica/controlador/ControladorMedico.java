package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Medico;
import com.clinicamedica.modelo.MedicoDAO;
import com.clinicamedica.modelo.SugerenciaDAO.Campo;
import com.clinicamedica.vista.frame_CEBMedicos;
import com.clinicamedica.vista.panel_Medicos;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class ControladorMedico {

    private final panel_Medicos vista;
    private final MedicoDAO dao = new MedicoDAO();

    // Médicos que se ven en la tabla, en el mismo orden que las filas
    private final List<Medico> filas = new ArrayList<>();
    private frame_CEBMedicos formulario;    // ventana de gestión abierta (si hay)

    private final DefaultTableModel modeloTabla = new DefaultTableModel(
            new Object[]{"NOMBRE", "APELLIDO", "ESPECIALIDAD", "MATRÍCULA", "ESTADO"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int col) {
            return false;
        }
    };

    public ControladorMedico(panel_Medicos vista) {
        this.vista = vista;

        JTable tabla = vista.getTablaMedicos();
        tabla.setModel(modeloTabla);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Filtros de escritura en los campos de texto
        Validador.soloLetras(vista.getBuscaMedNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getBuscarMedApellido(), Validador.MAX_NOMBRE);
        if (vista.getBuscarMedMatricula() != null) {
            Validador.codigo(vista.getBuscarMedMatricula(), Validador.MAX_MATRICULA);
            vista.getBuscarMedMatricula().setToolTipText("Matrícula (letras sin tilde, números o guion)");
        }

        vista.getBuscaMedNombre().setToolTipText("Nombre (solo letras)");
        vista.getBuscarMedApellido().setToolTipText("Apellido (solo letras)");

        // Autocompletado en cascada: cada casilla solo ofrece valores de médicos que cumplen con lo
        // ya escrito en las otras y con lo elegido en los combos de especialidad, horario y estado
        AutocompletadoCampos.grupo()
                .campo(vista.getBuscaMedNombre(),   Campo.MED_NOMBRE)
                .campo(vista.getBuscarMedApellido(), Campo.MED_APELLIDO)
                .campo(vista.getBuscarMedMatricula(), Campo.MED_MATRICULA)
                .conCondiciones(() -> {
                    Map<Campo, String> c = new EnumMap<>(Campo.class);
                    AutocompletadoCampos.agregar(c, Campo.MED_ESPECIALIDAD,
                            AutocompletadoCampos.valorCombo(vista.getBuscarMedEspecialidad().getSelectedItem()));
                    AutocompletadoCampos.agregar(c, Campo.MED_TURNO,
                            AutocompletadoCampos.valorCombo(vista.getBuscarMedTurnos().getSelectedItem()));
                    AutocompletadoCampos.agregar(c, Campo.MED_ESTADO,
                            AutocompletadoCampos.valorCombo(vista.getBuscarMedEstado().getSelectedItem()));
                    return c;
                })
                .activar();

        // Buscar con el botón o con Enter en los campos de texto
        ActionListener buscar = e -> refrescar();
        vista.getBotonBuscar().addActionListener(buscar);
        for (JTextField f : new JTextField[]{
            vista.getBuscaMedNombre(),
            vista.getBuscarMedApellido(),
            vista.getBuscarMedMatricula() // Cambiá este getter al nombre real de tu campo MAT.
        }) {
            if (f != null) {
                f.addActionListener(buscar);
            }
        }

        // Refrescar automáticamente al cambiar las opciones en los ComboBox
        vista.getBuscarMedEspecialidad().addActionListener(buscar);
        vista.getBuscarMedEstado().addActionListener(buscar);
        vista.getBuscarMedTurnos().addActionListener(buscar);

        // Botón para dar de alta (formulario vacío)
        vista.getBotonNuevo().addActionListener(e -> abrirFormulario(null));

        // Click en una fila: abre la gestión con los datos de ese médico
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() != 1) return;
                int fila = tabla.rowAtPoint(e.getPoint());
                if (fila < 0) return;                // click fuera de las filas
                int idx = tabla.convertRowIndexToModel(fila);
                if (idx < filas.size()) abrirFormulario(filas.get(idx));
            }
        });

        refrescar();
    }

    private void abrirFormulario(Medico medico) {
        if (formulario != null) formulario.dispose();    // una sola ventana de gestión a la vez

        frame_CEBMedicos ceb = new frame_CEBMedicos();
        new ControladorCEBMedico(ceb, medico, this::refrescar);
        ceb.pack();
        ceb.setLocationRelativeTo(SwingUtilities.getWindowAncestor(vista));
        ceb.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                vista.getTablaMedicos().clearSelection();
                if (formulario == ceb) formulario = null;
            }
        });
        formulario = ceb;
        ceb.setVisible(true);
        ceb.toFront();
    }

    // Recarga la tabla aplicando todos los filtros de búsqueda
    public void refrescar() {
        try {
            String nombre = vista.getBuscaMedNombre().getText();
            String apellido = vista.getBuscarMedApellido().getText();
            String matricula = vista.getBuscarMedMatricula() != null
                    ? vista.getBuscarMedMatricula().getText() : "";

            String especialidad = valorCombo(vista.getBuscarMedEspecialidad().getSelectedItem());
            String turnoSeleccionado = valorCombo(vista.getBuscarMedTurnos().getSelectedItem());
            String estadoSeleccionado = valorCombo(vista.getBuscarMedEstado().getSelectedItem());

            List<Medico> medicos = dao.listarTodos();
            modeloTabla.setRowCount(0);
            filas.clear();

            for (Medico m : medicos) {
                if (!Validador.coincide(m.getNombre(), nombre)) continue;
                if (!Validador.coincide(m.getApellido(), apellido)) continue;
                if (!Validador.coincide(m.getMatricula(), matricula)) continue;
                if (!coincideSeleccion(m.getEspecialidad(), especialidad)) continue;
                if (!coincideSeleccion(m.getTurno(), turnoSeleccionado)) continue;
                if (!coincideSeleccion(m.getEstado(), estadoSeleccionado)) continue;

                filas.add(m);
                modeloTabla.addRow(new Object[]{
                    m.getNombre(),
                    m.getApellido(),
                    m.getEspecialidad(),
                    m.getMatricula() != null ? m.getMatricula() : "N/A",
                    m.getEstado() != null ? m.getEstado() : "ACTIVO",
                    m.getTurno()
                });
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(vista, "Error al cargar médicos: " + ex.getMessage());
        }
    }

    private String valorCombo(Object item) {
        return item != null ? item.toString() : "";
    }

    private boolean coincideSeleccion(String valorMedico, String filtro) {
        if (filtro == null || filtro.isBlank()
                || "Todas".equalsIgnoreCase(filtro.trim())
                || "Todos".equalsIgnoreCase(filtro.trim())) {
            return true;
        }
        if (valorMedico == null) {
            return false;
        }
        return valorMedico.trim().equalsIgnoreCase(filtro.trim());
    }
}