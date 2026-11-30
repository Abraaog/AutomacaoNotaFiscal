package emiteja.servico;

import emiteja.apoio.Ambiente;
import emiteja.integracao.AutorizadorSimulado.Cenario;
import emiteja.integracao.RequisicaoAutorizacao;
import emiteja.integracao.RespostaAutorizador;
import emiteja.modelo.Cliente;
import emiteja.modelo.Dinheiro;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.EstadoDocumento;
import emiteja.modelo.FormaPagamento;
import emiteja.modelo.Moto;
import emiteja.modelo.PorCilindrada;
import emiteja.modelo.SituacaoMoto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static emiteja.apoio.Ambiente.JUSTIFICATIVA;
import static emiteja.app.DadosDemonstracao.CHASSI_CG160;
import static emiteja.app.DadosDemonstracao.CHASSI_FAZER250;
import static emiteja.app.DadosDemonstracao.CONTADOR;
import static emiteja.app.DadosDemonstracao.CPF_JOAO;
import static emiteja.app.DadosDemonstracao.CPF_MARIA;
import static emiteja.app.DadosDemonstracao.GERENTE;
import static emiteja.app.DadosDemonstracao.VENDEDOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LojaTest {

    private final Ambiente ambiente = new Ambiente();
    private final Loja loja = ambiente.loja;

    @Test
    @DisplayName("UC01+UC02: venda confirmada gera documento autorizado e a moto fica Vendida")
    void vendaAutorizada() {
        DocumentoFiscal documento = ambiente.venderCg160();
        assertEquals("V-0001", documento.getVenda().getCodigo());
        assertEquals(EstadoDocumento.AUTORIZADO, documento.getEstado());
        assertEquals(SituacaoMoto.VENDIDA, ambiente.moto(CHASSI_CG160).getSituacao());
        assertEquals(4, loja.contarMotosDisponiveis());
    }

    @Test
    @DisplayName("RN01/RN02: pedir de novo a emissão devolve o mesmo documento, sem chamar o autorizador nem gravar")
    void repeticaoNaoDuplicaEfeito() {
        DocumentoFiscal primeiro = ambiente.venderCg160();
        int chamadas = ambiente.autorizador.getChamadas();
        int gravacoes = ambiente.banco.getGravacoes();

        DocumentoFiscal repetido = loja.solicitarEmissao(VENDEDOR, primeiro.getVenda().getCodigo());

        assertEquals(primeiro.getNumero(), repetido.getNumero());
        assertEquals(1, loja.listarDocumentos().size());
        assertEquals(chamadas, ambiente.autorizador.getChamadas());
        assertEquals(gravacoes, ambiente.banco.getGravacoes());
    }

    @Test
    @DisplayName("Autorizador simulado: a mesma chave de idempotência recebe o mesmo protocolo")
    void autorizadorEhIdempotente() {
        DocumentoFiscal documento = ambiente.venderCg160();
        RespostaAutorizador segunda = ambiente.autorizador.autorizar(RequisicaoAutorizacao.de(documento));
        assertEquals(documento.getProtocolo(), segunda.protocolo());
    }

    @Test
    @DisplayName("RN03: a mesma moto não entra em duas vendas e nenhum documento extra é criado")
    void rn03NaoVendeMotoIndisponivel() {
        ambiente.venderCg160();
        assertThrows(IllegalStateException.class,
                () -> loja.vender(VENDEDOR, CHASSI_CG160, CPF_JOAO, FormaPagamento.BOLETO));
        assertEquals(1, loja.listarDocumentos().size());
    }

    @Test
    @DisplayName("Consistência: moto ou cliente inexistente não gera venda; chassi e CPF não se repetem")
    void referenciasInexistentesEDuplicidades() {
        assertThrows(IllegalArgumentException.class,
                () -> loja.vender(VENDEDOR, "9C2RC6500S0001234", CPF_MARIA, FormaPagamento.PIX));
        assertThrows(IllegalArgumentException.class,
                () -> loja.vender(VENDEDOR, CHASSI_CG160, "390.533.447-05", FormaPagamento.PIX));
        assertTrue(loja.listarDocumentos().isEmpty());
        assertEquals(SituacaoMoto.DISPONIVEL, ambiente.moto(CHASSI_CG160).getSituacao());

        assertThrows(IllegalArgumentException.class, () -> loja.cadastrarMoto(GERENTE,
                new Moto(CHASSI_CG160, "Honda", "CG", 160, 2026, "Azul", Dinheiro.de("1000"))));
        assertThrows(IllegalArgumentException.class, () -> loja.cadastrarCliente(VENDEDOR,
                new Cliente("Outra Maria", CPF_MARIA, "Rua B", "")));
        assertEquals(5, loja.listarMotos().size());
        assertEquals(3, loja.listarClientes().size());
    }

    @Test
    @DisplayName("Perfis: contador não vende, vendedor não cancela, não cadastra moto e não configura")
    void autorizacaoNegadaNaCamadaDeServico() {
        DocumentoFiscal documento = ambiente.venderCg160();
        ConfiguracaoSimulador simulador = new ConfiguracaoSimulador(ambiente.autorizador);

        assertThrows(AcessoNegadoException.class,
                () -> loja.vender(CONTADOR, CHASSI_FAZER250, CPF_MARIA, FormaPagamento.PIX));
        assertThrows(AcessoNegadoException.class,
                () -> loja.cancelar(VENDEDOR, documento.getNumero(), JUSTIFICATIVA));
        assertThrows(AcessoNegadoException.class, () -> loja.cadastrarMoto(VENDEDOR,
                new Moto("9C2RC6500S0001234", "Honda", "CB 650R", 649, 2026, "Cinza", Dinheiro.de("55990"))));
        assertThrows(AcessoNegadoException.class, () -> loja.trocarPolitica(VENDEDOR, new PorCilindrada()));
        assertThrows(AcessoNegadoException.class, () -> simulador.trocarCenario(VENDEDOR, Cenario.REJEICAO));

        assertEquals(EstadoDocumento.AUTORIZADO, documento.getEstado());
        assertEquals(1, loja.listarDocumentos().size());
        assertEquals(5, loja.listarMotos().size());
        assertEquals(Cenario.SUCESSO, simulador.getCenario());
    }

    @Test
    @DisplayName("UC03: gerente cancela, a moto volta ao estoque e cancelar de novo não devolve outra vez")
    void cancelamentoEhFeitoUmaVezSo() {
        DocumentoFiscal documento = ambiente.venderCg160();
        DocumentoFiscal cancelado = loja.cancelar(GERENTE, documento.getNumero(), JUSTIFICATIVA);
        assertEquals(EstadoDocumento.CANCELADO, cancelado.getEstado());
        assertEquals(5, loja.contarMotosDisponiveis());

        assertThrows(IllegalStateException.class,
                () -> loja.cancelar(GERENTE, documento.getNumero(), JUSTIFICATIVA));
        assertEquals(5, loja.contarMotosDisponiveis());
    }

    @Test
    @DisplayName("UC03: sem confirmação do autorizador nada muda; documento continua Autorizado")
    void cancelamentoSemRespostaNaoAlteraNada() {
        DocumentoFiscal documento = ambiente.venderCg160();
        ambiente.autorizador.setCenario(Cenario.INDISPONIVEL);

        assertThrows(IllegalStateException.class,
                () -> loja.cancelar(GERENTE, documento.getNumero(), JUSTIFICATIVA));

        DocumentoFiscal gravado = loja.buscarDocumento(documento.getNumero()).orElseThrow();
        assertEquals(EstadoDocumento.AUTORIZADO, gravado.getEstado());
        assertEquals(SituacaoMoto.VENDIDA, ambiente.moto(CHASSI_CG160).getSituacao());
    }

    @Test
    @DisplayName("RN08 pela Loja: depois de 24 horas e 1 minuto o cancelamento é recusado")
    void prazoDeCancelamentoPelaLoja() {
        DocumentoFiscal documento = ambiente.venderCg160();
        ambiente.relogio.avancar(Duration.ofHours(24).plusMinutes(1));
        assertThrows(IllegalStateException.class,
                () -> loja.cancelar(GERENTE, documento.getNumero(), JUSTIFICATIVA));
    }

    @Test
    @DisplayName("RN07: pendente é reenviado e autorizado; autorizado não é reenviado")
    void reenvioDePendente() {
        ambiente.autorizador.setCenario(Cenario.INDISPONIVEL);
        DocumentoFiscal documento = ambiente.venderCg160();
        assertEquals(EstadoDocumento.PENDENTE, documento.getEstado());

        ambiente.autorizador.setCenario(Cenario.SUCESSO);
        assertEquals(1, loja.reenviarPendentes(VENDEDOR));
        DocumentoFiscal atual = loja.buscarDocumento(documento.getNumero()).orElseThrow();
        assertEquals(EstadoDocumento.AUTORIZADO, atual.getEstado());

        int chamadas = ambiente.autorizador.getChamadas();
        assertThrows(IllegalStateException.class, () -> loja.reenviar(VENDEDOR, documento.getNumero()));
        assertEquals(chamadas, ambiente.autorizador.getChamadas());
    }

    @Test
    @DisplayName("RN06: trocar a política não recalcula documentos já emitidos")
    void rn06PoliticaGravadaNoDocumento() {
        DocumentoFiscal antes = ambiente.venderCg160();
        loja.trocarPolitica(GERENTE, new PorCilindrada());
        DocumentoFiscal depois = loja.vender(VENDEDOR, CHASSI_FAZER250, CPF_JOAO, FormaPagamento.PIX);

        assertEquals(Dinheiro.de("1599.00"), loja.buscarDocumento(antes.getNumero()).orElseThrow().getValorImposto());
        assertEquals(Dinheiro.de("2758.80"), depois.getValorImposto());
        assertSame(loja.getPoliticaAtiva().getClass(), PorCilindrada.class);
    }
}
