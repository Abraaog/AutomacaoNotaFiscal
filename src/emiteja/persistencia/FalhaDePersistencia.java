package emiteja.persistencia;

/** Erro ao ler ou gravar os dados. Guarda a causa original para diagnóstico. */
public class FalhaDePersistencia extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public FalhaDePersistencia(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
