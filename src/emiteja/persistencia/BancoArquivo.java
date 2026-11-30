package emiteja.persistencia;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Guarda os dados em um arquivo JSON (por padrão dados/emiteja.json).
 *
 * Gravação protegida: o conteúdo novo vai primeiro para um arquivo temporário (.tmp) e só então
 * substitui o arquivo oficial com um "move" atômico. Se o programa cair no meio da escrita,
 * o arquivo oficial continua com a versão anterior inteira.
 */
public class BancoArquivo extends Banco {

    private final Path arquivo;

    public BancoArquivo(Path arquivo) {
        if (arquivo == null) {
            throw new IllegalArgumentException("Informe o caminho do arquivo de dados");
        }
        this.arquivo = arquivo.toAbsolutePath();
        carregar();
    }

    public Path getArquivo() {
        return arquivo;
    }

    @Override
    protected String ler() {
        if (!Files.exists(arquivo)) {
            return null;
        }
        try {
            return Files.readString(arquivo, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FalhaDePersistencia("Não foi possível ler " + arquivo, e);
        }
    }

    @Override
    protected void gravar(String conteudo) {
        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        try {
            Files.createDirectories(arquivo.getParent());
            Files.writeString(temporario, conteudo, StandardCharsets.UTF_8);
            try {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new FalhaDePersistencia("Não foi possível gravar " + arquivo, e);
        }
    }
}
