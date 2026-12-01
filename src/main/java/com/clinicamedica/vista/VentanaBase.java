package com.clinicamedica.vista;

import java.awt.Image;
import java.net.URL;
import javax.swing.ImageIcon;
import javax.swing.JFrame;

/**
 * Ventana base de la aplicación: todas las ventanas (JFrame) del sistema
 * heredan de esta clase para mostrar el logo de la clínica en la barra de
 * título y en la barra de tareas.
 */
public class VentanaBase extends JFrame {

    // La carpeta se llama IMAGENES (en mayúsculas) dentro de src/main/resources
    private static final String RUTA_ICONO = "/IMAGENES/logoClinica.png";

    // Se carga una sola vez y se comparte entre todas las ventanas
    private static final Image ICONO = cargarIcono();

    public VentanaBase() {
        if (ICONO != null) {
            setIconImage(ICONO);
        }
    }

    /** Ícono de la aplicación (o null si no se encontró la imagen). */
    public static Image getIcono() {
        return ICONO;
    }

    private static Image cargarIcono() {
        URL url = VentanaBase.class.getResource(RUTA_ICONO);
        if (url == null) {
            // Si falta la imagen, la app sigue funcionando con el ícono por defecto de Java
            System.err.println("No se encontró el ícono de la aplicación: " + RUTA_ICONO);
            return null;
        }
        return new ImageIcon(url).getImage();
    }
}
