package emiteja.modelo;

import java.math.BigDecimal;

/**
 * Variante C (extensão com Strategy): a alíquota depende da faixa de preço da moto.
 * Até R$ 20.000,00 paga 6%, até R$ 40.000,00 paga 10%, acima disso 14%.
 * Nenhuma outra classe precisou mudar a forma de usar a política: só o catálogo ganhou uma opção.
 */
public class PorFaixaDePreco extends PoliticaImposto {

    public static final Dinheiro LIMITE_POPULAR = Dinheiro.de("20000.00");
    public static final Dinheiro LIMITE_MEDIO = Dinheiro.de("40000.00");

    private static final BigDecimal POPULAR = new BigDecimal("0.06");
    private static final BigDecimal MEDIO = new BigDecimal("0.10");
    private static final BigDecimal PREMIUM = new BigDecimal("0.14");

    public PorFaixaDePreco() {
        super("Variante C - por faixa de preço (6%, 10% ou 14%)");
    }

    @Override
    public BigDecimal aliquota(Moto moto, Dinheiro valorVenda) {
        if (valorVenda.compareTo(LIMITE_POPULAR) <= 0) {
            return POPULAR;
        }
        if (valorVenda.compareTo(LIMITE_MEDIO) <= 0) {
            return MEDIO;
        }
        return PREMIUM;
    }
}
