package emiteja.apoio;

import emiteja.app.DadosDemonstracao;
import emiteja.integracao.AutorizadorSimulado;
import emiteja.modelo.Cliente;
import emiteja.modelo.Dinheiro;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.FormaPagamento;
import emiteja.modelo.Moto;
import emiteja.modelo.Venda;
import emiteja.persistencia.BancoMemoria;
import emiteja.servico.Loja;
import emiteja.util.RelogioAjustavel;

import java.time.LocalDateTime;

/**
 * Monta uma Loja isolada para cada teste: dados em memória, autorizador simulado e relógio fixo.
 * Começa com as 5 motos e os 3 clientes de demonstração.
 */
public class Ambiente {

    public static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 3, 9, 0);
    public static final String JUSTIFICATIVA = "Cliente desistiu da compra no mesmo dia";

    public final BancoMemoria banco = new BancoMemoria();
    public final AutorizadorSimulado autorizador = new AutorizadorSimulado();
    public final RelogioAjustavel relogio = new RelogioAjustavel(INICIO);
    public final Loja loja = new Loja(banco, banco, banco, banco, autorizador, relogio);

    public Ambiente() {
        DadosDemonstracao.popularSeVazio(loja);
    }

    public DocumentoFiscal venderCg160() {
        return loja.vender(DadosDemonstracao.VENDEDOR, DadosDemonstracao.CHASSI_CG160, DadosDemonstracao.CPF_MARIA,
                FormaPagamento.PIX);
    }

    public Moto moto(String chassi) {
        return loja.listarMotos().stream().filter(m -> m.getChassi().equals(chassi)).findFirst().orElseThrow();
    }

    public static Moto novaMoto(int cilindrada, String preco) {
        return new Moto(DadosDemonstracao.CHASSI_CG160, "Honda", "Teste", cilindrada, 2026, "Preta",
                Dinheiro.de(preco));
    }

    public static Cliente novoCliente() {
        return new Cliente("Maria Souza", DadosDemonstracao.CPF_MARIA, "Rua das Flores, 100", "maria@email.com");
    }

    /** Documento novo em Rascunho, criado direto no domínio (sem Loja). */
    public static DocumentoFiscal novoDocumento() {
        Venda venda = new Venda("V-0001", novaMoto(160, "15990.00"), novoCliente(), DadosDemonstracao.VENDEDOR,
                FormaPagamento.PIX, INICIO);
        return new DocumentoFiscal(1, venda, new emiteja.modelo.AliquotaUnica(), INICIO, "marcos");
    }
}
