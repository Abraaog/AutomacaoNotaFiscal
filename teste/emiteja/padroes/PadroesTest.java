package emiteja.padroes;

import emiteja.apoio.Ambiente;
import emiteja.factory.CriadorNotificadorCliente;
import emiteja.factory.CriadorPainel;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.EstadoDocumento;
import emiteja.notificacao.NotificadorEmail;
import emiteja.observer.NotificadorCliente;
import emiteja.observer.ObservadorDocumento;
import emiteja.persistencia.FalhaDePersistencia;
import emiteja.singleton.PainelDocumentos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static emiteja.apoio.Ambiente.JUSTIFICATIVA;
import static emiteja.app.DadosDemonstracao.CHASSI_FAZER250;
import static emiteja.app.DadosDemonstracao.CPF_JOAO;
import static emiteja.app.DadosDemonstracao.GERENTE;
import static emiteja.app.DadosDemonstracao.VENDEDOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PadroesTest {

    private final Ambiente ambiente = new Ambiente();

    @BeforeEach
    void limparPainel() {
        PainelDocumentos.getInstancia().limpar();
    }

    @Test
    @DisplayName("Observer: cada mudança gravada avisa o observador; operação desfeita não avisa")
    void observerSoRecebeOQueFoiGravado() {
        List<EstadoDocumento> recebidos = new ArrayList<>();
        ObservadorDocumento observador = documento -> recebidos.add(documento.getEstado());
        ambiente.loja.cadastrarObservador(observador);

        DocumentoFiscal documento = ambiente.venderCg160();
        ambiente.loja.cancelar(GERENTE, documento.getNumero(), JUSTIFICATIVA);
        ambiente.banco.falharNaProximaGravacao();
        assertThrows(FalhaDePersistencia.class,
                () -> ambiente.loja.vender(VENDEDOR, CHASSI_FAZER250, CPF_JOAO, emiteja.modelo.FormaPagamento.PIX));

        assertEquals(List.of(EstadoDocumento.AUTORIZADO, EstadoDocumento.CANCELADO), recebidos);
    }

    @Test
    @DisplayName("Null Object: cliente sem e-mail não recebe mensagem e nada quebra")
    void nullObjectEvitaTesteDeNulo() {
        NotificadorEmail email = new NotificadorEmail();
        ambiente.loja.cadastrarObservador(new NotificadorCliente(email));
        ambiente.loja.cadastrarObservador(new NotificadorCliente(null));

        ambiente.loja.vender(VENDEDOR, CHASSI_FAZER250, CPF_JOAO, emiteja.modelo.FormaPagamento.PIX);
        assertTrue(email.getEnviados().isEmpty(), "João não tem e-mail");

        ambiente.venderCg160();
        assertEquals(1, email.getEnviados().size());
        assertTrue(email.getEnviados().get(0).contains("maria@email.com"));
    }

    @Test
    @DisplayName("Factory Method: cada criador fabrica o seu observador e o cadastro na Loja é o mesmo")
    void factoryMethodDelegaACriacao() {
        assertInstanceOf(NotificadorCliente.class, new CriadorNotificadorCliente().criarObservador());
        assertSame(PainelDocumentos.getInstancia(), new CriadorPainel().criarObservador());

        new CriadorPainel().cadastrarNaLoja(ambiente.loja);
        ambiente.venderCg160();
        assertEquals(1, PainelDocumentos.getInstancia().getLinhas().size());
    }

    @Test
    @DisplayName("Singleton: uma instância só, que atualiza a linha do documento em vez de duplicar")
    void singletonMantemUmaLinhaPorDocumento() {
        PainelDocumentos painel = PainelDocumentos.getInstancia();
        assertSame(painel, PainelDocumentos.getInstancia());
        ambiente.loja.cadastrarObservador(painel);

        DocumentoFiscal documento = ambiente.venderCg160();
        ambiente.loja.cancelar(GERENTE, documento.getNumero(), JUSTIFICATIVA);

        assertEquals(1, painel.getLinhas().size());
        assertTrue(painel.getLinhas().get(0).endsWith("Cancelado"));
    }
}
