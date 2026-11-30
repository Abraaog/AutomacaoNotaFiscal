package emiteja.modelo;

public enum FormaPagamento {
    PIX("PIX"),
    CARTAO("Cartão"),
    BOLETO("Boleto"),
    FINANCIAMENTO("Financiamento");

    private final String nome;

    FormaPagamento(String nome) {
        this.nome = nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
