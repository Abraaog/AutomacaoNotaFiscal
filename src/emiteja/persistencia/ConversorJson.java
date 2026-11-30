package emiteja.persistencia;

import emiteja.modelo.Cliente;
import emiteja.modelo.Dinheiro;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.EstadoDocumento;
import emiteja.modelo.FormaPagamento;
import emiteja.modelo.Moto;
import emiteja.modelo.Perfil;
import emiteja.modelo.RegistroHistorico;
import emiteja.modelo.SituacaoMoto;
import emiteja.modelo.SituacaoVenda;
import emiteja.modelo.Usuario;
import emiteja.modelo.Venda;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Converte os objetos do domínio em mapas (que viram JSON) e de volta.
 * Datas em ISO-8601 (2026-11-29T14:30) e dinheiro como texto ("15990.00") para não perder centavos.
 * A venda guarda só o chassi e o documento do cliente: na leitura, a moto e o cliente
 * são ligados aos mesmos objetos das listas de motos e clientes.
 */
final class ConversorJson {

    private ConversorJson() {
    }

    static Map<String, Object> deMoto(Moto moto) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("chassi", moto.getChassi());
        mapa.put("marca", moto.getMarca());
        mapa.put("modelo", moto.getModelo());
        mapa.put("cilindrada", moto.getCilindrada());
        mapa.put("ano", moto.getAno());
        mapa.put("cor", moto.getCor());
        mapa.put("preco", moto.getPreco().valor().toPlainString());
        mapa.put("situacao", moto.getSituacao().name());
        return mapa;
    }

    static Moto paraMoto(Map<String, Object> mapa) {
        return Moto.restaurar(texto(mapa, "chassi"), texto(mapa, "marca"), texto(mapa, "modelo"),
                inteiro(mapa, "cilindrada"), inteiro(mapa, "ano"), texto(mapa, "cor"),
                Dinheiro.de(texto(mapa, "preco")), SituacaoMoto.valueOf(texto(mapa, "situacao")));
    }

    static Map<String, Object> deCliente(Cliente cliente) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("nome", cliente.getNome());
        mapa.put("documento", cliente.getDocumento());
        mapa.put("endereco", cliente.getEndereco());
        mapa.put("email", cliente.getEmail());
        return mapa;
    }

    static Cliente paraCliente(Map<String, Object> mapa) {
        return new Cliente(texto(mapa, "nome"), texto(mapa, "documento"), opcional(mapa, "endereco"),
                opcional(mapa, "email"));
    }

    static Map<String, Object> deDocumento(DocumentoFiscal documento) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("numero", documento.getNumero());
        mapa.put("venda", deVenda(documento.getVenda()));
        mapa.put("imposto", documento.getValorImposto().valor().toPlainString());
        mapa.put("politica", documento.getPoliticaAplicada());
        mapa.put("estado", documento.getEstado().name());
        mapa.put("protocolo", documento.getProtocolo());
        mapa.put("motivoRejeicao", documento.getMotivoRejeicao());
        mapa.put("autorizadoEm", documento.getAutorizadoEm() == null ? null : documento.getAutorizadoEm().toString());
        mapa.put("justificativaCancelamento", documento.getJustificativaCancelamento());
        mapa.put("tentativas", documento.getTentativas());
        List<Object> historico = new ArrayList<>();
        for (RegistroHistorico registro : documento.getHistorico()) {
            Map<String, Object> linha = new LinkedHashMap<>();
            linha.put("de", registro.anterior() == null ? null : registro.anterior().name());
            linha.put("para", registro.novo().name());
            linha.put("quando", registro.quando().toString());
            linha.put("responsavel", registro.responsavel());
            historico.add(linha);
        }
        mapa.put("historico", historico);
        return mapa;
    }

    static DocumentoFiscal paraDocumento(Map<String, Object> mapa, Function<String, Moto> motoPorChassi,
                                         Function<String, Cliente> clientePorDocumento) {
        Venda venda = paraVenda(objeto(mapa, "venda"), motoPorChassi, clientePorDocumento);
        List<RegistroHistorico> historico = new ArrayList<>();
        for (Object item : lista(mapa, "historico")) {
            Map<String, Object> linha = comoObjeto(item, "historico");
            String de = opcional(linha, "de");
            historico.add(new RegistroHistorico(de == null ? null : EstadoDocumento.valueOf(de),
                    EstadoDocumento.valueOf(texto(linha, "para")), LocalDateTime.parse(texto(linha, "quando")),
                    texto(linha, "responsavel")));
        }
        String autorizadoEm = opcional(mapa, "autorizadoEm");
        return DocumentoFiscal.restaurar(inteiro(mapa, "numero"), venda, Dinheiro.de(texto(mapa, "imposto")),
                texto(mapa, "politica"), EstadoDocumento.valueOf(texto(mapa, "estado")), opcional(mapa, "protocolo"),
                opcional(mapa, "motivoRejeicao"), autorizadoEm == null ? null : LocalDateTime.parse(autorizadoEm),
                opcional(mapa, "justificativaCancelamento"), inteiro(mapa, "tentativas"), historico);
    }

    private static Map<String, Object> deVenda(Venda venda) {
        Map<String, Object> vendedor = new LinkedHashMap<>();
        vendedor.put("nome", venda.getVendedor().getNome());
        vendedor.put("login", venda.getVendedor().getLogin());
        vendedor.put("perfil", venda.getVendedor().getPerfil().name());

        Map<String, Object> mapa = new LinkedHashMap<>();
        mapa.put("codigo", venda.getCodigo());
        mapa.put("chassi", venda.getMoto().getChassi());
        mapa.put("cliente", venda.getCliente().getDocumento());
        mapa.put("vendedor", vendedor);
        mapa.put("formaPagamento", venda.getFormaPagamento().name());
        mapa.put("valor", venda.getValor().valor().toPlainString());
        mapa.put("data", venda.getData().toString());
        mapa.put("situacao", venda.getSituacao().name());
        return mapa;
    }

    private static Venda paraVenda(Map<String, Object> mapa, Function<String, Moto> motoPorChassi,
                                   Function<String, Cliente> clientePorDocumento) {
        Map<String, Object> vendedor = objeto(mapa, "vendedor");
        return Venda.restaurar(texto(mapa, "codigo"), motoPorChassi.apply(texto(mapa, "chassi")),
                clientePorDocumento.apply(texto(mapa, "cliente")),
                new Usuario(texto(vendedor, "nome"), texto(vendedor, "login"),
                        Perfil.valueOf(texto(vendedor, "perfil"))),
                FormaPagamento.valueOf(texto(mapa, "formaPagamento")), Dinheiro.de(texto(mapa, "valor")),
                LocalDateTime.parse(texto(mapa, "data")), SituacaoVenda.valueOf(texto(mapa, "situacao")));
    }

    static String texto(Map<String, Object> mapa, String chave) {
        Object valor = mapa.get(chave);
        if (valor == null) {
            throw new FalhaDePersistencia("Campo obrigatório ausente no arquivo: " + chave, null);
        }
        return valor.toString();
    }

    static String opcional(Map<String, Object> mapa, String chave) {
        Object valor = mapa.get(chave);
        return valor == null ? null : valor.toString();
    }

    static int inteiro(Map<String, Object> mapa, String chave) {
        Object valor = mapa.get(chave);
        if (!(valor instanceof Number numero)) {
            throw new FalhaDePersistencia("Campo numérico ausente no arquivo: " + chave, null);
        }
        return numero.intValue();
    }

    static List<Object> lista(Map<String, Object> mapa, String chave) {
        Object valor = mapa.get(chave);
        if (valor == null) {
            return List.of();
        }
        if (!(valor instanceof List<?> itens)) {
            throw new FalhaDePersistencia("Campo deveria ser uma lista: " + chave, null);
        }
        return new ArrayList<>(itens);
    }

    static Map<String, Object> objeto(Map<String, Object> mapa, String chave) {
        return comoObjeto(mapa.get(chave), chave);
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> comoObjeto(Object valor, String nome) {
        if (!(valor instanceof Map<?, ?>)) {
            throw new FalhaDePersistencia("Campo deveria ser um objeto: " + nome, null);
        }
        return (Map<String, Object>) valor;
    }
}
