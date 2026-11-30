package emiteja.persistencia;

/**
 * Mesmo comportamento do BancoArquivo (inclusive o tudo ou nada), mas guarda o JSON em memória.
 * Usado nos testes e na demonstração. falharNaProximaGravacao() simula um erro de disco.
 */
public class BancoMemoria extends Banco {

    private String conteudo;
    private boolean falharNaProximaGravacao;
    private int gravacoes;

    public BancoMemoria() {
        carregar();
    }

    public void falharNaProximaGravacao() {
        this.falharNaProximaGravacao = true;
    }

    public int getGravacoes() {
        return gravacoes;
    }

    @Override
    protected String ler() {
        return conteudo;
    }

    @Override
    protected void gravar(String novoConteudo) {
        if (falharNaProximaGravacao) {
            falharNaProximaGravacao = false;
            throw new FalhaDePersistencia("Falha simulada ao gravar os dados", null);
        }
        conteudo = novoConteudo;
        gravacoes++;
    }
}
