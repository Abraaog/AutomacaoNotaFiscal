package emiteja.modelo;

/**
 * Estados de processamento do documento fiscal (seção 7.1 do documento de requisitos).
 * podeIrPara() é a máquina de estados: qualquer transição fora dela é proibida.
 */
public enum EstadoDocumento {
    RASCUNHO("Rascunho"),
    PROCESSANDO("Processando"),
    AUTORIZADO("Autorizado"),
    REJEITADO("Rejeitado"),
    PENDENTE("Pendente"),
    CANCELADO("Cancelado");

    private final String nome;

    EstadoDocumento(String nome) {
        this.nome = nome;
    }

    public boolean podeIrPara(EstadoDocumento destino) {
        return switch (this) {
            case RASCUNHO, PENDENTE, REJEITADO -> destino == PROCESSANDO;
            case PROCESSANDO -> destino == AUTORIZADO || destino == REJEITADO || destino == PENDENTE;
            case AUTORIZADO -> destino == CANCELADO;
            case CANCELADO -> false;
        };
    }

    public boolean podeSerEnviado() {
        return podeIrPara(PROCESSANDO);
    }

    @Override
    public String toString() {
        return nome;
    }
}
