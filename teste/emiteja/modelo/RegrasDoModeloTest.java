package emiteja.modelo;

import emiteja.apoio.Ambiente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegrasDoModeloTest {

    @ParameterizedTest(name = "RN04 aceita o chassi {0}")
    @ValueSource(strings = {"9C2KC1670NR000123", "9c2kc1670nr000123", "12345678901234567"})
    void rn04AceitaChassiComDezesseteCaracteresValidos(String chassi) {
        assertTrue(Moto.chassiValido(chassi));
    }

    @ParameterizedTest(name = "RN04 recusa o chassi [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"9C2KC1670NR00012", "9C2KC1670NR0001234", "9C2KC1670NR00012I", "9C2KC1670NR00012O",
            "9C2KC1670NR00012Q", "9C2KC1670NR0001-3"})
    void rn04RecusaChassiForaDoPadrao(String chassi) {
        assertThrows(IllegalArgumentException.class,
                () -> new Moto(chassi, "Honda", "CG", 160, 2026, "Preta", Dinheiro.de("100")));
    }

    @ParameterizedTest(name = "RN05 aceita o documento {0}")
    @ValueSource(strings = {"529.982.247-25", "52998224725", "11.222.333/0001-81"})
    void rn05AceitaCpfECnpjComDigitosCorretos(String documento) {
        Cliente cliente = new Cliente("Cliente", documento, "Rua A", "a@b.com");
        assertEquals(Cliente.normalizarDocumento(documento), cliente.getDocumento());
    }

    @ParameterizedTest(name = "RN05 recusa o documento [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"529.982.247-26", "111.111.111-11", "11.222.333/0001-82", "1234567890"})
    void rn05RecusaDigitoVerificadorErradoOuTamanhoInvalido(String documento) {
        assertThrows(IllegalArgumentException.class, () -> new Cliente("Cliente", documento, "Rua A", "a@b.com"));
    }

    @Test
    @DisplayName("RN03: moto reservada não pode ser reservada de novo; liberar só o que não está disponível")
    void rn03MotoSoEntraEmVendaQuandoDisponivel() {
        Moto moto = Ambiente.novaMoto(160, "15990.00");
        moto.reservar();
        assertEquals(SituacaoMoto.RESERVADA, moto.getSituacao());
        assertThrows(IllegalStateException.class, moto::reservar);

        moto.liberar();
        assertEquals(SituacaoMoto.DISPONIVEL, moto.getSituacao());
        assertThrows(IllegalStateException.class, moto::liberar);
        assertThrows(IllegalStateException.class, moto::marcarVendida);
    }

    @Test
    @DisplayName("Política A: 10% sobre o valor da venda")
    void politicaAAplicaDezPorCento() {
        Moto moto = Ambiente.novaMoto(160, "15990.00");
        assertEquals(Dinheiro.de("1599.00"), new AliquotaUnica().calcular(moto, moto.getPreco()));
    }

    @ParameterizedTest(name = "Política B: {0} cc sobre R$ {1} paga R$ {2}")
    @CsvSource({"160, 15990.00, 1279.20", "161, 20000.00, 2400.00", "500, 30000.00, 3600.00",
            "501, 40000.00, 7200.00"})
    void politicaBRespeitaAsFronteirasDeCilindrada(int cilindrada, String preco, String imposto) {
        Moto moto = Ambiente.novaMoto(cilindrada, preco);
        assertEquals(Dinheiro.de(imposto), new PorCilindrada().calcular(moto, moto.getPreco()));
    }

    @Test
    @DisplayName("Dinheiro: lê o formato brasileiro, arredonda em centavos e recusa negativo")
    void dinheiroEhUmObjetoDeValorSeguro() {
        assertEquals(new BigDecimal("15990.00"), Dinheiro.de("15.990,00").valor());
        assertEquals(Dinheiro.de("0.30"), Dinheiro.de("0.10").multiplicar(new BigDecimal("3")));
        assertThrows(IllegalArgumentException.class, () -> Dinheiro.de("-1"));
        assertThrows(IllegalArgumentException.class, () -> Dinheiro.de("abc"));
    }

    @ParameterizedTest(name = "Extensão, política C: R$ {0} paga R$ {1}")
    @CsvSource({"20000.00, 1200.00", "20000.01, 2000.00", "40000.00, 4000.00", "40000.01, 5600.00"})
    void politicaCRespeitaAsFronteirasDePreco(String preco, String imposto) {
        Moto moto = Ambiente.novaMoto(300, preco);
        assertEquals(Dinheiro.de(imposto), new PorFaixaDePreco().calcular(moto, moto.getPreco()));
    }

    @Test
    @DisplayName("Extensão: a nova política aparece no catálogo e é usada pela Loja sem mudar a Loja")
    void politicaCEntraPeloCatalogoEFuncionaNaVenda() {
        assertTrue(CatalogoPoliticas.todas().stream().anyMatch(p -> p instanceof PorFaixaDePreco));
        Ambiente ambiente = new Ambiente();
        ambiente.loja.trocarPolitica(emiteja.app.DadosDemonstracao.GERENTE, new PorFaixaDePreco());
        DocumentoFiscal documento = ambiente.venderCg160();
        assertEquals(Dinheiro.de("959.40"), documento.getValorImposto());
        assertTrue(documento.getPoliticaAplicada().startsWith("Variante C"));
    }
}
