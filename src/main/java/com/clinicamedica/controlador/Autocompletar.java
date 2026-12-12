package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Sugerencia;
import java.awt.Dimension;
import java.awt.event.*;
import java.util.List;
import java.util.concurrent.Callable;
import javax.swing.*;
import javax.swing.event.*;

/**
 * Lista desplegable de sugerencias para un JTextField.
 *
 * - Las consultas a la base corren en segundo plano: escribir nunca congela la pantalla.
 * - Si llegan resultados de una consulta vieja (se siguió escribiendo), se descartan.
 * - Solo sugiere: la persona puede escribir libremente algo distinto.
 * - Teclas: flecha abajo (abre / baja), flecha arriba, Enter (elige), Esc (cierra).
 * - También se abre al entrar a una casilla vacía si ya hay datos relacionados escritos.
 */
public class Autocompletar {

    /** Quién arma las sugerencias. */
    public interface Fuente {
        /**
         * Se llama en el hilo de Swing: ahí se lee lo que haya en OTRAS casillas.
         * Devuelve la consulta que luego se ejecuta en segundo plano.
         */
        Callable<List<Sugerencia>> preparar(String texto);
    }

    private static final int ALTO_FILA = 24;
    private static final int MAX_FILAS = 8;

    private final JTextField campo;
    private final Fuente fuente;
    private final JPopupMenu popup = new JPopupMenu();
    private final DefaultListModel<Sugerencia> modelo = new DefaultListModel<>();
    private final JList<Sugerencia> lista = new JList<>(modelo);
    private final JScrollPane scroll = new JScrollPane(lista);
    private final Timer espera = new Timer(150, e -> actualizar());
    private boolean eligiendo = false;
    private int ultimaConsulta = 0;

    public Autocompletar(JTextField campo, Fuente fuente) {
        this.campo = campo;
        this.fuente = fuente;
        espera.setRepeats(false);

        popup.setFocusable(false);
        lista.setFocusable(false);
        scroll.setFocusable(false);
        lista.setFixedCellHeight(ALTO_FILA);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        popup.add(scroll);

        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { programar(); }
            public void removeUpdate(DocumentEvent e)  { programar(); }
            public void changedUpdate(DocumentEvent e) { programar(); }
        });

        campo.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                // Casilla vacía + datos relacionados ya escritos: se ofrecen las opciones coherentes
                if (campo.getText().trim().isEmpty()) SwingUtilities.invokeLater(Autocompletar.this::programar);
            }
            @Override public void focusLost(FocusEvent e) {
                espera.stop();
                ultimaConsulta++;            // cualquier respuesta pendiente queda descartada
                popup.setVisible(false);
            }
        });

        lista.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int i = lista.locationToIndex(e.getPoint());
                if (i >= 0) {
                    lista.setSelectedIndex(i);
                    elegir();
                }
            }
        });

        campo.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (!popup.isVisible()) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN) {   // abrir a pedido
                        espera.stop();
                        actualizar();
                        e.consume();
                    }
                    return;
                }
                int n = modelo.size();
                int i = lista.getSelectedIndex();
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_DOWN:
                        lista.setSelectedIndex((i + 1) % n);
                        e.consume();
                        break;
                    case KeyEvent.VK_UP:
                        lista.setSelectedIndex(i <= 0 ? n - 1 : i - 1);
                        e.consume();
                        break;
                    case KeyEvent.VK_ENTER:
                        if (i >= 0) {
                            elegir();
                            e.consume();
                        } else {
                            popup.setVisible(false);    // Enter sin elegir: sigue su curso (p. ej. buscar)
                        }
                        break;
                    case KeyEvent.VK_ESCAPE:
                        popup.setVisible(false);
                        e.consume();
                        break;
                    default:
                        break;
                }
            }
        });
    }

    private void programar() {
        if (eligiendo) return;
        espera.restart();
    }

    private void actualizar() {
        if (!campo.isShowing() || !campo.hasFocus()) {
            popup.setVisible(false);
            return;
        }
        final String texto = campo.getText().trim();
        final int numero = ++ultimaConsulta;

        final Callable<List<Sugerencia>> consulta;
        try {
            consulta = fuente.preparar(texto);
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            popup.setVisible(false);
            return;
        }

        new SwingWorker<List<Sugerencia>, Void>() {
            @Override protected List<Sugerencia> doInBackground() throws Exception {
                return consulta.call();
            }
            @Override protected void done() {
                if (numero != ultimaConsulta) return;       // llegó tarde: ya se escribió otra cosa
                try {
                    mostrar(texto, get());
                } catch (Exception ex) {
                    popup.setVisible(false);
                }
            }
        }.execute();
    }

    private void mostrar(String texto, List<Sugerencia> sugerencias) {
        if (!campo.isShowing() || !campo.hasFocus()) return;

        // Una única opción idéntica a lo escrito no aporta nada: se cierra
        if (sugerencias.isEmpty()
                || (sugerencias.size() == 1 && sugerencias.get(0).valor().equalsIgnoreCase(texto)
                        && sugerencias.get(0).detalle() == null)) {
            popup.setVisible(false);
            return;
        }

        modelo.clear();
        for (Sugerencia s : sugerencias) modelo.addElement(s);

        int filas = Math.min(sugerencias.size(), MAX_FILAS);
        scroll.setPreferredSize(new Dimension(Math.max(campo.getWidth(), 220), filas * ALTO_FILA + 4));
        popup.pack();
        popup.show(campo, 0, campo.getHeight());
    }

    private void elegir() {
        Sugerencia elegida = lista.getSelectedValue();
        if (elegida == null) return;
        espera.stop();
        ultimaConsulta++;
        eligiendo = true;
        campo.setText(elegida.valor());
        eligiendo = false;
        popup.setVisible(false);
        campo.transferFocus();      // salta a la siguiente casilla, que ya puede ofrecer lo relacionado
    }

    /** Solo para pruebas: lo que se está mostrando en la lista. */
    List<Sugerencia> opcionesVisibles() {
        return popup.isVisible() ? java.util.Collections.list(modelo.elements()) : List.of();
    }
}
