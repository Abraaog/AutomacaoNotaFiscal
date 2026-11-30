package emiteja.servico;

import emiteja.integracao.AutorizadorSimulado;
import emiteja.integracao.AutorizadorSimulado.Cenario;
import emiteja.modelo.Permissao;
import emiteja.modelo.Usuario;

/** UC04 (parte do simulador): só a gerente troca a resposta do autorizador simulado. */
public class ConfiguracaoSimulador {

    private final AutorizadorSimulado simulador;

    public ConfiguracaoSimulador(AutorizadorSimulado simulador) {
        if (simulador == null) {
            throw new IllegalArgumentException("Informe o autorizador simulado");
        }
        this.simulador = simulador;
    }

    public void trocarCenario(Usuario usuario, Cenario cenario) {
        ControleDeAcesso.exigir(usuario, Permissao.CONFIGURAR);
        simulador.setCenario(cenario);
    }

    public Cenario getCenario() {
        return simulador.getCenario();
    }

    /** Usado na demonstração para mostrar que um pedido repetido não chama o autorizador. */
    public int getChamadasAoAutorizador() {
        return simulador.getChamadas();
    }
}
