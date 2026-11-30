package emiteja.app;

import emiteja.factory.CriadorNotificadorCliente;
import emiteja.factory.CriadorPainel;
import emiteja.integracao.AutorizadorSimulado;
import emiteja.integracao.AutorizadorSimulado.Cenario;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.FormaPagamento;
import emiteja.modelo.PorCilindrada;
import emiteja.persistencia.BancoArquivo;
import emiteja.persistencia.BancoMemoria;
import emiteja.servico.ConfiguracaoSimulador;
import emiteja.servico.Loja;
import emiteja.singleton.PainelDocumentos;
import emiteja.util.RelogioAjustavel;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;

import static emiteja.app.DadosDemonstracao.CHASSI_BIZ125;
import static emiteja.app.DadosDemonstracao.CHASSI_CB500;
import static emiteja.app.DadosDemonstracao.CHASSI_CG160;
import static emiteja.app.DadosDemonstracao.CHASSI_FAZER250;
import static emiteja.app.DadosDemonstracao.CHASSI_XRE300;
import static emiteja.app.DadosDemonstracao.CNPJ_AUTOPECAS;
import static emiteja.app.DadosDemonstracao.CONTADOR;
import static emiteja.app.DadosDemonstracao.CPF_JOAO;
import static emiteja.app.DadosDemonstracao.CPF_MARIA;
import static emiteja.app.DadosDemonstracao.GERENTE;
import static emiteja.app.DadosDemonstracao.VENDEDOR;

/**
 * Roteiro reproduzível no console: sucesso, violações de regra, repetição de comando,
 * tudo ou nada e recuperação dos dados depois de reiniciar.
 * Usa um arquivo próprio (dados/demonstracao.json), apagado no início, e um relógio fixo.
 */
public class Demonstracao {

    private static final Path ARQUIVO = Path.of("dados", "demonstracao.json");
    private static final String JUSTIFICATIVA = "Cliente desistiu da compra no mesmo dia";

