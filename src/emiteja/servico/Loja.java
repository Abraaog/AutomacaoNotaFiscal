package emiteja.servico;

import emiteja.integracao.Autorizador;
import emiteja.integracao.RequisicaoAutorizacao;
import emiteja.integracao.RespostaAutorizador;
import emiteja.modelo.AliquotaUnica;
import emiteja.modelo.Cliente;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.FormaPagamento;
import emiteja.modelo.Moto;
import emiteja.modelo.Permissao;
import emiteja.modelo.PoliticaImposto;
import emiteja.modelo.Usuario;
import emiteja.modelo.Venda;
import emiteja.observer.ObservadorDocumento;
import emiteja.repositorio.RepositorioClientes;
import emiteja.repositorio.RepositorioDocumentos;
import emiteja.repositorio.RepositorioMotos;
import emiteja.repositorio.Transacao;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Facade: a tela só conversa com a Loja, que executa os casos de uso.
 * Cada operação de escrita: (1) confere a permissão do perfil, (2) roda dentro de uma transação
 * tudo ou nada e (3) só depois de gravar avisa os observadores (Observer).
 * As dependências chegam pelo construtor, então os testes trocam arquivo por memória
 * e o autorizador real por um simulado sem mudar nada aqui.
 */
public class Loja {

    private static final String AUTORIZADOR = "autorizador";

    private final RepositorioMotos motos;
    private final RepositorioClientes clientes;
    private final RepositorioDocumentos documentos;
    private final Transacao transacao;
    private final Autorizador autorizador;
    private final Clock relogio;
    private final List<ObservadorDocumento> observadores = new ArrayList<>();
    private PoliticaImposto politicaAtiva = new AliquotaUnica();

    public Loja(RepositorioMotos motos, RepositorioClientes clientes, RepositorioDocumentos documentos,
                Transacao transacao, Autorizador autorizador, Clock relogio) {
        if (motos == null || clientes == null || documentos == null || transacao == null
                || autorizador == null || relogio == null) {
            throw new IllegalArgumentException("A Loja precisa de repositórios, transação, autorizador e relógio");
        }
        this.motos = motos;
        this.clientes = clientes;
        this.documentos = documentos;
        this.transacao = transacao;
        this.autorizador = autorizador;
        this.relogio = relogio;
    }

    public void cadastrarObservador(ObservadorDocumento observador) {
        if (observador == null) {
            throw new IllegalArgumentException("O observador não pode ser nulo");
        }
        if (!observadores.contains(observador)) {
            observadores.add(observador);
        }
    }

    public void removerObservador(ObservadorDocumento observador) {
        observadores.remove(observador);
    }

    /** US02 / RN04: só a gerente cadastra; o chassi não pode repetir. */
    public Moto cadastrarMoto(Usuario usuario, Moto moto) {
        ControleDeAcesso.exigir(usuario, Permissao.CADASTRAR_MOTO);
        return transacao.executar(() -> {
            if (motos.buscarMoto(moto.getChassi()).isPresent()) {
                throw new IllegalArgumentException("Já existe moto com o chassi " + moto.getChassi());
            }
            motos.salvar(moto);
            return moto;
        });
    }

    /** US04 / RN05: o CPF ou CNPJ já foi validado no Cliente; aqui não pode repetir. */
    public Cliente cadastrarCliente(Usuario usuario, Cliente cliente) {
        ControleDeAcesso.exigir(usuario, Permissao.CADASTRAR_CLIENTE);
        return transacao.executar(() -> {
            if (clientes.buscarCliente(cliente.getDocumento()).isPresent()) {
                throw new IllegalArgumentException("Já existe cliente com o documento " + cliente.getIdentificacao());
            }
            clientes.salvar(cliente);
            return cliente;
        });
    }

    /**
     * UC01 + UC02: confirma a venda e emite o documento, tudo na mesma transação.
     * Reserva a moto (RN03), cria o documento com o imposto da política ativa (RN06) e envia ao autorizador.
     * Se algo falhar no meio, nada fica gravado: nem venda, nem documento, nem moto reservada.
     */
    public DocumentoFiscal vender(Usuario usuario, String chassi, String documentoCliente, FormaPagamento forma) {
        ControleDeAcesso.exigir(usuario, Permissao.VENDER);
        DocumentoFiscal documento = transacao.executar(() -> {
            Moto moto = motos.buscarMoto(chassi)
                    .orElseThrow(() -> new IllegalArgumentException("Moto não encontrada: " + chassi));
            Cliente cliente = clientes.buscarCliente(documentoCliente)
                    .orElseThrow(() -> new IllegalArgumentException("Cliente não cadastrado: " + documentoCliente));
            int numero = proximoNumero();
            Venda venda = new Venda(String.format("V-%04d", numero), moto, cliente, usuario, forma, agora());
            DocumentoFiscal novo = new DocumentoFiscal(numero, venda, politicaAtiva, agora(), usuario.getLogin());
            enviar(novo, usuario);
            motos.salvar(moto);
            documentos.salvar(novo);
            return novo;
        });
        avisarObservadores(documento);
        return documento;
    }

    /**
     * RN01 / RN02: pedir de novo a emissão de uma venda devolve o documento que já existe,
     * sem novo envio ao autorizador e sem gravar nada.
     */
    public DocumentoFiscal solicitarEmissao(Usuario usuario, String codigoVenda) {
        ControleDeAcesso.exigir(usuario, Permissao.VENDER);
        return documentos.buscarPorVenda(codigoVenda)
                .orElseThrow(() -> new IllegalArgumentException("Venda não encontrada: " + codigoVenda));
    }

