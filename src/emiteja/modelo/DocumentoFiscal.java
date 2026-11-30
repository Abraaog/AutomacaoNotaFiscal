package emiteja.modelo;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Documento fiscal SIMULADO de uma venda. Guarda o estado de processamento e o histórico.
 * Toda mudança de estado passa por mudarEstado(), que consulta a máquina de estados.
 */
public class DocumentoFiscal {

    public static final int MAX_TENTATIVAS = 3;
    public static final int TAMANHO_MINIMO_JUSTIFICATIVA = 15;
    public static final Duration PRAZO_CANCELAMENTO = Duration.ofHours(24);

    private final int numero;
    private final Venda venda;
    private final Dinheiro valorImposto;
    private final String politicaAplicada;
    private final List<RegistroHistorico> historico = new ArrayList<>();
    private EstadoDocumento estado;
    private String protocolo;
    private String motivoRejeicao;
    private LocalDateTime autorizadoEm;
    private String justificativaCancelamento;
    private int tentativas;

    /** Cria o documento em Rascunho. RN06: o imposto é calculado agora e não muda depois. */
    public DocumentoFiscal(int numero, Venda venda, PoliticaImposto politica, LocalDateTime agora,
                           String responsavel) {
        if (numero <= 0) {
            throw new IllegalArgumentException("O número do documento deve ser positivo");
        }
        if (venda == null || politica == null) {
            throw new IllegalArgumentException("O documento precisa de uma venda e de uma política de imposto");
        }
        this.numero = numero;
        this.venda = venda;
        this.valorImposto = politica.calcular(venda.getMoto(), venda.getValor());
        this.politicaAplicada = politica.getNome();
        mudarEstado(EstadoDocumento.RASCUNHO, agora, responsavel);
    }

    private DocumentoFiscal(int numero, Venda venda, Dinheiro valorImposto, String politicaAplicada) {
        this.numero = numero;
        this.venda = venda;
        this.valorImposto = valorImposto;
        this.politicaAplicada = politicaAplicada;
    }

    /** Reconstrói um documento lido do armazenamento, com estado e histórico gravados. */
    public static DocumentoFiscal restaurar(int numero, Venda venda, Dinheiro valorImposto, String politicaAplicada,
                                            EstadoDocumento estado, String protocolo, String motivoRejeicao,
                                            LocalDateTime autorizadoEm, String justificativaCancelamento,
                                            int tentativas, List<RegistroHistorico> historico) {
        if (numero <= 0 || venda == null || valorImposto == null || estado == null || historico.isEmpty()) {
            throw new IllegalArgumentException("Documento " + numero + " gravado com dados incompletos");
        }
        DocumentoFiscal documento = new DocumentoFiscal(numero, venda, valorImposto, politicaAplicada);
        documento.estado = estado;
        documento.protocolo = protocolo;
        documento.motivoRejeicao = motivoRejeicao;
        documento.autorizadoEm = autorizadoEm;
        documento.justificativaCancelamento = justificativaCancelamento;
        documento.tentativas = tentativas;
        documento.historico.addAll(historico);
        return documento;
    }

    /** Rascunho, Pendente ou Rejeitado vai para Processando. Conta uma tentativa. */
    public void iniciarEnvio(LocalDateTime agora, String responsavel) {
        if (!estado.podeSerEnviado()) {
            throw new IllegalStateException("O documento nº " + numero + " não pode ser enviado no estado " + estado);
        }
        tentativas++;
        mudarEstado(EstadoDocumento.PROCESSANDO, agora, responsavel);
    }

    public void autorizar(String protocolo, LocalDateTime agora, String responsavel) {
        verificarTransicao(EstadoDocumento.AUTORIZADO);
        if (protocolo == null || protocolo.isBlank()) {
            throw new IllegalArgumentException("A autorização precisa de um protocolo");
        }
        venda.getMoto().marcarVendida();
        this.protocolo = protocolo;
        this.autorizadoEm = agora;
        this.motivoRejeicao = null;
        mudarEstado(EstadoDocumento.AUTORIZADO, agora, responsavel);
    }

