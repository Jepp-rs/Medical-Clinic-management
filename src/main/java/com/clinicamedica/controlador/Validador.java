package com.clinicamedica.controlador;

import java.awt.Component;
import java.awt.Toolkit;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.ResolverStyle;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.regex.Pattern;
import javax.swing.JOptionPane;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

public final class Validador {

    private Validador() {}

    // ---------- Formatos de fecha / hora ----------
    public static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter HORA =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // ---------- Largos máximos (ajustalos al tamaño de tus columnas en la base) ----------
    public static final int MAX_NOMBRE = 50;
    /** Documento de identidad: DNI argentino (7-8 dígitos), pasaporte, cédula, CURP (18), etc. */
    public static final int MAX_DOCUMENTO = 20;
    public static final int MIN_DOCUMENTO = 5;
    /** Se mantiene por compatibilidad: antes el DNI era de 8 dígitos como máximo. */
    public static final int MAX_DNI = MAX_DOCUMENTO;
    public static final int MAX_TELEFONO = 20;
    public static final int MAX_CORREO = 100;
    public static final int MAX_GRUPO = 3;
    public static final int MAX_MATRICULA = 15;
    public static final int MAX_ESPECIALIDAD = 50;

    // Letras de cualquier alfabeto (con sus tildes, también si vienen "sueltas"), separadas por
    // espacio, apóstrofe (' o ’), guion o punto: "María José", "O'Brien", "Jean-Luc", "Jr."
    private static final Pattern NOMBRE = Pattern.compile(
            "^(?:\\p{L}\\p{M}*)+\\.?(?:[ '’\\-](?:\\p{L}\\p{M}*)+\\.?)*$");
    // Documento ya normalizado (sin puntos, guiones ni espacios): letras A-Z y números, al menos un número
    private static final Pattern DOCUMENTO = Pattern.compile("^(?=.*\\d)[A-Z0-9]{" + MIN_DOCUMENTO + "," + MAX_DOCUMENTO + "}$");
    private static final Pattern TELEFONO = Pattern.compile("^[0-9+()\\- ]+$");
    private static final Pattern MATRICULA = Pattern.compile("^[A-Z0-9\\-]{3,15}$");
    private static final Pattern CORREO = Pattern.compile(
            "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+(?:\\.[A-Za-z0-9\\-]+)*\\.[A-Za-z]{2,}$");
    public static final List<String> GRUPOS_SANGUINEOS = List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
    private static final Set<String> GRUPOS = Set.copyOf(GRUPOS_SANGUINEOS);

    /** Resultado de una validación fallida: qué campo y qué decirle al usuario. */
    public record Falla(JTextComponent campo, String mensaje) {}


    /** Letras de cualquier alfabeto (con tildes y ñ), espacio, apóstrofe, guion y punto. Para nombres, apellidos, especialidad. */
    public static void soloLetras(JTextComponent c, int max) {
        restringir(c, ch -> Character.isLetter(ch) || Character.getType(ch) == Character.NON_SPACING_MARK
                || ch == ' ' || ch == '\'' || ch == '\u2019' || ch == '-' || ch == '.', max, false);
    }

    /** Solo dígitos. */
    public static void soloDigitos(JTextComponent c, int max) {
        restringir(c, Character::isDigit, max, false);
    }

    public static void documento(JTextComponent c) {
        restringir(c, ch -> (ch < 128 && Character.isLetterOrDigit(ch)) || ch == '.' || ch == '-' || ch == ' ',
                MAX_DOCUMENTO + 8, true);
    }

    /** Dígitos, espacio, + - ( ). Para teléfonos. */
    public static void telefono(JTextComponent c, int max) {
        restringir(c, ch -> Character.isDigit(ch) || ch == ' ' || ch == '+' || ch == '-' || ch == '(' || ch == ')',
                max, false);
    }

    /** Letras sin tilde, dígitos y guion, siempre en mayúscula. Para matrículas. */
    public static void codigo(JTextComponent c, int max) {
        restringir(c, ch -> (ch < 128 && Character.isLetterOrDigit(ch)) || ch == '-', max, true);
    }

    /** Cualquier carácter, pero con largo máximo. Para contraseñas. */
    public static void limitar(JTextComponent c, int max) {
        restringir(c, ch -> true, max, false);
    }

    /** Cualquier carácter menos espacios. Para correos y nombres de usuario. */
    public static void sinEspacios(JTextComponent c, int max) {
        restringir(c, ch -> !Character.isWhitespace(ch), max, false);
    }

