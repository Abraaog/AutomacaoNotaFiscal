package emiteja.app;

import emiteja.modelo.Cliente;
import emiteja.modelo.Dinheiro;
import emiteja.modelo.Moto;
import emiteja.modelo.Perfil;
import emiteja.modelo.Usuario;
import emiteja.servico.Loja;

import java.util.List;

/**
 * Dados fictícios da Rota Motos. Entram só quando o arquivo de dados ainda não existe.
 * Para voltar ao estado inicial, basta apagar a pasta dados/ (ou rodar resetar.bat).
 */
public final class DadosDemonstracao {

    public static final Usuario GERENTE = new Usuario("Sandra Melo", "sandra", Perfil.GERENTE);
    public static final Usuario VENDEDOR = new Usuario("Marcos Lima", "marcos", Perfil.VENDEDOR);
    public static final Usuario CONTADOR = new Usuario("Fábio Costa", "fabio", Perfil.CONTADOR);

    public static final String CHASSI_CG160 = "9C2KC1670NR000123";
    public static final String CHASSI_FAZER250 = "9C6RG3150P0004567";
    public static final String CHASSI_CB500 = "9C2PC4000R0007890";
    public static final String CHASSI_BIZ125 = "9C2JC4110RR012345";
    public static final String CHASSI_XRE300 = "9C2ND1110RR054321";

    public static final String CPF_MARIA = "529.982.247-25";
    public static final String CNPJ_AUTOPECAS = "11.222.333/0001-81";
    public static final String CPF_JOAO = "111.444.777-35";

    private DadosDemonstracao() {
    }

    public static List<Usuario> usuarios() {
        return List.of(GERENTE, VENDEDOR, CONTADOR);
    }

    public static void popularSeVazio(Loja loja) {
        if (!loja.listarMotos().isEmpty()) {
            return;
        }
        loja.cadastrarMoto(GERENTE, new Moto(CHASSI_CG160, "Honda", "CG 160 Fan", 160, 2026, "Vermelha",
                Dinheiro.de("15990.00")));
        loja.cadastrarMoto(GERENTE, new Moto(CHASSI_FAZER250, "Yamaha", "Fazer 250", 250, 2026, "Azul",
                Dinheiro.de("22990.00")));
        loja.cadastrarMoto(GERENTE, new Moto(CHASSI_CB500, "Honda", "CB 500F", 471, 2026, "Preta",
                Dinheiro.de("42990.00")));
        loja.cadastrarMoto(GERENTE, new Moto(CHASSI_BIZ125, "Honda", "Biz 125", 125, 2026, "Branca",
                Dinheiro.de("13490.00")));
        loja.cadastrarMoto(GERENTE, new Moto(CHASSI_XRE300, "Honda", "XRE 300 Sahara", 299, 2026, "Cinza",
                Dinheiro.de("28990.00")));

        loja.cadastrarCliente(GERENTE, new Cliente("Maria Souza", CPF_MARIA,
                "Rua das Flores, 100 - Rio Tinto/PB", "maria@email.com"));
        loja.cadastrarCliente(GERENTE, new Cliente("Auto Peças Rio Tinto LTDA", CNPJ_AUTOPECAS,
                "Av. Brasil, 50 - Rio Tinto/PB", "contato@autopecas.com"));
        loja.cadastrarCliente(GERENTE, new Cliente("João Pereira", CPF_JOAO,
                "Rua do Comércio, 7 - Mamanguape/PB", ""));
    }
}
