package com.clinicamedica.controlador;

import com.clinicamedica.modelo.ConexionSQL;
import com.clinicamedica.vista.VentanaBase;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.JOptionPane;
import java.io.InputStream;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.util.JRLoader;

public class GestorReportes {

    public static void generarReporte(String rutaRecurso, Map<String, Object> parametros) {
        try (Connection con = ConexionSQL.getConexion();
             InputStream stream = GestorReportes.class.getResourceAsStream(rutaRecurso)) {

            if (stream == null) {
                JOptionPane.showMessageDialog(null,
                    "No se encontró el archivo del reporte: " + rutaRecurso,
                    "Error de Archivo", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (parametros == null) {
                parametros = new HashMap<>();
            }

            JasperReport reporte;
            if (rutaRecurso.endsWith(".jrxml")) {
                reporte = JasperCompileManager.compileReport(stream);   // compila al vuelo
            } else {
                reporte = (JasperReport) JRLoader.loadObject(stream);   // ya compilado
            }
            
            JasperPrint jasperPrint = JasperFillManager.fillReport(reporte, parametros, con);

            JasperViewer viewer = new JasperViewer(jasperPrint, false);
            viewer.setTitle("Sistema Clínico - Visor de Reportes");
            if (VentanaBase.getIcono() != null) {
                viewer.setIconImage(VentanaBase.getIcono());
            }
            viewer.setVisible(true);

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                "Error al generar el reporte Jasper: " + e.getMessage(),
                "Error JasperReports", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    public static void imprimirReporte_UltimosPacientesAgregados(){
        generarReporte("/REPORTES/ReporteGeneralPacientes.jrxml", null);
    }
    
    public static void imprimirReporte_PorEspecialidad(){
        generarReporte("/REPORTES/PacientesPorEspecialidad.jrxml", null);
    }
    
    public static void imprimirReporte_MedPorEstado(){
        generarReporte("/REPORTES/EstadoMedicos.jrxml", null);
    }
    
    public static void imprimirReporte_medPorEspecialidad(){
        generarReporte("/REPORTES/EspecialidadMedico.jrxml", null);
    }

    public static void imprimirHistorialPorDNI(String dni) {
        Map<String, Object> parametros = new HashMap<>();
        parametros.put("dni", dni); 
        generarReporte("/REPORTES/HistorialClinico.jrxml", parametros);
    }
}