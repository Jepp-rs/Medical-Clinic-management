package com.clinicamedica.modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SugerenciaDAO {

    public static final int LIMITE = 8;

    private static final char ESC = '|';

    //  Qué se puede consultar

    public enum Entidad {
        
        PACIENTE("pacientes t%s", "id_paciente"),
        MEDICO("medicos t%1$s INNER JOIN especialidades e%1$s ON e%1$s.id_especialidad = t%1$s.id_especialidad",
               "id_medico");

        private final String desde;
        private final String columnaId;

        Entidad(String desde, String columnaId) {
            this.desde = desde;
            this.columnaId = columnaId;
        }

        String desde(String sufijo) { return String.format(desde, sufijo); }
    }

    /**
     * Casillas que tienen autocompletado.
     * soloExacto: se compara siempre por igualdad (combos con valores fijos, no texto a medio escribir).
     * conDetalle: la lista muestra además a quién pertenece el valor (DNI, matrícula, teléfono...).
     */
    public enum Campo {
        PAC_NOMBRE      (Entidad.PACIENTE, "t", "nombre",          false, false),
        PAC_APELLIDO    (Entidad.PACIENTE, "t", "apellido",        false, false),
        PAC_DOCUMENTO   (Entidad.PACIENTE, "t", "dni",             false, true),
        PAC_TELEFONO    (Entidad.PACIENTE, "t", "telefono",        false, true),
        PAC_CORREO      (Entidad.PACIENTE, "t", "correo",          false, true),
        PAC_GRUPO       (Entidad.PACIENTE, "t", "grupo_sanguineo", false, false),
        PAC_OBRA_SOCIAL (Entidad.PACIENTE, "t", "obra_social",     true,  false),

        MED_NOMBRE      (Entidad.MEDICO,   "t", "nombre",          false, false),
        MED_APELLIDO    (Entidad.MEDICO,   "t", "apellido",        false, false),
        MED_MATRICULA   (Entidad.MEDICO,   "t", "matricula",       false, true),
        MED_TELEFONO    (Entidad.MEDICO,   "t", "telefono",        false, true),
        MED_CORREO      (Entidad.MEDICO,   "t", "correo",          false, true),
        MED_ESPECIALIDAD(Entidad.MEDICO,   "e", "nombre",          true,  false),
        MED_TURNO       (Entidad.MEDICO,   "t", "turno",           true,  false),
        MED_ESTADO      (Entidad.MEDICO,   "t", "estado",          true,  false);

        final Entidad entidad;
        private final String alias;
        private final String columna;
        final boolean soloExacto;
        final boolean conDetalle;

        Campo(Entidad entidad, String alias, String columna, boolean soloExacto, boolean conDetalle) {
            this.entidad = entidad;
            this.alias = alias;
            this.columna = columna;
            this.soloExacto = soloExacto;
            this.conDetalle = conDetalle;
        }

        String expresion(String sufijo) { return alias + sufijo + "." + columna; }
    }

    //  Sugerencias en cascada

    public List<Sugerencia> sugerir(Campo objetivo, String texto, Map<Campo, String> contexto, Integer idExcluido) {
        texto = texto == null ? "" : texto.trim();
        Map<Campo, String> ctx = depurar(objetivo, contexto);

        if (texto.isEmpty() && ctx.isEmpty()) return List.of();

        String x = objetivo.expresion("");
        List<Object> params = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT ").append(x).append(" AS valor");
        if (objetivo.conDetalle) sql.append(", MIN(CONCAT(t.nombre, ' ', t.apellido)) AS detalle");
        sql.append(" FROM ").append(objetivo.entidad.desde(""))
           .append(" WHERE ").append(x).append(" IS NOT NULL AND ").append(x).append(" <> ''")
           .append(" AND ").append(x).append(" LIKE ? ESCAPE '").append(ESC).append("'");
        params.add(prefijo(texto));

        for (Map.Entry<Campo, String> e : ctx.entrySet()) {
            Campo c = e.getKey();
            String v = e.getValue();
            String cx = c.expresion("");
            if (c.soloExacto) {
                sql.append(" AND ").append(cx).append(" = ?");
                params.add(v);
            } else {
                sql.append(" AND (").append(cx).append(" = ?")
                   .append(" OR (NOT EXISTS (SELECT 1 FROM ").append(c.entidad.desde("2"))
                   .append(" WHERE ").append(c.expresion("2")).append(" = ?)")
                   .append(" AND ").append(cx).append(" LIKE ? ESCAPE '").append(ESC).append("'))");
                params.add(v);
                params.add(v);
                params.add(prefijo(v));
            }
        }

        if (idExcluido != null) {
            sql.append(" AND t.").append(objetivo.entidad.columnaId).append(" <> ?");
            params.add(idExcluido);
        }
        sql.append(" GROUP BY ").append(x).append(" ORDER BY ").append(x).append(" LIMIT ").append(LIMITE);

        List<Sugerencia> resultado = new ArrayList<>();
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) stmt.setObject(i + 1, params.get(i));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new Sugerencia(rs.getString("valor"),
                            objetivo.conDetalle ? rs.getString("detalle") : null));
                }
            }
        } catch (SQLException ex) {
            System.err.println("Autocompletado (" + objetivo + "): " + ex.getMessage());
            return List.of();
        }
        return resultado;
    }

    //  Catálogos

    public List<Sugerencia> sugerirEspecialidades(String texto) {
        List<Sugerencia> r = new ArrayList<>();
        String sql = "SELECT nombre FROM especialidades WHERE nombre LIKE ? ESCAPE '" + ESC
                   + "' ORDER BY nombre LIMIT " + (LIMITE + 4);
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, prefijo(texto == null ? "" : texto.trim()));
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) r.add(new Sugerencia(rs.getString(1)));
            }
        } catch (SQLException ex) {
            System.err.println("Autocompletado (especialidades): " + ex.getMessage());
            return List.of();
        }
        return r;
    }

    public List<Sugerencia> sugerirDominiosCorreo(String texto) {
        texto = texto == null ? "" : texto.trim();
        int arroba = texto.indexOf('@');
        if (arroba <= 0 || arroba != texto.lastIndexOf('@')) return List.of();

        String local = texto.substring(0, arroba);
        String parteDominio = texto.substring(arroba + 1).toLowerCase(Locale.ROOT);

        String sql = "SELECT DISTINCT SUBSTRING_INDEX(c.correo, '@', -1) AS dominio FROM "
                   + "(SELECT correo FROM pacientes UNION ALL SELECT correo FROM medicos) c "
                   + "WHERE c.correo LIKE ? ESCAPE '" + ESC + "' ORDER BY dominio LIMIT 50";
        List<Sugerencia> r = new ArrayList<>();
        try (Connection con = ConexionSQL.getConexion();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, "%@" + escapar(parteDominio) + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next() && r.size() < LIMITE) {
                    String dominio = rs.getString("dominio");
                    if (dominio != null && dominio.toLowerCase(Locale.ROOT).startsWith(parteDominio)) {
                        r.add(new Sugerencia(local + "@" + dominio));
                    }
                }
            }
        } catch (SQLException ex) {
            System.err.println("Autocompletado (correo): " + ex.getMessage());
            return List.of();
        }
        return r;
    }

    private static Map<Campo, String> depurar(Campo objetivo, Map<Campo, String> contexto) {
        Map<Campo, String> limpio = new EnumMap<>(Campo.class);
        if (contexto == null) return limpio;
        for (Map.Entry<Campo, String> e : contexto.entrySet()) {
            Campo c = e.getKey();
            String v = e.getValue() == null ? "" : e.getValue().trim();
            if (c == objetivo || v.isEmpty() || c.entidad != objetivo.entidad) continue;
            limpio.put(c, v);
        }
        return limpio;
    }

    private static String prefijo(String s) {
        return escapar(s) + "%";
    }

    private static String escapar(String s) {
        return s.replace("" + ESC, "" + ESC + ESC)
                .replace("%", ESC + "%")
                .replace("_", ESC + "_");
    }
}