    public static void main(String[] args) throws IOException {
        Files.deleteIfExists(ARQUIVO);
        RelogioAjustavel relogio = new RelogioAjustavel(LocalDateTime.of(2026, 12, 3, 9, 0));
        AutorizadorSimulado autorizador = new AutorizadorSimulado();
        ConfiguracaoSimulador simulador = new ConfiguracaoSimulador(autorizador);
        BancoArquivo banco = new BancoArquivo(ARQUIVO);
        Loja loja = new Loja(banco, banco, banco, banco, autorizador, relogio);
        DadosDemonstracao.popularSeVazio(loja);
        new CriadorNotificadorCliente().cadastrarNaLoja(loja);
        new CriadorPainel().cadastrarNaLoja(loja);
        PainelDocumentos.getInstancia().limpar();

        titulo("1. Estoque inicial: " + loja.contarMotosDisponiveis() + " motos disponíveis");

        titulo("2. Venda autorizada (UC01 + UC02)");
        DocumentoFiscal doc1 = loja.vender(VENDEDOR, CHASSI_CG160, CPF_MARIA, FormaPagamento.PIX);
        System.out.println(doc1);
        System.out.println("Moto: " + doc1.getVenda().getMoto().getSituacao()
                + " | disponíveis: " + loja.contarMotosDisponiveis());

        titulo("3. Repetição: o vendedor pede de novo a emissão da mesma venda (RN01, RN02)");
        int chamadas = autorizador.getChamadas();
        DocumentoFiscal repetido = loja.solicitarEmissao(VENDEDOR, doc1.getVenda().getCodigo());
        System.out.println("Mesmo documento? " + (repetido.getNumero() == doc1.getNumero())
                + " | documentos: " + loja.listarDocumentos().size()
                + " | chamadas ao autorizador: " + chamadas + " -> " + autorizador.getChamadas());

        titulo("4. Violação: vender a mesma moto de novo (RN03)");
        tentar(() -> loja.vender(VENDEDOR, CHASSI_CG160, CPF_JOAO, FormaPagamento.BOLETO));

        titulo("5. Permissões: contador tenta vender e vendedor tenta cancelar (RN08, RN10)");
        tentar(() -> loja.vender(CONTADOR, CHASSI_FAZER250, CPF_MARIA, FormaPagamento.PIX));
        tentar(() -> loja.cancelar(VENDEDOR, doc1.getNumero(), JUSTIFICATIVA));

        titulo("6. Autorizador indisponível: Pendente e depois reenvio (RN07)");
        simulador.trocarCenario(GERENTE, Cenario.INDISPONIVEL);
        DocumentoFiscal doc2 = loja.vender(VENDEDOR, CHASSI_FAZER250, CNPJ_AUTOPECAS, FormaPagamento.BOLETO);
        System.out.println(doc2);
        simulador.trocarCenario(GERENTE, Cenario.SUCESSO);
        loja.reenviarPendentes(VENDEDOR);
        DocumentoFiscal doc2Atual = loja.buscarDocumento(doc2.getNumero()).orElseThrow();
        System.out.println(doc2Atual);
        doc2Atual.getHistorico().forEach(registro -> System.out.println("   " + registro));

        titulo("7. Rejeição do autorizador");
        simulador.trocarCenario(GERENTE, Cenario.REJEICAO);
        DocumentoFiscal doc3 = loja.vender(VENDEDOR, CHASSI_BIZ125, CPF_JOAO, FormaPagamento.CARTAO);
        System.out.println(doc3);
        simulador.trocarCenario(GERENTE, Cenario.SUCESSO);

        titulo("8. Cancelamento: justificativa curta, sucesso e repetição (RN08, RN09)");
        tentar(() -> loja.cancelar(GERENTE, doc1.getNumero(), "desistiu"));
        DocumentoFiscal cancelado = loja.cancelar(GERENTE, doc1.getNumero(), JUSTIFICATIVA);
        System.out.println(cancelado);
        System.out.println("Moto devolvida: " + cancelado.getVenda().getMoto().getSituacao()
                + " | disponíveis: " + loja.contarMotosDisponiveis());
        System.out.println("Cancelar de novo:");
        tentar(() -> loja.cancelar(GERENTE, doc1.getNumero(), JUSTIFICATIVA));

        titulo("9. Prazo de 24 horas para cancelar (fronteira)");
        System.out.println("Documento 2 autorizado em " + doc2Atual.getAutorizadoEm()
                + "; o relógio avança 24h e 1 minuto.");
        relogio.avancar(Duration.ofHours(24).plusMinutes(1));
        tentar(() -> loja.cancelar(GERENTE, doc2Atual.getNumero(), JUSTIFICATIVA));

        titulo("10. Política de imposto variante B (Strategy) e RN06");
        loja.trocarPolitica(GERENTE, new PorCilindrada());
        DocumentoFiscal doc4 = loja.vender(VENDEDOR, CHASSI_CB500, CPF_MARIA, FormaPagamento.FINANCIAMENTO);
        System.out.println(doc4);

        titulo("11. Tudo ou nada: falha ao gravar no meio da venda");
        demonstrarTudoOuNada();

        titulo("12. Reinício: um novo Banco lê o mesmo arquivo " + ARQUIVO);
        BancoArquivo bancoReaberto = new BancoArquivo(ARQUIVO);
        Loja lojaReaberta = new Loja(bancoReaberto, bancoReaberto, bancoReaberto, bancoReaberto,
                new AutorizadorSimulado(), relogio);
        lojaReaberta.listarDocumentos().forEach(System.out::println);
        System.out.println("Motos disponíveis depois de reiniciar: " + lojaReaberta.contarMotosDisponiveis());
        DocumentoFiscal doc5 = lojaReaberta.vender(VENDEDOR, CHASSI_XRE300, CPF_JOAO, FormaPagamento.PIX);
        System.out.println("Próxima venda continua a numeração: " + doc5.getVenda().getCodigo()
                + " / documento nº " + doc5.getNumero());

        titulo("13. Singleton: um único painel para o sistema");
        System.out.println("Mesmo painel? " + (PainelDocumentos.getInstancia() == PainelDocumentos.getInstancia()));
        PainelDocumentos.getInstancia().exibirPainel();
    }

    private static void demonstrarTudoOuNada() {
        BancoMemoria memoria = new BancoMemoria();
        Loja loja = new Loja(memoria, memoria, memoria, memoria, new AutorizadorSimulado(),
                new RelogioAjustavel(LocalDateTime.of(2026, 12, 3, 9, 0)));
        DadosDemonstracao.popularSeVazio(loja);
        memoria.falharNaProximaGravacao();
        tentar(() -> loja.vender(VENDEDOR, CHASSI_CG160, CPF_MARIA, FormaPagamento.PIX));
        System.out.println("Depois da falha: documentos = " + loja.listarDocumentos().size()
                + " | moto CG 160 = " + loja.listarMotos().get(0).getSituacao());
        DocumentoFiscal depois = loja.vender(VENDEDOR, CHASSI_CG160, CPF_MARIA, FormaPagamento.PIX);
        System.out.println("Tentando de novo: " + depois);
    }

    private static void tentar(Runnable acao) {
        try {
            acao.run();
            System.out.println("   (operação aceita)");
        } catch (RuntimeException e) {
            System.out.println("   RECUSADO [" + e.getClass().getSimpleName() + "]: " + e.getMessage());
        }
    }

    private static void titulo(String texto) {
        System.out.println("\n==== " + texto + " ====");
    }
}
