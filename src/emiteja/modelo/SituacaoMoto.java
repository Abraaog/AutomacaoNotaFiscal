package emiteja.modelo;

public enum SituacaoMoto {
    DISPONIVEL("Disponível"),
    RESERVADA("Reservada"),
    VENDIDA("Vendida");

    private final String nome;

    SituacaoMoto(String nome) {
        this.nome = nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
