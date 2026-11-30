package emiteja.modelo;

import java.math.BigDecimal;

/**
 * Strategy: cada política sabe a sua alíquota.
 * Template Method: calcular() é fixo e chama aliquota(), que cada subclasse define.
 */
public abstract class PoliticaImposto {

    private final String nome;

    protected PoliticaImposto(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("A política de imposto precisa de um nome");
        }
        this.nome = nome;
    }

    public String getNome() {
        return nome;
    }

    public abstract BigDecimal aliquota(Moto moto, Dinheiro valorVenda);

    public final Dinheiro calcular(Moto moto, Dinheiro valorVenda) {
        if (moto == null || valorVenda == null) {
            throw new IllegalArgumentException("Informe a moto e o valor da venda");
        }
        return valorVenda.multiplicar(aliquota(moto, valorVenda));
    }

    @Override
    public String toString() {
        return nome;
    }
}
