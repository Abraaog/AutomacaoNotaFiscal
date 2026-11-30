package emiteja.app;

import emiteja.integracao.AutorizadorSimulado.Cenario;
import emiteja.modelo.CatalogoPoliticas;
import emiteja.modelo.Cliente;
import emiteja.modelo.Dinheiro;
import emiteja.modelo.DocumentoFiscal;
import emiteja.modelo.FormaPagamento;
import emiteja.modelo.Moto;
import emiteja.modelo.PoliticaImposto;
import emiteja.modelo.RegistroHistorico;
import emiteja.modelo.Usuario;
import emiteja.persistencia.FalhaDePersistencia;
import emiteja.servico.AcessoNegadoException;
import emiteja.servico.ConfiguracaoSimulador;
import emiteja.servico.Loja;
import emiteja.singleton.PainelDocumentos;

import javax.swing.JOptionPane;
import java.nio.file.Path;
import java.util.List;

/**
 * View e controller em janelas (JOptionPane). Lê o que o usuário escolhe, chama a Loja e mostra o resultado.
 * Não tem regra de negócio nem acesso aos arquivos: tudo passa pela Loja.
 */
public class TelaVenda {

    private static final String TITULO = "EmiteJá (SIMULAÇÃO, sem valor fiscal)";

    private final Loja loja;
    private final ConfiguracaoSimulador simulador;
    private final List<Usuario> usuarios;
    private final Path arquivoDados;
    private Usuario usuarioAtual;

    public TelaVenda(Loja loja, ConfiguracaoSimulador simulador, List<Usuario> usuarios, Path arquivoDados) {
        if (usuarios == null || usuarios.isEmpty()) {
            throw new IllegalArgumentException("Cadastre ao menos um usuário");
        }
        this.loja = loja;
        this.simulador = simulador;
        this.usuarios = List.copyOf(usuarios);
        this.arquivoDados = arquivoDados;
    }

    public void abrir() {
        try {
            usuarioAtual = escolher("Entrar como:", usuarios.toArray(new Usuario[0]));
        } catch (IllegalStateException e) {
            return;
        }
        int opcao;
        do {
            opcao = lerOpcaoDoMenu();
            try {
                executar(opcao);
            } catch (AcessoNegadoException e) {
                mostrarErro("Acesso negado", e.getMessage());
            } catch (IllegalArgumentException | IllegalStateException e) {
                mostrarErro("Operação recusada", e.getMessage());
            } catch (FalhaDePersistencia e) {
                mostrarErro("Falha ao gravar (nada foi alterado)", e.getMessage());
            }
        } while (opcao != 0);
    }

