package emiteja.notificacao;

/** Canal que leva um aviso até o cliente. */
public interface Notificador {

    void enviar(String destino, String mensagem);
}
