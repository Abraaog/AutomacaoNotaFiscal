package emiteja.modelo;

import java.util.EnumSet;
import java.util.Set;

/**
 * Perfis de acesso (RN08 e RN10).
 * Gerente: tudo. Vendedor: clientes, vendas e reenvio. Contador: só leitura.
 */
public enum Perfil {
    GERENTE("Gerente", EnumSet.allOf(Permissao.class)),
    VENDEDOR("Vendedor", EnumSet.of(Permissao.CADASTRAR_CLIENTE, Permissao.VENDER, Permissao.REENVIAR)),
    CONTADOR("Contador", EnumSet.noneOf(Permissao.class));

    private final String nome;
    private final Set<Permissao> permissoes;

    Perfil(String nome, Set<Permissao> permissoes) {
        this.nome = nome;
        this.permissoes = permissoes;
    }

    public boolean pode(Permissao permissao) {
        return permissoes.contains(permissao);
    }

    @Override
    public String toString() {
        return nome;
    }
}
