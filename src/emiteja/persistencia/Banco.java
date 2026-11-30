package emiteja.persistencia;

import emiteja.modelo.Cliente;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.Moto;
import emiteja.repositorio.RepositorioClientes;
import emiteja.repositorio.RepositorioDocumentos;
import emiteja.repositorio.RepositorioMotos;
import emiteja.repositorio.Transacao;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Implementa os contratos de repositório guardando tudo em um único documento JSON.
 *
 * Tudo ou nada: a operação mexe nos objetos em memória; no fim, o estado inteiro é gravado de uma vez.
 * Se qualquer passo falhar (regra violada ou erro de gravação), a memória é descartada e recarregada
 * do último conteúdo gravado, então nunca sobra uma atualização pela metade.
 *
 * Template Method: onde o conteúdo fica (arquivo ou memória) é decidido pelas subclasses em ler() e gravar().
 */
public abstract class Banco implements RepositorioMotos, RepositorioClientes, RepositorioDocumentos, Transacao {

    private static final int VERSAO_FORMATO = 1;

    private final Map<String, Moto> motos = new LinkedHashMap<>();
    private final Map<String, Cliente> clientes = new LinkedHashMap<>();
    private final Map<Integer, DocumentoFiscal> documentos = new LinkedHashMap<>();
    private boolean emTransacao;

    /** Devolve o último conteúdo gravado, ou null se ainda não há dados. */
    protected abstract String ler();

    /** Grava o conteúdo inteiro. Precisa ser atômico: ou grava tudo, ou deixa o anterior intacto. */
    protected abstract void gravar(String conteudo);

    @Override
    public <T> T executar(Supplier<T> operacao) {
        if (emTransacao) {
            return operacao.get();
        }
        emTransacao = true;
        try {
            T resultado = operacao.get();
            gravar(montarConteudo());
            return resultado;
        } catch (RuntimeException erro) {
            carregar();
            throw erro;
        } finally {
            emTransacao = false;
        }
    }

    /** Descarta o que está em memória e lê de novo o último estado gravado. */
    protected final void carregar() {
        motos.clear();
        clientes.clear();
        documentos.clear();
        String conteudo = ler();
        if (conteudo == null || conteudo.isBlank()) {
            return;
        }
        Map<String, Object> raiz = ConversorJson.comoObjeto(Json.ler(conteudo), "raiz");
        for (Object item : ConversorJson.lista(raiz, "motos")) {
            Moto moto = ConversorJson.paraMoto(ConversorJson.comoObjeto(item, "moto"));
            motos.put(moto.getChassi(), moto);
        }
        for (Object item : ConversorJson.lista(raiz, "clientes")) {
            Cliente cliente = ConversorJson.paraCliente(ConversorJson.comoObjeto(item, "cliente"));
            clientes.put(cliente.getDocumento(), cliente);
        }
        for (Object item : ConversorJson.lista(raiz, "documentos")) {
            DocumentoFiscal documento = ConversorJson.paraDocumento(ConversorJson.comoObjeto(item, "documento"),
                    this::motoObrigatoria, this::clienteObrigatorio);
            documentos.put(documento.getNumero(), documento);
        }
    }

    private String montarConteudo() {
        List<Object> listaMotos = new ArrayList<>();
        motos.values().forEach(moto -> listaMotos.add(ConversorJson.deMoto(moto)));
        List<Object> listaClientes = new ArrayList<>();
        clientes.values().forEach(cliente -> listaClientes.add(ConversorJson.deCliente(cliente)));
        List<Object> listaDocumentos = new ArrayList<>();
        documentos.values().forEach(documento -> listaDocumentos.add(ConversorJson.deDocumento(documento)));

        Map<String, Object> raiz = new LinkedHashMap<>();
        raiz.put("versao", VERSAO_FORMATO);
        raiz.put("motos", listaMotos);
        raiz.put("clientes", listaClientes);
        raiz.put("documentos", listaDocumentos);
        return Json.escrever(raiz);
    }

    private Moto motoObrigatoria(String chassi) {
        Moto moto = motos.get(chassi);
        if (moto == null) {
            throw new FalhaDePersistencia("Venda gravada aponta para moto inexistente: " + chassi, null);
        }
        return moto;
    }

    private Cliente clienteObrigatorio(String documento) {
        Cliente cliente = clientes.get(documento);
        if (cliente == null) {
            throw new FalhaDePersistencia("Venda gravada aponta para cliente inexistente: " + documento, null);
        }
        return cliente;
    }

    @Override
    public void salvar(Moto moto) {
        executar(() -> motos.put(moto.getChassi(), moto));
    }

    @Override
    public Optional<Moto> buscarMoto(String chassi) {
        return chassi == null ? Optional.empty() : Optional.ofNullable(motos.get(chassi.trim().toUpperCase()));
    }

    @Override
    public List<Moto> listarMotos() {
        return List.copyOf(motos.values());
    }

    @Override
    public void salvar(Cliente cliente) {
        executar(() -> clientes.put(cliente.getDocumento(), cliente));
    }

    @Override
    public Optional<Cliente> buscarCliente(String documento) {
        return Optional.ofNullable(clientes.get(Cliente.normalizarDocumento(documento)));
    }

    @Override
    public List<Cliente> listarClientes() {
        return List.copyOf(clientes.values());
    }

    @Override
    public void salvar(DocumentoFiscal documento) {
        executar(() -> documentos.put(documento.getNumero(), documento));
    }

    @Override
    public Optional<DocumentoFiscal> buscarDocumento(int numero) {
        return Optional.ofNullable(documentos.get(numero));
    }

    @Override
    public Optional<DocumentoFiscal> buscarPorVenda(String codigoVenda) {
        return documentos.values().stream()
                .filter(documento -> documento.getVenda().getCodigo().equals(codigoVenda))
                .findFirst();
    }

    @Override
    public List<DocumentoFiscal> listarDocumentos() {
        return List.copyOf(documentos.values());
    }
}
