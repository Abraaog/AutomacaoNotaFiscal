package emiteja.app;

import emiteja.factory.CriadorNotificadorCliente;
import emiteja.factory.CriadorObservador;
import emiteja.factory.CriadorPainel;
import emiteja.integracao.AutorizadorSimulado;
import emiteja.persistencia.BancoArquivo;
import emiteja.servico.ConfiguracaoSimulador;
import emiteja.servico.Loja;
import emiteja.singleton.PainelDocumentos;

import java.nio.file.Path;
import java.time.Clock;

/** Só monta e liga os componentes; as regras ficam no modelo e no serviço. */
public class Main {

    public static final Path ARQUIVO_DADOS = Path.of("dados", "emiteja.json");

    public static void main(String[] args) {
        BancoArquivo banco = new BancoArquivo(ARQUIVO_DADOS);
        AutorizadorSimulado autorizador = new AutorizadorSimulado();
        Loja loja = new Loja(banco, banco, banco, banco, autorizador, Clock.systemDefaultZone());
        DadosDemonstracao.popularSeVazio(loja);

        CriadorObservador[] criadores = {new CriadorNotificadorCliente(), new CriadorPainel()};
        for (CriadorObservador criador : criadores) {
            criador.cadastrarNaLoja(loja);
        }

        PainelDocumentos painel = PainelDocumentos.getInstancia();
        loja.listarDocumentos().forEach(painel::documentoAtualizado);

        new TelaVenda(loja, new ConfiguracaoSimulador(autorizador), DadosDemonstracao.usuarios(),
                banco.getArquivo()).abrir();
    }
}
