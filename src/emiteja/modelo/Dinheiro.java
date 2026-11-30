package emiteja.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Objeto de valor para dinheiro: BigDecimal com duas casas, nunca negativo.
 * Evita os erros de arredondamento do double (0.1 + 0.2 != 0.3).
 */
public record Dinheiro(BigDecimal valor) implements Comparable<Dinheiro> {

    private static final Locale BRASIL = Locale.forLanguageTag("pt-BR");

    public Dinheiro {
        if (valor == null) {
            throw new IllegalArgumentException("Informe o valor");
        }
        if (valor.signum() < 0) {
            throw new IllegalArgumentException("O valor não pode ser negativo");
        }
        valor = valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** Aceita "15990.00", "15990,00" e "15.990,00". */
    public static Dinheiro de(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Informe o valor");
        }
        String limpo = texto.trim();
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(",", ".");
        }
        try {
            return new Dinheiro(new BigDecimal(limpo));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido: " + texto);
        }
    }

    public Dinheiro multiplicar(BigDecimal fator) {
        return new Dinheiro(valor.multiply(fator));
    }

    public boolean ehPositivo() {
        return valor.signum() > 0;
    }

    @Override
    public int compareTo(Dinheiro outro) {
        return valor.compareTo(outro.valor);
    }

    @Override
    public String toString() {
        return String.format(BRASIL, "R$ %,.2f", valor);
    }
}
