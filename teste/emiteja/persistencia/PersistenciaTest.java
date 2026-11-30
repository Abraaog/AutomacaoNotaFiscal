package emiteja.persistencia;

import emiteja.apoio.Ambiente;
import emiteja.app.DadosDemonstracao;
import emiteja.integracao.AutorizadorSimulado;
import emiteja.modelo.Cliente;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.EstadoDocumento;
import emiteja.modelo.FormaPagamento;
import emiteja.modelo.SituacaoMoto;
import emiteja.servico.Loja;
import emiteja.util.RelogioAjustavel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static emiteja.app.DadosDemonstracao.CHASSI_CG160;
import static emiteja.app.DadosDemonstracao.CHASSI_FAZER250;
import static emiteja.app.DadosDemonstracao.CPF_JOAO;
import static emiteja.app.DadosDemonstracao.CPF_MARIA;
import static emiteja.app.DadosDemonstracao.GERENTE;
import static emiteja.app.DadosDemonstracao.VENDEDOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenciaTest {

    @TempDir
    Path pasta;

    private Loja abrirLoja(Path arquivo) {
        BancoArquivo banco = new BancoArquivo(arquivo);
        return new Loja(banco, banco, banco, banco, new AutorizadorSimulado(),
                new RelogioAjustavel(Ambiente.INICIO));
    }

    @Test
    @DisplayName("Reinício: documentos, estados, motos e numeração continuam iguais depois de reabrir o arquivo")
    void dadosSobrevivemAoReinicio() {
        Path arquivo = pasta.resolve("emiteja.json");
        Loja primeira = abrirLoja(arquivo);
        DadosDemonstracao.popularSeVazio(primeira);
        DocumentoFiscal vendido = primeira.vender(VENDEDOR, CHASSI_CG160, CPF_MARIA, FormaPagamento.PIX);
        primeira.cancelar(GERENTE, vendido.getNumero(), Ambiente.JUSTIFICATIVA);
        primeira.vender(VENDEDOR, CHASSI_FAZER250, CPF_JOAO, FormaPagamento.BOLETO);

        Loja reaberta = abrirLoja(arquivo);

        assertEquals(2, reaberta.listarDocumentos().size());
        DocumentoFiscal relido = reaberta.buscarDocumento(1).orElseThrow();
        assertEquals(EstadoDocumento.CANCELADO, relido.getEstado());
        assertEquals(vendido.getValorImposto(), relido.getValorImposto());
        assertEquals(vendido.getHistorico(), relido.getHistorico());
        assertEquals(4, reaberta.contarMotosDisponiveis());
        assertTrue(Files.notExists(pasta.resolve("emiteja.json.tmp")), "o temporário não pode sobrar");

        DocumentoFiscal proximo = reaberta.vender(VENDEDOR, CHASSI_CG160, CPF_JOAO, FormaPagamento.PIX);
        assertEquals(3, proximo.getNumero());
        assertEquals("V-0003", proximo.getVenda().getCodigo());
    }

    @Test
    @DisplayName("Tudo ou nada: falha ao gravar no meio da venda não deixa venda, documento nem moto reservada")
    void falhaNaGravacaoDesfazTudo() {
        Ambiente ambiente = new Ambiente();
        ambiente.banco.falharNaProximaGravacao();

        assertThrows(FalhaDePersistencia.class, ambiente::venderCg160);

        assertTrue(ambiente.loja.listarDocumentos().isEmpty());
        assertEquals(SituacaoMoto.DISPONIVEL, ambiente.moto(CHASSI_CG160).getSituacao());
        assertEquals(1, ambiente.venderCg160().getNumero());
    }

    @Test
    @DisplayName("Tudo ou nada: uma regra violada não altera nenhum byte do arquivo gravado")
    void regraVioladaNaoAlteraArquivo() throws IOException {
        Path arquivo = pasta.resolve("emiteja.json");
        Loja loja = abrirLoja(arquivo);
        DadosDemonstracao.popularSeVazio(loja);
        loja.vender(VENDEDOR, CHASSI_CG160, CPF_MARIA, FormaPagamento.PIX);
        String antes = Files.readString(arquivo);

        assertThrows(IllegalStateException.class,
                () -> loja.vender(VENDEDOR, CHASSI_CG160, CPF_JOAO, FormaPagamento.PIX));

        assertEquals(antes, Files.readString(arquivo));
    }

    @Test
    @DisplayName("JSON: textos com aspas, barra, acento e quebra de linha voltam iguais")
    void jsonPreservaTextosEspeciais() {
        Path arquivo = pasta.resolve("especial.json");
        Loja loja = abrirLoja(arquivo);
        String endereco = "Rua \"Nova\", 10 \\ fundos\nRio Tinto/PB, ção";
        loja.cadastrarCliente(GERENTE, new Cliente("José D'Ávila", CPF_MARIA, endereco, null));

        Cliente relido = abrirLoja(arquivo).listarClientes().get(0);

        assertEquals("José D'Ávila", relido.getNome());
        assertEquals(endereco, relido.getEndereco());
        assertEquals(null, relido.getEmail());
    }

    @Test
    @DisplayName("Arquivo corrompido é recusado com mensagem clara, em vez de abrir dados pela metade")
    void arquivoCorrompidoEhRecusado() throws IOException {
        Path arquivo = pasta.resolve("corrompido.json");
        Files.writeString(arquivo, "{\"motos\": [ {\"chassi\": ");
        FalhaDePersistencia erro = assertThrows(FalhaDePersistencia.class, () -> new BancoArquivo(arquivo));
        assertFalse(erro.getMessage().isBlank());
    }
}
