package com.clinicamedica.controlador;

import com.clinicamedica.modelo.Sugerencia;
import com.clinicamedica.modelo.SugerenciaDAO;
import com.clinicamedica.modelo.SugerenciaDAO.Campo;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.JTextField;

/**
 * Conecta casillas de texto que describen a la misma persona (nombre, apellido, documento...)
 * para que el autocompletado de cada una dependa de lo escrito en las demás.
 *
 * <pre>
 * AutocompletadoCampos.grupo()
 *     .campo(vista.getTextoNombre(),   Campo.PAC_NOMBRE)
 *     .campo(vista.getTextoApellido(), Campo.PAC_APELLIDO)
 *     .activar();
 * </pre>
 *
 * Con "Ana María" y "Juan Cruz" cargados: escribir "Ana" en Nombre hace que Apellido solo ofrezca
 * "María"; escribir "Cruz" en Apellido hace que Nombre solo ofrezca "Juan". Si no hay ninguna
 * persona que cumpla todo lo escrito, no se sugiere nada.
 */
public final class AutocompletadoCampos {

    private final SugerenciaDAO dao = new SugerenciaDAO();
    private final Map<JTextField, Campo> campos = new LinkedHashMap<>();
    private Supplier<Map<Campo, String>> adicionales = Map::of;
    private Supplier<Integer> idExcluido = () -> null;

    private AutocompletadoCampos() {}

    public static AutocompletadoCampos grupo() {
        return new AutocompletadoCampos();
    }

    /** Agrega una casilla al grupo. */
    public AutocompletadoCampos campo(JTextField casilla, Campo campo) {
        if (casilla == null) return this;      // la vista puede no tener esa casilla
        campos.put(casilla, campo);
        return this;
    }

    /**
     * Condiciones extra que no son casillas de texto (por ejemplo, un combo de obra social
     * o de especialidad que ya filtra la tabla). Se leen en cada consulta.
     */
    public AutocompletadoCampos conCondiciones(Supplier<Map<Campo, String>> condiciones) {
        this.adicionales = condiciones;
        return this;
    }

    /** Registro que se está editando, para que no se sugiera a sí mismo. */
    public AutocompletadoCampos excluyendo(Supplier<Integer> idActual) {
        this.idExcluido = idActual;
        return this;
    }

    public void activar() {
        for (Map.Entry<JTextField, Campo> propia : campos.entrySet()) {
            Campo objetivo = propia.getValue();
            new Autocompletar(propia.getKey(), texto -> {
                // Todo esto se lee ahora, en el hilo de Swing; la consulta corre después en segundo plano
                Map<Campo, String> contexto = new EnumMap<>(Campo.class);
                for (Map.Entry<JTextField, Campo> otra : campos.entrySet()) {
                    if (otra.getKey() == propia.getKey()) continue;
                    contexto.put(otra.getValue(), valorDe(otra.getValue(), otra.getKey().getText()));
                }
                contexto.putAll(adicionales.get());
                String buscado = valorDe(objetivo, texto);
                Integer excluido = idExcluido.get();
                return () -> dao.sugerir(objetivo, buscado, contexto, excluido);
            });
        }
    }

    // ------------------------------------------------------------------
    //  Casillas que no dependen de otras
    // ------------------------------------------------------------------

    /** Especialidades registradas (es un catálogo: no depende del nombre del médico). */
    public static void especialidades(JTextField casilla) {
        SugerenciaDAO dao = new SugerenciaDAO();
        new Autocompletar(casilla, texto -> () -> dao.sugerirEspecialidades(texto));
    }

    /** Grupos sanguíneos válidos (para dar de alta cualquiera es válido, exista o no ya en la base). */
    public static void gruposSanguineos(JTextField casilla) {
        new Autocompletar(casilla, texto -> () -> {
            List<Sugerencia> r = new ArrayList<>();
            String t = texto.toUpperCase(Locale.ROOT);
            for (String g : Validador.GRUPOS_SANGUINEOS) {
                if (g.startsWith(t) && !g.equals(t)) r.add(new Sugerencia(g));
            }
            return r;
        });
    }

    /** Dominios de correo ya usados: al escribir "ana@g" ofrece "ana@gmail.com". */
    public static void dominiosCorreo(JTextField casilla) {
        SugerenciaDAO dao = new SugerenciaDAO();
        new Autocompletar(casilla, texto -> () -> dao.sugerirDominiosCorreo(texto));
    }

    // ------------------------------------------------------------------
    //  Auxiliares
    // ------------------------------------------------------------------

    /** Valor de un combo como condición, o null si está en "Todas"/"Todos"/vacío. */
    public static String valorCombo(Object seleccionado) {
        if (seleccionado == null) return null;
        String v = Validador.normalizar(seleccionado.toString());
        return (v.isEmpty() || v.equalsIgnoreCase("Todas") || v.equalsIgnoreCase("Todos")) ? null : v;
    }

    /** Agrega una condición solo si tiene valor. */
    public static void agregar(Map<Campo, String> mapa, Campo campo, String valor) {
        if (valor != null && !valor.isBlank()) mapa.put(campo, valor);
    }

    // El documento se compara sin puntos ni guiones; el resto, con espacios normalizados
    private static String valorDe(Campo campo, String texto) {
        if (campo == Campo.PAC_DOCUMENTO) return Validador.normalizarDocumento(texto);
        if (campo == Campo.PAC_GRUPO) return Validador.normalizar(texto).toUpperCase(Locale.ROOT);
        return Validador.normalizar(Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFC));
    }
}
