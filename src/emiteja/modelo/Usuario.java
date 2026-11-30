package emiteja.modelo;

public class Usuario extends Pessoa {

    private final String login;
    private final Perfil perfil;

    public Usuario(String nome, String login, Perfil perfil) {
        super(nome);
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Informe o login do usuário");
        }
        if (perfil == null) {
            throw new IllegalArgumentException("Informe o perfil do usuário");
        }
        this.login = login.trim();
        this.perfil = perfil;
    }

    @Override
    public String getIdentificacao() {
        return perfil + " (" + login + ")";
    }

    public String getLogin() {
        return login;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public boolean pode(Permissao permissao) {
        return perfil.pode(permissao);
    }
}
