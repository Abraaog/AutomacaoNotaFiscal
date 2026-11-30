package emiteja.modelo;

import emiteja.apoio.Ambiente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDateTime;

import static emiteja.apoio.Ambiente.INICIO;
import static emiteja.apoio.Ambiente.JUSTIFICATIVA;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentoFiscalTest {

    private static DocumentoFiscal autorizado() {
        DocumentoFiscal documento = Ambiente.novoDocumento();
        documento.iniciarEnvio(INICIO, "marcos");
        documento.autorizar("SIM-V-0001", INICIO, "autorizador");
        return documento;
    }

    @Test
    @DisplayName("Documento novo nasce em Rascunho com o imposto e a política gravados (RN06)")
    void documentoNovoNasceEmRascunho() {
        DocumentoFiscal documento = Ambiente.novoDocumento();
        assertEquals(EstadoDocumento.RASCUNHO, documento.getEstado());
        assertEquals(Dinheiro.de("1599.00"), documento.getValorImposto());
        assertEquals(new AliquotaUnica().getNome(), documento.getPoliticaAplicada());
        assertEquals(1, documento.getHistorico().size());
    }

    @Test
    @DisplayName("Autorizar marca a moto como Vendida e registra protocolo e histórico")
    void autorizarMudaEstadoEMoto() {
        DocumentoFiscal documento = autorizado();
        assertEquals(EstadoDocumento.AUTORIZADO, documento.getEstado());
        assertEquals(SituacaoMoto.VENDIDA, documento.getVenda().getMoto().getSituacao());
        assertEquals("SIM-V-0001", documento.getProtocolo());
        assertEquals(3, documento.getHistorico().size());
    }

    @Test
    @DisplayName("RN07 (fronteira): 1ª e 2ª falta de resposta deixam Pendente; a 3ª rejeita")
    void rn07TerceiraIndisponibilidadeRejeita() {
        DocumentoFiscal documento = Ambiente.novoDocumento();
        for (int tentativa = 1; tentativa < DocumentoFiscal.MAX_TENTATIVAS; tentativa++) {
            documento.iniciarEnvio(INICIO, "marcos");
            documento.registrarIndisponibilidade(INICIO, "autorizador");
            assertEquals(EstadoDocumento.PENDENTE, documento.getEstado(), "tentativa " + tentativa);
        }
        documento.iniciarEnvio(INICIO, "marcos");
        documento.registrarIndisponibilidade(INICIO, "autorizador");
        assertEquals(EstadoDocumento.REJEITADO, documento.getEstado());
        assertEquals(3, documento.getTentativas());
    }

    @Test
    @DisplayName("Transições proibidas: autorizar sem enviar, cancelar rascunho e reenviar autorizado")
    void transicoesProibidasSaoRecusadas() {
        DocumentoFiscal rascunho = Ambiente.novoDocumento();
        assertThrows(IllegalStateException.class, () -> rascunho.autorizar("P", INICIO, "autorizador"));
        assertThrows(IllegalStateException.class, () -> rascunho.cancelar(JUSTIFICATIVA, INICIO, "sandra"));
        assertEquals(EstadoDocumento.RASCUNHO, rascunho.getEstado());

        DocumentoFiscal autorizado = autorizado();
        assertThrows(IllegalStateException.class, () -> autorizado.iniciarEnvio(INICIO, "marcos"));
        assertEquals(1, autorizado.getTentativas());
    }

    @ParameterizedTest(name = "Cancelado é final: não vai para {0}")
    @EnumSource(EstadoDocumento.class)
    void canceladoNaoVaiParaNenhumEstado(EstadoDocumento destino) {
        assertFalse(EstadoDocumento.CANCELADO.podeIrPara(destino));
    }

    @Test
    @DisplayName("RN08 (fronteira): justificativa com 14 caracteres é recusada e com 15 é aceita")
    void rn08FronteiraDaJustificativa() {
        DocumentoFiscal documento = autorizado();
        assertThrows(IllegalArgumentException.class, () -> documento.validarCancelamento("a".repeat(14), INICIO));
        assertDoesNotThrow(() -> documento.validarCancelamento("a".repeat(15), INICIO));
    }

    @Test
    @DisplayName("RN08 (fronteira): cancela com exatamente 24 horas, mas não com 24 horas e 1 minuto")
    void rn08FronteiraDoPrazo() {
        DocumentoFiscal documento = autorizado();
        LocalDateTime limite = INICIO.plusHours(24);
        assertDoesNotThrow(() -> documento.validarCancelamento(JUSTIFICATIVA, limite));
        assertThrows(IllegalStateException.class,
                () -> documento.validarCancelamento(JUSTIFICATIVA, limite.plusMinutes(1)));
    }

    @Test
    @DisplayName("RN09: cancelar cancela a venda e devolve a moto a Disponível")
    void rn09CancelarDevolveAMoto() {
        DocumentoFiscal documento = autorizado();
        documento.cancelar(JUSTIFICATIVA, INICIO.plusHours(1), "sandra");
        assertEquals(EstadoDocumento.CANCELADO, documento.getEstado());
        assertEquals(SituacaoVenda.CANCELADA, documento.getVenda().getSituacao());
        assertEquals(SituacaoMoto.DISPONIVEL, documento.getVenda().getMoto().getSituacao());
        assertEquals("sandra", documento.getHistorico().get(documento.getHistorico().size() - 1).responsavel());
    }
}
