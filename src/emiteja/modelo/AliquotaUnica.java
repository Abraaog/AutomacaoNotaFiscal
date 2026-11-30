package emiteja.modelo;

import java.math.BigDecimal;

/** Variante A: 10% para qualquer moto. */
public class AliquotaUnica extends PoliticaImposto {

    private static final BigDecimal ALIQUOTA = new BigDecimal("0.10");

    public AliquotaUnica() {
        super("Variante A - alíquota única de 10%");
    }

    @Override
    public BigDecimal aliquota(Moto moto, Dinheiro valorVenda) {
        return ALIQUOTA;
    }
}
