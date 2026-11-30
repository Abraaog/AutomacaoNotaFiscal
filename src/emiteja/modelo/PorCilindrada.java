package emiteja.modelo;

import java.math.BigDecimal;

/** Variante B: até 160 cc paga 8%, até 500 cc paga 12%, acima disso 18%. */
public class PorCilindrada extends PoliticaImposto {

    public static final int LIMITE_BAIXA = 160;
    public static final int LIMITE_MEDIA = 500;

    private static final BigDecimal BAIXA = new BigDecimal("0.08");
    private static final BigDecimal MEDIA = new BigDecimal("0.12");
    private static final BigDecimal ALTA = new BigDecimal("0.18");

    public PorCilindrada() {
        super("Variante B - por cilindrada (8%, 12% ou 18%)");
    }

    @Override
    public BigDecimal aliquota(Moto moto, Dinheiro valorVenda) {
        if (moto.getCilindrada() <= LIMITE_BAIXA) {
            return BAIXA;
        }
        if (moto.getCilindrada() <= LIMITE_MEDIA) {
            return MEDIA;
        }
        return ALTA;
    }
}
