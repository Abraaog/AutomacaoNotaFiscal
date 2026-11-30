package emiteja.modelo;

/** Ações que mudam dados. Consultar não precisa de permissão: todos os perfis podem. */
public enum Permissao {
    CADASTRAR_MOTO("cadastrar moto"),
    CADASTRAR_CLIENTE("cadastrar cliente"),
    VENDER("registrar venda"),
    REENVIAR("reenviar documento"),
    CANCELAR("cancelar documento"),
    CONFIGURAR("alterar configurações");

    private final String descricao;

    Permissao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