    /** RN07: reenvia um documento Pendente ou Rejeitado. */
    public DocumentoFiscal reenviar(Usuario usuario, int numero) {
        ControleDeAcesso.exigir(usuario, Permissao.REENVIAR);
        DocumentoFiscal documento = transacao.executar(() -> {
            DocumentoFiscal encontrado = documentoObrigatorio(numero);
            enviar(encontrado, usuario);
            documentos.salvar(encontrado);
            return encontrado;
        });
        avisarObservadores(documento);
        return documento;
    }

    /** RN07: reenvia todos os Pendentes de uma vez. */
    public int reenviarPendentes(Usuario usuario) {
        ControleDeAcesso.exigir(usuario, Permissao.REENVIAR);
        List<DocumentoFiscal> reenviados = transacao.executar(() -> {
            List<DocumentoFiscal> lista = new ArrayList<>();
            for (DocumentoFiscal documento : documentos.listarDocumentos()) {
                if (documento.estaPendente()) {
                    enviar(documento, usuario);
                    documentos.salvar(documento);
                    lista.add(documento);
                }
            }
            return lista;
        });
        reenviados.forEach(this::avisarObservadores);
        return reenviados.size();
    }

    /**
     * UC03: só a gerente (RN08). Confere estado, justificativa e prazo antes de chamar o autorizador.
     * Se o autorizador não confirmar, nada muda: o documento continua Autorizado.
     * Com a confirmação, cancela a venda e devolve a moto (RN09), tudo na mesma transação.
     */
    public DocumentoFiscal cancelar(Usuario usuario, int numero, String justificativa) {
        ControleDeAcesso.exigir(usuario, Permissao.CANCELAR);
        DocumentoFiscal documento = transacao.executar(() -> {
            DocumentoFiscal encontrado = documentoObrigatorio(numero);
            encontrado.validarCancelamento(justificativa, agora());
            RespostaAutorizador resposta = autorizador.cancelar(encontrado.getProtocolo(), justificativa);
            if (resposta.status() != RespostaAutorizador.Status.CANCELADO) {
                throw new IllegalStateException("O autorizador não confirmou o cancelamento ("
                        + resposta.motivo() + "). O documento continua Autorizado; tente de novo.");
            }
            encontrado.cancelar(justificativa, agora(), usuario.getLogin());
            motos.salvar(encontrado.getVenda().getMoto());
            documentos.salvar(encontrado);
            return encontrado;
        });
        avisarObservadores(documento);
        return documento;
    }

    /** UC04: só a gerente troca a política. Vale para as próximas emissões (RN06). */
    public void trocarPolitica(Usuario usuario, PoliticaImposto politica) {
        ControleDeAcesso.exigir(usuario, Permissao.CONFIGURAR);
        if (politica == null) {
            throw new IllegalArgumentException("Escolha uma política de imposto");
        }
        this.politicaAtiva = politica;
    }

    public PoliticaImposto getPoliticaAtiva() {
        return politicaAtiva;
    }

    public List<Moto> listarMotos() {
        return motos.listarMotos();
    }

    public List<Moto> listarMotosDisponiveis() {
        return motos.listarMotos().stream().filter(Moto::estaDisponivel).toList();
    }

    public int contarMotosDisponiveis() {
        return listarMotosDisponiveis().size();
    }

    public List<Cliente> listarClientes() {
        return clientes.listarClientes();
    }

    public List<DocumentoFiscal> listarDocumentos() {
        return documentos.listarDocumentos();
    }

    public Optional<DocumentoFiscal> buscarDocumento(int numero) {
        return documentos.buscarDocumento(numero);
    }

    private void enviar(DocumentoFiscal documento, Usuario usuario) {
        documento.iniciarEnvio(agora(), usuario.getLogin());
        RespostaAutorizador resposta = autorizador.autorizar(RequisicaoAutorizacao.de(documento));
        switch (resposta.status()) {
            case AUTORIZADO -> documento.autorizar(resposta.protocolo(), agora(), AUTORIZADOR);
            case REJEITADO -> documento.rejeitar(resposta.motivo(), agora(), AUTORIZADOR);
            case INDISPONIVEL -> documento.registrarIndisponibilidade(agora(), AUTORIZADOR);
            default -> throw new IllegalStateException("Resposta inesperada do autorizador: " + resposta.status());
        }
    }

    private DocumentoFiscal documentoObrigatorio(int numero) {
        return documentos.buscarDocumento(numero)
                .orElseThrow(() -> new IllegalArgumentException("Documento não encontrado: " + numero));
    }

    /** O número do documento vem dos dados gravados, então continua certo depois de reiniciar. */
    private int proximoNumero() {
        return documentos.listarDocumentos().stream().mapToInt(DocumentoFiscal::getNumero).max().orElse(0) + 1;
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(relogio).withSecond(0).withNano(0);
    }

    /** Os avisos saem só depois da gravação: uma operação desfeita não gera aviso. */
    private void avisarObservadores(DocumentoFiscal documento) {
        for (ObservadorDocumento observador : observadores) {
            try {
                observador.documentoAtualizado(documento);
            } catch (RuntimeException erro) {
                System.err.println("Aviso: o observador " + observador.getClass().getSimpleName()
                        + " falhou ao receber o documento " + documento.getNumero() + ": " + erro.getMessage());
            }
        }
    }
}
