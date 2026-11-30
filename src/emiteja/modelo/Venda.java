package emiteja.modelo;

import java.time.LocalDateTime;

public class Venda {

    private final String codigo;
    private final Moto moto;
    private final Cliente cliente;
    private final Usuario vendedor;
    private final FormaPagamento formaPagamento;
    private final Dinheiro valor;
    private final LocalDateTime data;
    private SituacaoVenda situacao;

    /** Confirma uma venda nova: reserva a moto (RN03) e guarda o preço do momento. */
    public Venda(String codigo, Moto moto, Cliente cliente, Usuario vendedor, FormaPagamento formaPagamento,
                 LocalDateTime data) {
        this(codigo, moto, cliente, vendedor, formaPagamento, moto == null ? null : moto.getPreco(), data,
                SituacaoVenda.CONFIRMADA);
        moto.reservar();
    }

    private Venda(String codigo, Moto moto, Cliente cliente, Usuario vendedor, FormaPagamento formaPagamento,
                  Dinheiro valor, LocalDateTime data, SituacaoVenda situacao) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("A venda precisa de um código");
        }
        if (moto == null || cliente == null || vendedor == null) {
            throw new IllegalArgumentException("A venda precisa de moto, cliente e vendedor");
        }
        if (formaPagamento == null || valor == null || data == null || situacao == null) {
            throw new IllegalArgumentException("A venda precisa de forma de pagamento, valor, data e situação");
        }
        this.codigo = codigo;
        this.moto = moto;
        this.cliente = cliente;
        this.vendedor = vendedor;
        this.formaPagamento = formaPagamento;
        this.valor = valor;
        this.data = data;
        this.situacao = situacao;
    }

    /** Reconstrói uma venda lida do armazenamento, sem reservar a moto de novo. */
    public static Venda restaurar(String codigo, Moto moto, Cliente cliente, Usuario vendedor,
                                  FormaPagamento formaPagamento, Dinheiro valor, LocalDateTime data,
                                  SituacaoVenda situacao) {
        return new Venda(codigo, moto, cliente, vendedor, formaPagamento, valor, data, situacao);
    }

    public String getCodigo() {
        return codigo;
    }

    public Moto getMoto() {
        return moto;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public Usuario getVendedor() {
        return vendedor;
    }

    public FormaPagamento getFormaPagamento() {
        return formaPagamento;
    }

    public Dinheiro getValor() {
        return valor;
    }

    public LocalDateTime getData() {
        return data;
    }

    public SituacaoVenda getSituacao() {
        return situacao;
    }

    public boolean estaCancelada() {
        return situacao == SituacaoVenda.CANCELADA;
    }

    /** RN09: cancelar a venda devolve a moto ao estoque. */
    public void cancelar() {
        if (estaCancelada()) {
            throw new IllegalStateException("A venda " + codigo + " já está cancelada");
        }
        situacao = SituacaoVenda.CANCELADA;
        moto.liberar();
    }

    @Override
    public String toString() {
        return "Venda " + codigo + " (" + situacao + ")"
                + "\n  Moto: " + moto
                + "\n  Cliente: " + cliente
                + "\n  Vendedor: " + vendedor
                + "\n  Pagamento: " + formaPagamento + " - " + valor;
    }
}
