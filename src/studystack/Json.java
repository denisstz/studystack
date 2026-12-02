package studystack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Leitor/escritor de JSON minimalista (sem dependências externas). */
final class Json {
    private final String s;
    private int i;

    private Json(String s) {
        this.s = s;
    }

    static Object ler(String texto) {
        Json j = new Json(texto);
        j.espaco();
        Object v = j.valor();
        j.espaco();
        if (j.i != texto.length()) {
            throw j.erro("texto extra após o JSON");
        }
        return v;
    }

    private IllegalArgumentException erro(String m) {
        return new IllegalArgumentException("JSON inválido: " + m + " (posição " + i + ")");
    }

    private void espaco() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
    }

    private void esperar(char c) {
        if (i >= s.length() || s.charAt(i) != c) {
            throw erro("esperado '" + c + "'");
        }
        i++;
    }

    private void literal(String l) {
        if (!s.startsWith(l, i)) {
            throw erro("valor inesperado");
        }
        i += l.length();
    }

    private Object valor() {
        if (i >= s.length()) {
            throw erro("fim inesperado");
        }
        switch (s.charAt(i)) {
            case '{': return objeto();
            case '[': return lista();
            case '"': return texto();
            case 't': literal("true"); return Boolean.TRUE;
            case 'f': literal("false"); return Boolean.FALSE;
            case 'n': literal("null"); return null;
            default: return numero();
        }
    }

    private Map<String, Object> objeto() {
        Map<String, Object> m = new LinkedHashMap<>();
        i++;
        espaco();
        if (i < s.length() && s.charAt(i) == '}') {
            i++;
            return m;
        }
        while (true) {
            espaco();
            if (i >= s.length() || s.charAt(i) != '"') {
                throw erro("chave esperada");
            }
            String k = texto();
            espaco();
            esperar(':');
            espaco();
            m.put(k, valor());
            espaco();
            if (i < s.length() && s.charAt(i) == ',') {
                i++;
                continue;
            }
            esperar('}');
            return m;
        }
    }

    private List<Object> lista() {
        List<Object> l = new ArrayList<>();
        i++;
        espaco();
        if (i < s.length() && s.charAt(i) == ']') {
            i++;
            return l;
        }
        while (true) {
            espaco();
            l.add(valor());
            espaco();
            if (i < s.length() && s.charAt(i) == ',') {
                i++;
                continue;
            }
            esperar(']');
            return l;
        }
    }

    private String texto() {
        i++; // aspas de abertura
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (i >= s.length()) {
                throw erro("texto não terminado");
            }
            char c = s.charAt(i++);
            if (c == '"') {
                return sb.toString();
            }
            if (c != '\\') {
                sb.append(c);
                continue;
            }
            if (i >= s.length()) {
                throw erro("escape incompleto");
            }
            char e = s.charAt(i++);
            switch (e) {
                case '"': sb.append('"'); break;
                case '\\': sb.append('\\'); break;
                case '/': sb.append('/'); break;
                case 'b': sb.append('\b'); break;
                case 'f': sb.append('\f'); break;
                case 'n': sb.append('\n'); break;
                case 'r': sb.append('\r'); break;
                case 't': sb.append('\t'); break;
                case 'u':
                    if (i + 4 > s.length()) {
                        throw erro("escape \\u incompleto");
                    }
                    try {
                        sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                    } catch (NumberFormatException ex) {
                        throw erro("escape \\u inválido");
                    }
                    i += 4;
                    break;
                default:
                    throw erro("escape inválido");
            }
        }
    }

    private Object numero() {
        int ini = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) {
            i++;
        }
        if (ini == i) {
            throw erro("valor inesperado");
        }
        try {
            return Double.valueOf(s.substring(ini, i));
        } catch (NumberFormatException e) {
            throw erro("número inválido");
        }
    }

    // ---------- escrita ----------

    static String escrever(Object o) {
        StringBuilder sb = new StringBuilder();
        escrever(o, sb);
        return sb.toString();
    }

    private static void escrever(Object o, StringBuilder sb) {
        if (o == null) {
            sb.append("null");
        } else if (o instanceof String) {
            texto((String) o, sb);
        } else if (o instanceof Number || o instanceof Boolean) {
            sb.append(o);
        } else if (o instanceof Map) {
            sb.append('{');
            boolean primeiro = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                if (!primeiro) {
                    sb.append(',');
                }
                primeiro = false;
                texto(String.valueOf(e.getKey()), sb);
                sb.append(':');
                escrever(e.getValue(), sb);
            }
            sb.append('}');
        } else if (o instanceof Iterable) {
            sb.append('[');
            boolean primeiro = true;
            for (Object x : (Iterable<?>) o) {
                if (!primeiro) {
                    sb.append(',');
                }
                primeiro = false;
                escrever(x, sb);
            }
            sb.append(']');
        } else {
            texto(o.toString(), sb);
        }
    }

    private static void texto(String t, StringBuilder sb) {
        sb.append('"');
        for (int k = 0; k < t.length(); k++) {
            char c = t.charAt(k);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }
}
