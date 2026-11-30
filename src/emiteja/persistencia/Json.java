package emiteja.persistencia;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Leitor e escritor de JSON mínimo, só com o que o EmiteJá usa:
 * objetos (Map), listas (List), textos, números inteiros, true/false e null.
 * Assim o sistema roda com o JDK puro, sem baixar biblioteca.
 */
final class Json {

    private final String texto;
    private int posicao;

    private Json(String texto) {
        this.texto = texto;
    }

    static Object ler(String texto) {
        Json leitor = new Json(texto);
        Object valor = leitor.lerValor();
        leitor.pularEspacos();
        if (leitor.posicao != texto.length()) {
            throw leitor.erro("conteúdo sobrando depois do fim");
        }
        return valor;
    }

    static String escrever(Object valor) {
        StringBuilder saida = new StringBuilder();
        escrever(valor, saida, 0);
        return saida.append('\n').toString();
    }

    private static void escrever(Object valor, StringBuilder saida, int nivel) {
        if (valor == null) {
            saida.append("null");
        } else if (valor instanceof String texto) {
            escreverTexto(texto, saida);
        } else if (valor instanceof Number || valor instanceof Boolean) {
            saida.append(valor);
        } else if (valor instanceof Map<?, ?> mapa) {
            escreverObjeto(mapa, saida, nivel);
        } else if (valor instanceof List<?> lista) {
            escreverLista(lista, saida, nivel);
        } else {
            throw new IllegalArgumentException("Tipo sem conversão para JSON: " + valor.getClass());
        }
    }

    private static void escreverObjeto(Map<?, ?> mapa, StringBuilder saida, int nivel) {
        if (mapa.isEmpty()) {
            saida.append("{}");
            return;
        }
        saida.append("{\n");
        int i = 0;
        for (Map.Entry<?, ?> item : mapa.entrySet()) {
            recuo(saida, nivel + 1);
            escreverTexto(item.getKey().toString(), saida);
            saida.append(": ");
            escrever(item.getValue(), saida, nivel + 1);
            saida.append(++i < mapa.size() ? ",\n" : "\n");
        }
        recuo(saida, nivel);
        saida.append('}');
    }

    private static void escreverLista(List<?> lista, StringBuilder saida, int nivel) {
        if (lista.isEmpty()) {
            saida.append("[]");
            return;
        }
        saida.append("[\n");
        for (int i = 0; i < lista.size(); i++) {
            recuo(saida, nivel + 1);
            escrever(lista.get(i), saida, nivel + 1);
            saida.append(i + 1 < lista.size() ? ",\n" : "\n");
        }
        recuo(saida, nivel);
        saida.append(']');
    }

    private static void recuo(StringBuilder saida, int nivel) {
        saida.append("  ".repeat(nivel));
    }

    private static void escreverTexto(String texto, StringBuilder saida) {
        saida.append('"');
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> saida.append("\\\"");
                case '\\' -> saida.append("\\\\");
                case '\n' -> saida.append("\\n");
                case '\r' -> saida.append("\\r");
                case '\t' -> saida.append("\\t");
                default -> {
                    if (c < 0x20) {
                        saida.append(String.format("\\u%04x", (int) c));
                    } else {
                        saida.append(c);
                    }
                }
            }
        }
        saida.append('"');
    }

    private Object lerValor() {
        pularEspacos();
        if (posicao >= texto.length()) {
            throw erro("fim inesperado");
        }
        char c = texto.charAt(posicao);
        if (c == '{') {
            return lerObjeto();
        }
        if (c == '[') {
            return lerLista();
        }
        if (c == '"') {
            return lerTexto();
        }
        if (texto.startsWith("true", posicao)) {
            posicao += 4;
            return Boolean.TRUE;
        }
        if (texto.startsWith("false", posicao)) {
            posicao += 5;
            return Boolean.FALSE;
        }
        if (texto.startsWith("null", posicao)) {
            posicao += 4;
            return null;
        }
        return lerNumero();
    }

    private Map<String, Object> lerObjeto() {
        Map<String, Object> mapa = new LinkedHashMap<>();
        posicao++;
        pularEspacos();
        if (proximoE('}')) {
            return mapa;
        }
        do {
            pularEspacos();
            String chave = lerTexto();
            pularEspacos();
            esperar(':');
            mapa.put(chave, lerValor());
            pularEspacos();
        } while (proximoE(','));
        esperar('}');
        return mapa;
    }

    private List<Object> lerLista() {
        List<Object> lista = new ArrayList<>();
        posicao++;
        pularEspacos();
        if (proximoE(']')) {
            return lista;
        }
        do {
            lista.add(lerValor());
            pularEspacos();
        } while (proximoE(','));
        esperar(']');
        return lista;
    }

    private String lerTexto() {
        esperar('"');
        StringBuilder valor = new StringBuilder();
        while (posicao < texto.length()) {
            char c = texto.charAt(posicao++);
            if (c == '"') {
                return valor.toString();
            }
            if (c != '\\') {
                valor.append(c);
                continue;
            }
            char escapado = texto.charAt(posicao++);
            switch (escapado) {
                case 'n' -> valor.append('\n');
                case 'r' -> valor.append('\r');
                case 't' -> valor.append('\t');
                case 'u' -> {
                    valor.append((char) Integer.parseInt(texto.substring(posicao, posicao + 4), 16));
                    posicao += 4;
                }
                default -> valor.append(escapado);
            }
        }
        throw erro("texto sem aspas de fechamento");
    }

    private Long lerNumero() {
        int inicio = posicao;
        if (posicao < texto.length() && texto.charAt(posicao) == '-') {
            posicao++;
        }
        while (posicao < texto.length() && Character.isDigit(texto.charAt(posicao))) {
            posicao++;
        }
        if (inicio == posicao) {
            throw erro("valor inesperado");
        }
        return Long.parseLong(texto.substring(inicio, posicao));
    }

    private boolean proximoE(char esperado) {
        if (posicao < texto.length() && texto.charAt(posicao) == esperado) {
            posicao++;
            return true;
        }
        return false;
    }

    private void esperar(char esperado) {
        if (!proximoE(esperado)) {
            throw erro("esperado " + esperado);
        }
    }

    private void pularEspacos() {
        while (posicao < texto.length() && Character.isWhitespace(texto.charAt(posicao))) {
            posicao++;
        }
    }

    private FalhaDePersistencia erro(String mensagem) {
        return new FalhaDePersistencia("JSON inválido na posição " + posicao + ": " + mensagem, null);
    }
}
