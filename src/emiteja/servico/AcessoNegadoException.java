package emiteja.servico;

/** O perfil do usuário não tem permissão para a operação pedida. */
public class AcessoNegadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