    /** A, B, O, + y -, en mayúscula. Para grupo sanguíneo. */
    public static void grupoSanguineo(JTextComponent c) {
        restringir(c, ch -> ch == 'A' || ch == 'B' || ch == 'O' || ch == 'a' || ch == 'b' || ch == 'o'
                || ch == '+' || ch == '-', MAX_GRUPO, true);
    }

    /** Dígitos y barra, hasta dd/MM/aaaa. */
    public static void fecha(JTextComponent c) {
        restringir(c, ch -> Character.isDigit(ch) || ch == '/', 10, false);
    }

    /** Dígitos y dos puntos, hasta HH:mm. */
    public static void hora(JTextComponent c) {
        restringir(c, ch -> Character.isDigit(ch) || ch == ':', 5, false);
    }

    private static void restringir(JTextComponent c, IntPredicate permitido, int max, boolean mayusculas) {
        ((AbstractDocument) c.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String s, AttributeSet a)
                    throws BadLocationException {
                replace(fb, offset, 0, s, a);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String s, AttributeSet a)
                    throws BadLocationException {
                if (s == null || s.isEmpty()) {          // borrar texto: siempre permitido
                    super.replace(fb, offset, length, s, a);
                    return;
                }
                StringBuilder limpio = new StringBuilder();
                s.codePoints().forEach(cp -> {
                    if (permitido.test(cp)) {
                        limpio.appendCodePoint(mayusculas ? Character.toUpperCase(cp) : cp);
                    }
                });
                int lugar = Math.max(0, max - (fb.getDocument().getLength() - length));
                if (limpio.length() > lugar) limpio.setLength(lugar);

                if (limpio.length() == 0) {              // nada válido: se rechaza con un pitido
                    Toolkit.getDefaultToolkit().beep();
                    return;
                }
                super.replace(fb, offset, length, limpio.toString(), a);
            }
        });
    }

    public static Falla nombre(JTextComponent c, String etiqueta, boolean obligatorio) {
        return texto(c, etiqueta, obligatorio, 2, MAX_NOMBRE, NOMBRE,
                "solo admite letras (sin números ni símbolos)");
    }

    public static Falla especialidad(JTextComponent c, boolean obligatorio) {
        return texto(c, "Especialidad", obligatorio, 3, MAX_ESPECIALIDAD, NOMBRE,
                "solo admite letras (sin números ni símbolos)");
    }

    /** Valida el documento de identidad (DNI argentino o de cualquier otro país). */
    public static Falla documento(JTextComponent c, boolean obligatorio) {
        String v = normalizarDocumento(c.getText());
        if (v.isEmpty()) return obligatorio ? new Falla(c, "Completá el documento (DNI, pasaporte, etc.).") : null;
        if (!DOCUMENTO.matcher(v).matches()) {
            return new Falla(c, "El documento debe tener entre " + MIN_DOCUMENTO + " y " + MAX_DOCUMENTO
                    + " caracteres, solo letras sin tilde y números (con al menos un número).\n"
                    + "Los puntos, guiones y espacios se ignoran: 30.123.456 equivale a 30123456.");
        }
        return null;
    }

    /** Se mantiene por compatibilidad con el nombre anterior. */
    public static Falla dni(JTextComponent c, boolean obligatorio) {
        return documento(c, obligatorio);
    }

    public static Falla telefono(JTextComponent c, boolean obligatorio) {
        String v = c.getText().trim();
        if (v.isEmpty()) return obligatorio ? new Falla(c, "Completá el teléfono.") : null;
        long digitos = v.chars().filter(Character::isDigit).count();
        if (!TELEFONO.matcher(v).matches() || digitos < 8 || digitos > 15 || v.length() > MAX_TELEFONO) {
            return new Falla(c, "El teléfono debe tener entre 8 y 15 números "
                    + "(se permiten espacios, +, - y paréntesis).");
        }
        return null;
    }

    public static Falla correo(JTextComponent c, boolean obligatorio) {
        String v = c.getText().trim();
        if (v.isEmpty()) return obligatorio ? new Falla(c, "Completá el correo.") : null;
        if (v.length() > MAX_CORREO || !CORREO.matcher(v).matches()) {
            return new Falla(c, "Ingresá un correo válido (ej: nombre@dominio.com).");
        }
        return null;
    }

    public static Falla grupoSanguineo(JTextComponent c, boolean obligatorio) {
        String v = c.getText().trim().toUpperCase();
        if (v.isEmpty()) return obligatorio ? new Falla(c, "Completá el grupo sanguíneo.") : null;
        if (!GRUPOS.contains(v)) {
            return new Falla(c, "Grupo sanguíneo inválido. Opciones: A+, A-, B+, B-, AB+, AB-, O+, O-.");
        }
        return null;
    }

    public static Falla matricula(JTextComponent c, boolean obligatorio) {
        String v = c.getText().trim().toUpperCase();
        if (v.isEmpty()) return obligatorio ? new Falla(c, "Completá la matrícula.") : null;
        if (!MATRICULA.matcher(v).matches()) {
            return new Falla(c, "La matrícula debe tener entre 3 y 15 caracteres "
                    + "(letras sin tilde, números o guion).");
        }
        return null;
    }

    public static Falla fecha(JTextComponent c, boolean obligatorio) {
        String v = c.getText().trim();
        if (v.isEmpty()) return obligatorio ? new Falla(c, "Completá la fecha.") : null;
        if (aFecha(v) == null) {
            return new Falla(c, "Fecha inválida. Usá DD/MM/AAAA con una fecha que exista (ej: 25/10/2026).");
        }
        return null;
    }

    public static Falla hora(JTextComponent c, boolean obligatorio) {
        String v = c.getText().trim();
        if (v.isEmpty()) return obligatorio ? new Falla(c, "Completá la hora.") : null;
        if (aHora(v) == null) {
            return new Falla(c, "Hora inválida. Usá HH:MM en formato 24 horas (ej: 09:30).");
        }
        return null;
    }

    private static Falla texto(JTextComponent c, String etiqueta, boolean obligatorio,
                               int min, int max, Pattern patron, String reglaFormato) {
        String v = normalizar(c.getText());
        if (v.isEmpty()) return obligatorio ? new Falla(c, "Completá el campo " + etiqueta + ".") : null;
        // En chino, japonés y coreano un nombre o apellido puede tener un solo carácter (李, 王, 金...)
        if (v.codePointCount(0, v.length()) < min && !esIdeograma(v)) {
            return new Falla(c, "El campo " + etiqueta + " debe tener al menos " + min + " letras.");
        }
        if (v.length() > max) {
            return new Falla(c, "El campo " + etiqueta + " admite hasta " + max + " caracteres.");
        }
        if (!patron.matcher(v).matches()) {
            return new Falla(c, "El campo " + etiqueta + " " + reglaFormato + ".");
        }
        return null;
    }

    private static boolean esIdeograma(String v) {
        return v.codePoints().anyMatch(cp -> {
            Character.UnicodeScript e = Character.UnicodeScript.of(cp);
            return e == Character.UnicodeScript.HAN || e == Character.UnicodeScript.HANGUL
                    || e == Character.UnicodeScript.HIRAGANA || e == Character.UnicodeScript.KATAKANA;
        });
    }

    /** Muestra el primer error (si hay), pone el foco en el campo y devuelve true. */
    public static boolean hayErrores(Component padre, Falla... fallas) {
        for (Falla f : fallas) {
            if (f != null) {
                JOptionPane.showMessageDialog(padre, f.mensaje(), "Dato inválido", JOptionPane.WARNING_MESSAGE);
                f.campo().requestFocusInWindow();
                f.campo().selectAll();
                return true;
            }
        }
        return false;
    }

    /** Quita espacios de los costados y junta espacios repetidos: "  Ana   María " -> "Ana María". */
    public static String normalizar(String s) {
        return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFC).trim().replaceAll("\\s+", " ");
    }

    /**
     * Forma única de guardar y comparar un documento: mayúsculas y sin puntos, guiones ni espacios.
     * "30.123.456" -> "30123456"; "x-1234567-l" -> "X1234567L".
     */
    public static String normalizarDocumento(String s) {
        return s == null ? "" : s.replaceAll("[\\s.\\-]", "").toUpperCase(java.util.Locale.ROOT);
    }

    /** Devuelve la fecha o null si el texto no es una fecha válida. */
    public static LocalDate aFecha(String s) {
        try {
            return LocalDate.parse(s.trim(), FECHA);
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    /** Devuelve la hora o null si el texto no es una hora válida. */
    public static LocalTime aHora(String s) {
        try {
            return LocalTime.parse(s.trim(), HORA);
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    /** Búsqueda por "contiene", sin importar mayúsculas ni tildes (perez encuentra Pérez). Filtro vacío = coincide. */
    public static boolean coincide(String valor, String filtro) {
        String f = sinTildes(filtro);
        if (f.isEmpty()) return true;
        return sinTildes(valor).contains(f);
    }

    private static String sinTildes(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .trim();
    }
}
