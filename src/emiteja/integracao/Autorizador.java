package emiteja.integracao;

/**
 * Contrato de integração com o autorizador de documentos (seção 7.2 do documento de requisitos).
 * O sistema só conhece esta interface; trocar o simulador por outro não muda as regras de negócio.
 */
public interface Autorizador {

    RespostaAutorizador autorizar(RequisicaoAutorizacao requisicao);

    RespostaAutorizador cancelar(String protocolo, String justificativa);
}
