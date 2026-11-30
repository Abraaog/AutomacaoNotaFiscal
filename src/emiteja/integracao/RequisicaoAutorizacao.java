package emiteja.integracao;

import emiteja.modelo.Dinheiro;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.Venda;

/**
 * Dados enviados ao autorizador. A chave de idempotência é o código da venda (RN01):
 * a mesma venda enviada duas vezes recebe a mesma resposta.
 */
public record RequisicaoAutorizacao(String chaveIdempotencia, String codigoVenda, String documentoDestinatario,
                                    String nomeDestinatario, String chassi, Dinheiro valorVenda,
                                    String politicaImposto, Dinheiro imposto) {

    public static RequisicaoAutorizacao de(DocumentoFiscal documento) {
        Venda venda = documento.getVenda();
        return new RequisicaoAutorizacao("VENDA-" + venda.getCodigo(), venda.getCodigo(),
                venda.getCliente().getDocumento(), venda.getCliente().getNome(), venda.getMoto().getChassi(),
                venda.getValor(), documento.getPoliticaAplicada(), documento.getValorImposto());
    }
}
