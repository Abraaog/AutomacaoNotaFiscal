package emiteja.modelo;

public class Moto {

    private static final int ANO_MINIMO = 1900;

    private final String chassi;
    private final String marca;
    private final String modelo;
    private final int cilindrada;
    private final int ano;
    private String cor;
    private Dinheiro preco;
    private SituacaoMoto situacao;

    public Moto(String chassi, String marca, String modelo, int cilindrada, int ano, String cor, Dinheiro preco) {
        this(chassi, marca, modelo, cilindrada, ano, cor, preco, SituacaoMoto.DISPONIVEL);
    }

    private Moto(String chassi, String marca, String modelo, int cilindrada, int ano, String cor, Dinheiro preco,
                 SituacaoMoto situacao) {
        if (!chassiValido(chassi)) {
            throw new IllegalArgumentException("Chassi inválido: deve ter 17 caracteres, sem as letras I, O e Q");
        }
        if (marca == null || marca.isBlank() || modelo == null || modelo.isBlank()) {
            throw new IllegalArgumentException("Informe a marca e o modelo da moto");
        }
        if (cilindrada <= 0) {
            throw new IllegalArgumentException("A cilindrada deve ser maior que zero");
        }
        if (ano < ANO_MINIMO) {
            throw new IllegalArgumentException("Ano inválido: " + ano);
        }
        if (situacao == null) {
            throw new IllegalArgumentException("Informe a situação da moto");
        }
        this.chassi = chassi.toUpperCase();
        this.marca = marca.trim();
        this.modelo = modelo.trim();
        this.cilindrada = cilindrada;
        this.ano = ano;
        this.situacao = situacao;
        setCor(cor);
        setPreco(preco);
    }

    /** Reconstrói uma moto lida do armazenamento, já com a situação gravada. */
    public static Moto restaurar(String chassi, String marca, String modelo, int cilindrada, int ano, String cor,
                                 Dinheiro preco, SituacaoMoto situacao) {
        return new Moto(chassi, marca, modelo, cilindrada, ano, cor, preco, situacao);
    }

    public String getChassi() {
        return chassi;
    }

    public String getMarca() {
        return marca;
    }

    public String getModelo() {
        return modelo;
    }

    public int getCilindrada() {
        return cilindrada;
    }

    public int getAno() {
        return ano;
    }

    public String getCor() {
        return cor;
    }

    public void setCor(String cor) {
        if (cor == null || cor.isBlank()) {
            throw new IllegalArgumentException("Informe a cor da moto");
        }
        this.cor = cor.trim();
    }

    public Dinheiro getPreco() {
        return preco;
    }

    public void setPreco(Dinheiro preco) {
        if (preco == null || !preco.ehPositivo()) {
            throw new IllegalArgumentException("O preço deve ser maior que zero");
        }
        this.preco = preco;
    }

    public SituacaoMoto getSituacao() {
        return situacao;
    }

    public boolean estaDisponivel() {
        return situacao == SituacaoMoto.DISPONIVEL;
    }

    /** RN03: só moto Disponível entra em uma venda. */
    public void reservar() {
        if (!estaDisponivel()) {
            throw new IllegalStateException("A moto " + chassi + " não está disponível (" + situacao + ")");
        }
        situacao = SituacaoMoto.RESERVADA;
    }

    public void marcarVendida() {
        if (situacao != SituacaoMoto.RESERVADA) {
            throw new IllegalStateException("Só uma moto reservada pode ser marcada como vendida");
        }
        situacao = SituacaoMoto.VENDIDA;
    }

    /** RN09: a venda cancelada devolve a moto ao estoque. */
    public void liberar() {
        if (estaDisponivel()) {
            throw new IllegalStateException("A moto " + chassi + " já está disponível");
        }
        situacao = SituacaoMoto.DISPONIVEL;
    }

    /** RN04: 17 caracteres alfanuméricos, sem I, O e Q. */
    public static boolean chassiValido(String chassi) {
        return chassi != null && chassi.toUpperCase().matches("[A-HJ-NPR-Z0-9]{17}");
    }

    @Override
    public String toString() {
        return marca + " " + modelo + " " + cilindrada + "cc " + ano + " (" + cor + ") - chassi " + chassi
                + " - " + preco + " - " + situacao;
    }
}
