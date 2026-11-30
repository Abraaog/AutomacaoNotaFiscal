package emiteja.integracao;

import java.util.HashMap;
import java.util.Map;

/**
 * Autorizador SIMULADO: não acessa nenhum serviço externo.
 * A resposta depende do cenário escolhido pela gerente (UC04).
 * Pedido repetido com a mesma chave devolve a mesma autorização, sem novo protocolo.
 */
public class AutorizadorSimulado implements Autorizador {

    public enum Cenario {
        SUCESSO("Sucesso"),
        REJEICAO("Rejeição"),
        INDISPONIVEL("Indisponível");

        private final String nome;

        Cenario(String nome) {
            this.nome = nome;
        }

        @Override
        public String toString() {
            return nome;
        }
    }

    private final Map<String, RespostaAutorizador> autorizados = new HashMap<>();
    private Cenario cenario = Cenario.SUCESSO;
    private int chamadas;

    @Override
    public RespostaAutorizador autorizar(RequisicaoAutorizacao requisicao) {
        chamadas++;
        RespostaAutorizador anterior = autorizados.get(requisicao.chaveIdempotencia());
        if (anterior != null) {
            return anterior;
        }
        return switch (cenario) {
            case SUCESSO -> {
                RespostaAutorizador resposta = RespostaAutorizador.autorizado("SIM-" + requisicao.codigoVenda());
                autorizados.put(requisicao.chaveIdempotencia(), resposta);
                yield resposta;
            }
            case REJEICAO -> RespostaAutorizador.rejeitado("R01 - dados do destinatário recusados (simulação)");
            case INDISPONIVEL -> RespostaAutorizador.indisponivel();
        };
    }

    @Override
    public RespostaAutorizador cancelar(String protocolo, String justificativa) {
        chamadas++;
        if (cenario == Cenario.INDISPONIVEL) {
            return RespostaAutorizador.indisponivel();
        }
        return RespostaAutorizador.cancelado(protocolo);
    }

    public Cenario getCenario() {
        return cenario;
    }

    public void setCenario(Cenario cenario) {
        if (cenario == null) {
            throw new IllegalArgumentException("Escolha um cenário");
        }
        this.cenario = cenario;
    }

    /** Quantas vezes o autorizador foi chamado. Usado para provar que um pedido repetido não reenvia. */
    public int getChamadas() {
        return chamadas;
    }
}
