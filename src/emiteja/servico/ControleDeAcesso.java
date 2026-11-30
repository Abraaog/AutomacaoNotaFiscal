package emiteja.servico;

import emiteja.modelo.Permissao;
import emiteja.modelo.Usuario;

/** Verificação de permissão feita na camada de serviço, antes de qualquer mudança nos dados. */
final class ControleDeAcesso {

    private ControleDeAcesso() {
    }

    static void exigir(Usuario usuario, Permissao permissao) {
        if (usuario == null) {
            throw new AcessoNegadoException("Entre com um usuário para " + permissao.getDescricao());
        }
        if (!usuario.pode(permissao)) {
            throw new AcessoNegadoException("O perfil " + usuario.getPerfil() + " não tem permissão para "
                    + permissao.getDescricao());
        }
    }
}
