package com.clinicamedica.controlador;

import java.awt.Dimension;
import java.awt.event.*;
import java.util.List;
import java.util.function.Function;
import javax.swing.*;
import javax.swing.event.*;

public class Autocompletar {

    private final JTextField campo;
    private final Function<String, List<String>> fuente;
    private final JPopupMenu popup = new JPopupMenu();
    private final DefaultListModel<String> modelo = new DefaultListModel<>();
    private final JList<String> lista = new JList<>(modelo);
    private final JScrollPane scroll = new JScrollPane(lista);
    private boolean eligiendo = false;
    private final Timer espera = new Timer(150, e -> actualizar());

    public Autocompletar(JTextField campo, Function<String, List<String>> fuente) {
        this.campo = campo;
        this.fuente = fuente;
        espera.setRepeats(false);

        popup.setFocusable(false);
        lista.setFocusable(false);
        scroll.setFocusable(false);
        lista.setFixedCellHeight(24);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        popup.add(scroll);

        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { programar(); }
            public void removeUpdate(DocumentEvent e)  { programar(); }
            public void changedUpdate(DocumentEvent e) { programar(); }
        });

        campo.addFocusListener(new FocusAdapter() {
            public void focusLost(FocusEvent e) { espera.stop(); popup.setVisible(false); }
        });

        lista.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int i = lista.locationToIndex(e.getPoint());
                if (i >= 0) {
                    lista.setSelectedIndex(i);
                    elegir();
                }
            }
        });

        campo.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (!popup.isVisible()) return;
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
                            popup.setVisible(false);
                        }
                        break;
                    case KeyEvent.VK_ESCAPE:
                        popup.setVisible(false);
                        e.consume();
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
        String texto = campo.getText().trim();
        if (texto.isEmpty() || !campo.isShowing() || !campo.hasFocus()) {
            popup.setVisible(false);
            return;
        }
        List<String> sugerencias = fuente.apply(texto);
        if (sugerencias.isEmpty()) {
            popup.setVisible(false);
            return;
        }
        modelo.clear();
        for (String s : sugerencias) modelo.addElement(s);

        int filas = Math.min(sugerencias.size(), 8);
        scroll.setPreferredSize(new Dimension(campo.getWidth(), filas * 24 + 4));
        popup.pack();
        popup.show(campo, 0, campo.getHeight());
    }

    private void elegir() {
        String valor = lista.getSelectedValue();
        if (valor == null) return;
        espera.stop();
        eligiendo = true;
        campo.setText(valor);
        eligiendo = false;
        popup.setVisible(false);
        campo.transferFocus(); // salta al siguiente campo
    }
}