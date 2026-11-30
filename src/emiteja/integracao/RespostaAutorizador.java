package emiteja.integracao;

/** Resposta do autorizador: AUTORIZADO, REJEITADO, INDISPONIVEL ou CANCELADO. */
public record RespostaAutorizador(Status status, String protocolo, String motivo) {

    public enum Status { AUTORIZADO, REJEITADO, INDISPONIVEL, CANCELADO }

    public RespostaAutorizador {
        if (status == null) {
            throw new IllegalArgumentException("A resposta precisa de um status");
        }
    }

    public static RespostaAutorizador autorizado(String protocolo) {
        return new RespostaAutorizador(Status.AUTORIZADO, protocolo, null);
    }

    public static RespostaAutorizador rejeitado(String motivo) {
        return new RespostaAutorizador(Status.REJEITADO, null, motivo);
    }

    public static RespostaAutorizador indisponivel() {
        return new RespostaAutorizador(Status.INDISPONIVEL, null, "Autorizador não respondeu");
    }

    public static RespostaAutorizador cancelado(String protocolo) {
        return new RespostaAutorizador(Status.CANCELADO, protocolo, null);
    }
}
