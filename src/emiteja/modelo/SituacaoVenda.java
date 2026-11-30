package emiteja.modelo;

public enum SituacaoVenda {
    CONFIRMADA("Confirmada"),
    CANCELADA("Cancelada");

    private final String nome;

    SituacaoVenda(String nome) {
        this.nome = nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