    private int lerOpcaoDoMenu() {
        String valor = JOptionPane.showInputDialog(null, montarMenu(), TITULO, JOptionPane.QUESTION_MESSAGE);
        if (valor == null) {
            return 0;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private String montarMenu() {
        return "Usuário: " + usuarioAtual + "   |   Autorizador: " + simulador.getCenario()
                + "\nImposto: " + loja.getPoliticaAtiva()
                + "\nMotos disponíveis: " + loja.contarMotosDisponiveis()
                + "   |   Dados em: " + arquivoDados
                + "\n\nCONSULTAS"
                + "\n1 - Ver estoque"
                + "\n2 - Ver clientes"
                + "\n3 - Ver documentos"
                + "\n4 - Detalhes e histórico de um documento"
                + "\n\nOPERAÇÕES"
                + "\n5 - Cadastrar moto (Gerente)"
                + "\n6 - Cadastrar cliente"
                + "\n7 - Registrar venda"
                + "\n8 - Pedir de novo a emissão de uma venda (repetição)"
                + "\n9 - Reenviar documento pendente ou rejeitado"
                + "\n10 - Cancelar documento (Gerente)"
                + "\n11 - Configurações: política de imposto e cenário (Gerente)"
                + "\n\n12 - Painel de documentos"
                + "\n13 - Trocar usuário"
                + "\n0 - Sair";
    }

    private void executar(int opcao) {
        switch (opcao) {
            case 1 -> mostrar(listar("Estoque", loja.listarMotos()));
            case 2 -> mostrar(listar("Clientes", loja.listarClientes()));
            case 3 -> mostrar(listar("Documentos", loja.listarDocumentos()));
            case 4 -> mostrarDetalhes(escolherDocumento("Documento:"));
            case 5 -> cadastrarMoto();
            case 6 -> cadastrarCliente();
            case 7 -> registrarVenda();
            case 8 -> repetirEmissao();
            case 9 -> reenviar();
            case 10 -> cancelar();
            case 11 -> configurar();
            case 12 -> mostrar(PainelDocumentos.getInstancia().montarPainel());
            case 13 -> usuarioAtual = escolher("Entrar como:", usuarios.toArray(new Usuario[0]));
            case 0 -> mostrar("Até logo! Os dados ficam gravados em " + arquivoDados);
            default -> mostrarErro("Opção inválida", "Digite um número do menu");
        }
    }

    private void cadastrarMoto() {
        Moto moto = new Moto(lerTexto("Chassi (17 caracteres, sem I, O e Q):"), lerTexto("Marca:"),
                lerTexto("Modelo:"), lerInteiro("Cilindrada (cc):"), lerInteiro("Ano:"), lerTexto("Cor:"),
                Dinheiro.de(lerTexto("Preço (R$), por exemplo 15990,00:")));
        loja.cadastrarMoto(usuarioAtual, moto);
        mostrar("Moto cadastrada:\n" + moto);
    }

    private void cadastrarCliente() {
        Cliente cliente = new Cliente(lerTexto("Nome do cliente:"), lerTexto("CPF ou CNPJ:"),
                lerTexto("Endereço:"), lerTexto("E-mail (pode ficar em branco):"));
        loja.cadastrarCliente(usuarioAtual, cliente);
        mostrar("Cliente cadastrado:\n" + cliente);
    }

    private void registrarVenda() {
        List<Moto> disponiveis = loja.listarMotosDisponiveis();
        if (disponiveis.isEmpty()) {
            throw new IllegalStateException("Não há motos disponíveis no estoque");
        }
        if (loja.listarClientes().isEmpty()) {
            throw new IllegalStateException("Cadastre um cliente antes de vender");
        }
        Moto moto = escolher("Escolha a moto:", disponiveis.toArray(new Moto[0]));
        Cliente cliente = escolher("Escolha o cliente:", loja.listarClientes().toArray(new Cliente[0]));
        FormaPagamento forma = escolher("Forma de pagamento:", FormaPagamento.values());

        PoliticaImposto politica = loja.getPoliticaAtiva();
        String resumo = "Confirmar a venda?\n\n" + moto + "\nCliente: " + cliente + "\nPagamento: " + forma
                + "\nImposto previsto: " + politica.calcular(moto, moto.getPreco()) + " [" + politica + "]";
        if (JOptionPane.showConfirmDialog(null, resumo, TITULO, JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        DocumentoFiscal documento = loja.vender(usuarioAtual, moto.getChassi(), cliente.getDocumento(), forma);
        mostrar(documento.getVenda() + "\n\n" + documento);
    }

    private void repetirEmissao() {
        DocumentoFiscal escolhido = escolherDocumento("Venda cuja emissão será pedida de novo:");
        int chamadasAntes = simulador.getChamadasAoAutorizador();
        DocumentoFiscal devolvido = loja.solicitarEmissao(usuarioAtual, escolhido.getVenda().getCodigo());
        mostrar("Pedido repetido para a venda " + escolhido.getVenda().getCodigo() + ".\n\n"
                + "Documento devolvido: nº " + devolvido.getNumero() + " (o mesmo de antes)\n"
                + "Total de documentos: " + loja.listarDocumentos().size() + "\n"
                + "Chamadas ao autorizador antes: " + chamadasAntes + ", depois: "
                + simulador.getChamadasAoAutorizador() + " (nenhum novo envio)");
    }

    private void reenviar() {
        DocumentoFiscal documento = escolherDocumento("Documento a reenviar:");
        mostrar("Resultado do reenvio:\n" + loja.reenviar(usuarioAtual, documento.getNumero()));
    }

    private void cancelar() {
        DocumentoFiscal documento = escolherDocumento("Documento a cancelar:");
        String justificativa = lerTexto("Justificativa (mínimo de " + DocumentoFiscal.TAMANHO_MINIMO_JUSTIFICATIVA
                + " caracteres):");
        DocumentoFiscal cancelado = loja.cancelar(usuarioAtual, documento.getNumero(), justificativa);
        mostrar("Documento cancelado:\n" + cancelado + "\n\nA moto voltou para o estoque:\n"
                + cancelado.getVenda().getMoto());
    }

    private void configurar() {
        PoliticaImposto politica = escolher("Política de imposto para as próximas vendas:",
                CatalogoPoliticas.todas().toArray(new PoliticaImposto[0]));
        loja.trocarPolitica(usuarioAtual, politica);
        simulador.trocarCenario(usuarioAtual, escolher("Resposta do autorizador simulado:", Cenario.values()));
        mostrar("Configuração salva.\nImposto: " + loja.getPoliticaAtiva() + "\nAutorizador: "
                + simulador.getCenario());
    }

    private void mostrarDetalhes(DocumentoFiscal documento) {
        StringBuilder texto = new StringBuilder(documento.getVenda().toString())
                .append("\n\n").append(documento).append("\n\nHistórico:");
        for (RegistroHistorico registro : documento.getHistorico()) {
            texto.append("\n  ").append(registro);
        }
        mostrar(texto.toString());
    }

    private DocumentoFiscal escolherDocumento(String mensagem) {
        List<DocumentoFiscal> documentos = loja.listarDocumentos();
        if (documentos.isEmpty()) {
            throw new IllegalStateException("Nenhum documento emitido ainda");
        }
        return escolher(mensagem, documentos.toArray(new DocumentoFiscal[0]));
    }

    private static String listar(String titulo, List<?> itens) {
        if (itens.isEmpty()) {
            return titulo + ": nenhum registro.";
        }
        StringBuilder texto = new StringBuilder(titulo + ":\n");
        itens.forEach(item -> texto.append("\n").append(item));
        return texto.toString();
    }

    private static String lerTexto(String mensagem) {
        String valor = JOptionPane.showInputDialog(null, mensagem, TITULO, JOptionPane.QUESTION_MESSAGE);
        if (valor == null) {
            throw new IllegalStateException("Operação cancelada pelo usuário");
        }
        return valor.trim();
    }

    private static int lerInteiro(String mensagem) {
        try {
            return Integer.parseInt(lerTexto(mensagem));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Digite um número inteiro");
        }
    }

    private static <T> T escolher(String mensagem, T[] opcoes) {
        Object escolhido = JOptionPane.showInputDialog(null, mensagem, TITULO,
                JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[0]);
        if (escolhido == null) {
            throw new IllegalStateException("Operação cancelada pelo usuário");
        }
        @SuppressWarnings("unchecked")
        T resultado = (T) escolhido;
        return resultado;
    }

    private static void mostrar(String mensagem) {
        JOptionPane.showMessageDialog(null, mensagem, TITULO, JOptionPane.INFORMATION_MESSAGE);
    }

    private static void mostrarErro(String titulo, String mensagem) {
        JOptionPane.showMessageDialog(null, mensagem, titulo, JOptionPane.ERROR_MESSAGE);
    }
}
