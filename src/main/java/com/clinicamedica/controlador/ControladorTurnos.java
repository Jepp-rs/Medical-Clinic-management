package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Cita;
import com.clinicamedica.modelo.CitaDAO;
import com.clinicamedica.modelo.SugerenciaDAO.Campo;
import com.clinicamedica.vista.frame_CEBTurnos;
import com.clinicamedica.vista.panel_Citas;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class ControladorTurnos {

    private final panel_Citas vista;
    private final CitaDAO dao = new CitaDAO();

    // Turnos que se ven en la tabla, en el mismo orden que las filas
    private final List<Cita> filas = new ArrayList<>();
    private frame_CEBTurnos formulario;   // ventana de gestión abierta (si hay)

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"PACIENTES", "MEDICO", "ESPECIALIDAD", "FECHA", "ESTADO"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public ControladorTurnos(panel_Citas vista) {
        this.vista = vista;

        JTable tabla = vista.getTablaTurnos();
        tabla.setModel(modelo);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Filtros de escritura en los campos de búsqueda
        Validador.soloLetras(vista.getBuscaPacNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getBuscarPacApellido(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getBuscarMedNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getBuscarMedApellido(), Validador.MAX_NOMBRE);

        vista.getBuscaPacNombre().setToolTipText("Nombre del paciente (solo letras)");
        vista.getBuscarPacApellido().setToolTipText("Apellido del paciente (solo letras)");
        vista.getBuscarMedNombre().setToolTipText("Nombre del médico (solo letras)");
        vista.getBuscarMedApellido().setToolTipText("Apellido del médico (solo letras)");

        // Autocompletado en cascada, por separado para el paciente y para el médico
        AutocompletadoCampos.grupo()
                .campo(vista.getBuscaPacNombre(),   Campo.PAC_NOMBRE)
                .campo(vista.getBuscarPacApellido(), Campo.PAC_APELLIDO)
                .activar();
        AutocompletadoCampos.grupo()
                .campo(vista.getBuscarMedNombre(),   Campo.MED_NOMBRE)
                .campo(vista.getBuscarMedApellido(), Campo.MED_APELLIDO)
                .activar();

        // Buscar con el botón o con Enter en cualquier campo
        ActionListener buscar = e -> refrescar();
        vista.getBotonBuscar().addActionListener(buscar);
        for (JTextField f : new JTextField[]{vista.getBuscaPacNombre(), vista.getBuscarPacApellido(),
                                             vista.getBuscarMedNombre(), vista.getBuscarMedApellido()}) {
            f.addActionListener(buscar);
        }

        // Botón para dar de alta (formulario vacío)
        vista.getBotonNuevo().addActionListener(e -> abrirFormulario(null));

        // Click en una fila: abre la gestión con los datos de ese turno
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || e.getClickCount() != 1) return;
                int fila = tabla.rowAtPoint(e.getPoint());
                if (fila < 0) return;                                  // click fuera de las filas
                int idx = tabla.convertRowIndexToModel(fila);
                if (idx < filas.size()) abrirFormulario(filas.get(idx));
            }
        });

        refrescar();
    }

    private void abrirFormulario(Cita cita) {
        if (formulario != null) formulario.dispose();    // una sola ventana de gestión a la vez

        frame_CEBTurnos ceb = new frame_CEBTurnos();
        new ControladorCEBTurnos(ceb, cita, this::refrescar);
        ceb.pack();
        ceb.setLocationRelativeTo(SwingUtilities.getWindowAncestor(vista));
        ceb.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                vista.getTablaTurnos().clearSelection();
                if (formulario == ceb) formulario = null;
            }
        });
        formulario = ceb;
        ceb.setVisible(true);
        ceb.toFront();
    }

    // Recarga la tabla aplicando los filtros de búsqueda (vacíos = sin filtro)
    public void refrescar() {
        try {
            String pn = vista.getBuscaPacNombre().getText();
            String pa = vista.getBuscarPacApellido().getText();
            String mn = vista.getBuscarMedNombre().getText();
            String ma = vista.getBuscarMedApellido().getText();

            List<Cita> citas = dao.listarTodas();
            modelo.setRowCount(0);
            filas.clear();

            for (Cita c : citas) {
                if (!Validador.coincide(c.getPaciente().getNombre(), pn)) continue;
                if (!Validador.coincide(c.getPaciente().getApellido(), pa)) continue;
                if (!Validador.coincide(c.getMedico().getNombre(), mn)) continue;
                if (!Validador.coincide(c.getMedico().getApellido(), ma)) continue;

                String fecha = (c.getFecha() != null && c.getHora() != null)
                        ? c.getFecha().atTime(c.getHora()).format(Validador.FECHA_HORA) : "";
                filas.add(c);
                modelo.addRow(new Object[]{
                    c.getPaciente().getNombre() + " " + c.getPaciente().getApellido(),
                    c.getMedico().getNombre() + " " + c.getMedico().getApellido(),
                    c.getMedico().getEspecialidad(),
                    fecha,
                    c.getEstado()
                });
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(vista, "Error al cargar turnos: " + ex.getMessage());
        }
    }
}