    public void rejeitar(String motivo, LocalDateTime agora, String responsavel) {
        verificarTransicao(EstadoDocumento.REJEITADO);
        this.motivoRejeicao = motivo;
        mudarEstado(EstadoDocumento.REJEITADO, agora, responsavel);
    }

    /** RN07: sem resposta fica Pendente; na terceira tentativa sem resposta, Rejeitado. */
    public void registrarIndisponibilidade(LocalDateTime agora, String responsavel) {
        if (tentativas >= MAX_TENTATIVAS) {
            rejeitar("Autorizador indisponível após " + MAX_TENTATIVAS + " tentativas", agora, responsavel);
        } else {
            mudarEstado(EstadoDocumento.PENDENTE, agora, responsavel);
        }
    }

    /** RN08: só Autorizado, com justificativa de 15 caracteres ou mais e dentro de 24 horas. */
    public void validarCancelamento(String justificativa, LocalDateTime agora) {
        if (estado != EstadoDocumento.AUTORIZADO) {
            throw new IllegalStateException("Só um documento autorizado pode ser cancelado (estado atual: "
                    + estado + ")");
        }
        if (justificativa == null || justificativa.trim().length() < TAMANHO_MINIMO_JUSTIFICATIVA) {
            throw new IllegalArgumentException("A justificativa precisa ter ao menos "
                    + TAMANHO_MINIMO_JUSTIFICATIVA + " caracteres");
        }
        if (agora.isAfter(autorizadoEm.plus(PRAZO_CANCELAMENTO))) {
            throw new IllegalStateException("Prazo de 24 horas para cancelamento expirado (autorizado em "
                    + autorizadoEm + ")");
        }
    }

    /** RN09: cancela a venda e devolve a moto a Disponível. */
    public void cancelar(String justificativa, LocalDateTime agora, String responsavel) {
        validarCancelamento(justificativa, agora);
        venda.cancelar();
        this.justificativaCancelamento = justificativa.trim();
        mudarEstado(EstadoDocumento.CANCELADO, agora, responsavel);
    }

    public boolean estaPendente() {
        return estado == EstadoDocumento.PENDENTE;
    }

    public int getNumero() {
        return numero;
    }

    public Venda getVenda() {
        return venda;
    }

    public Dinheiro getValorImposto() {
        return valorImposto;
    }

    public String getPoliticaAplicada() {
        return politicaAplicada;
    }

    public EstadoDocumento getEstado() {
        return estado;
    }

    public String getProtocolo() {
        return protocolo;
    }

    public String getMotivoRejeicao() {
        return motivoRejeicao;
    }

    public LocalDateTime getAutorizadoEm() {
        return autorizadoEm;
    }

    public String getJustificativaCancelamento() {
        return justificativaCancelamento;
    }

    public int getTentativas() {
        return tentativas;
    }

    public List<RegistroHistorico> getHistorico() {
        return List.copyOf(historico);
    }

    private void verificarTransicao(EstadoDocumento novo) {
        if (estado != null && !estado.podeIrPara(novo)) {
            throw new IllegalStateException("Transição proibida no documento nº " + numero + ": "
                    + estado + " -> " + novo);
        }
    }

    private void mudarEstado(EstadoDocumento novo, LocalDateTime agora, String responsavel) {
        verificarTransicao(novo);
        historico.add(new RegistroHistorico(estado, novo, agora, responsavel));
        estado = novo;
    }

    @Override
    public String toString() {
        String texto = "Documento nº " + numero + " da venda " + venda.getCodigo() + " - " + estado
                + " - imposto " + valorImposto + " [" + politicaAplicada + "]"
                + " - tentativas: " + tentativas;
        if (protocolo != null) {
            texto += " - protocolo " + protocolo;
        }
        if (estado == EstadoDocumento.REJEITADO) {
            texto += " - motivo: " + motivoRejeicao;
        }
        return texto + " (SEM VALOR FISCAL - SIMULAÇÃO)";
    }
}
