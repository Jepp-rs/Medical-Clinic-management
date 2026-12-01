package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Paciente;
import com.clinicamedica.modelo.PacienteDAO;
import com.clinicamedica.vista.frame_CEBPacientes;
import com.clinicamedica.vista.panel_Pacientes;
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

public class ControladorPaciente {

    private final panel_Pacientes vista;
    private final PacienteDAO dao = new PacienteDAO();

    // Pacientes que se ven en la tabla, en el mismo orden que las filas
    private final List<Paciente> filas = new ArrayList<>();
    private frame_CEBPacientes formulario;   // ventana de gestión abierta (si hay)

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"DNI", "NOMBRE", "APELLIDO", "GRUPO SANGUÍNEO", "CORREO", "TELÉFONO", "OBRA SOCIAL"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public ControladorPaciente(panel_Pacientes vista) {
        this.vista = vista;

        JTable tabla = vista.getTablaPacientes();
        tabla.setModel(modelo);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Filtros de escritura en los campos de búsqueda
        Validador.soloLetras(vista.getBuscarPacNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getBuscarPacApellido(), Validador.MAX_NOMBRE);
        Validador.soloDigitos(vista.getBuscarPacDNI(), Validador.MAX_DNI);
        Validador.grupoSanguineo(vista.getBuscarPacGrupoSanguineo());

        vista.getBuscarPacNombre().setToolTipText("Nombre (solo letras)");
        vista.getBuscarPacApellido().setToolTipText("Apellido (solo letras)");
        vista.getBuscarPacDNI().setToolTipText("DNI (solo números)");
        vista.getBuscarPacGrupoSanguineo().setToolTipText("Grupo Sanguineo");

        // Buscar con el botón o con Enter en cualquier campo
        ActionListener buscar = e -> refrescar();
        vista.getBotonBuscar().addActionListener(buscar);
        for (JTextField f : new JTextField[]{vista.getBuscarPacNombre(), vista.getBuscarPacApellido(),
                                             vista.getBuscarPacDNI(), vista.getBuscarPacGrupoSanguineo()}) {
            f.addActionListener(buscar);
        }

        vista.getBotonNuevoPaciente().addActionListener(e -> abrirFormulario(null));

        // Click en una fila: abre la gestión con los datos de ese paciente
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

    private void abrirFormulario(Paciente paciente) {
        if (formulario != null) formulario.dispose();    // una sola ventana de gestión a la vez

        frame_CEBPacientes ceb = new frame_CEBPacientes();
        new ControladorCEBPacientes(ceb, paciente, this::refrescar);
        ceb.pack();
        ceb.setLocationRelativeTo(SwingUtilities.getWindowAncestor(vista));
        ceb.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                vista.getTablaPacientes().clearSelection();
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
            String nomFiltro = vista.getBuscarPacNombre().getText();
            String apeFiltro = vista.getBuscarPacApellido().getText();
            String dniFiltro = vista.getBuscarPacDNI().getText();
            String telFiltro = vista.getBuscarPacGrupoSanguineo().getText();
            String obraFiltro = vista.getIObraSeleccionada();

            List<Paciente> pacientes = dao.listarTodos();
            modelo.setRowCount(0);
            filas.clear();

            for (Paciente p : pacientes) {
                if (!Validador.coincide(p.getDni(), dniFiltro)) continue;
                if (!Validador.coincide(p.getNombre(), nomFiltro)) continue;
                if (!Validador.coincide(p.getApellido(), apeFiltro)) continue;
                if (!Validador.coincide(p.getTelefono(), telFiltro)) continue;
                if (!coincideObraSocial(p.getObraSocial(), obraFiltro)) continue;

                filas.add(p);
                modelo.addRow(new Object[]{
                    p.getDni(),
                    p.getNombre(),
                    p.getApellido(),
                    p.getGrupoSanguineo(),
                    p.getCorreo(),
                    p.getTelefono(),
                    p.getObraSocial()
                });
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(vista, "Error al cargar pacientes: " + ex.getMessage());
        }
    }

    private boolean coincideObraSocial(String obraPaciente, String obraFiltro) {
        if (obraFiltro == null || obraFiltro.isBlank() || "Todas".equalsIgnoreCase(obraFiltro.trim())) {
            return true;
        }
        if (obraPaciente == null) {
            return false;
        }
        return obraPaciente.trim().equalsIgnoreCase(obraFiltro.trim());
    }
}