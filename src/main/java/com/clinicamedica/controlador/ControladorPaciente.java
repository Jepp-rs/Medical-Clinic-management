package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Paciente;
import com.clinicamedica.modelo.PacienteDAO;
import com.clinicamedica.modelo.SugerenciaDAO.Campo;
import com.clinicamedica.vista.frame_CEBPacientes;
import com.clinicamedica.vista.panel_Pacientes;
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

public class ControladorPaciente {

    private final panel_Pacientes vista;
    private final PacienteDAO dao = new PacienteDAO();

    private final List<Paciente> filas = new ArrayList<>();
    private frame_CEBPacientes formulario;

    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"DNI", "NOMBRE", "APELLIDO", "GRUPO SANGUÍNEO", "CORREO", "TELÉFONO", "OBRA SOCIAL"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    public ControladorPaciente(panel_Pacientes vista) {
        this.vista = vista;

        JTable tabla = vista.getTablaPacientes();
        tabla.setModel(modelo);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        Validador.soloLetras(vista.getBuscarPacNombre(), Validador.MAX_NOMBRE);
        Validador.soloLetras(vista.getBuscarPacApellido(), Validador.MAX_NOMBRE);
        Validador.documento(vista.getBuscarPacDNI());
        Validador.grupoSanguineo(vista.getBuscarPacGrupoSanguineo());

        vista.getBuscarPacNombre().setToolTipText("Nombre (solo letras)");
        vista.getBuscarPacApellido().setToolTipText("Apellido (solo letras)");
        vista.getBuscarPacDNI().setToolTipText("DNI o documento extranjero (letras y números)");
        vista.getBuscarPacGrupoSanguineo().setToolTipText("Grupo Sanguineo");

        AutocompletadoCampos.grupo()
                .campo(vista.getBuscarPacNombre(),         Campo.PAC_NOMBRE)
                .campo(vista.getBuscarPacApellido(),       Campo.PAC_APELLIDO)
                .campo(vista.getBuscarPacDNI(),            Campo.PAC_DOCUMENTO)
                .campo(vista.getBuscarPacGrupoSanguineo(), Campo.PAC_GRUPO)
                .conCondiciones(() -> {
                    Map<Campo, String> c = new EnumMap<>(Campo.class);
                    AutocompletadoCampos.agregar(c, Campo.PAC_OBRA_SOCIAL,
                            AutocompletadoCampos.valorCombo(vista.getIObraSeleccionada()));
                    return c;
                })
                .activar();

        ActionListener buscar = e -> refrescar();
        vista.getBotonBuscar().addActionListener(buscar);
        for (JTextField f : new JTextField[]{vista.getBuscarPacNombre(), vista.getBuscarPacApellido(),
                                             vista.getBuscarPacDNI(), vista.getBuscarPacGrupoSanguineo()}) {
            f.addActionListener(buscar);
        }

        vista.getBotonNuevoPaciente().addActionListener(e -> abrirFormulario(null));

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
        if (formulario != null) formulario.dispose();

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

    public void refrescar() {
        try {
            String nomFiltro = vista.getBuscarPacNombre().getText();
            String apeFiltro = vista.getBuscarPacApellido().getText();
            String dniFiltro = Validador.normalizarDocumento(vista.getBuscarPacDNI().getText());
            String grupoFiltro = vista.getBuscarPacGrupoSanguineo().getText();
            String obraFiltro = vista.getIObraSeleccionada();

            List<Paciente> pacientes = dao.listarTodos();
            modelo.setRowCount(0);
            filas.clear();

            for (Paciente p : pacientes) {
                if (!Validador.coincide(p.getDni(), dniFiltro)) continue;
                if (!Validador.coincide(p.getNombre(), nomFiltro)) continue;
                if (!Validador.coincide(p.getApellido(), apeFiltro)) continue;
                if (!Validador.coincide(p.getGrupoSanguineo(), grupoFiltro)) continue;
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