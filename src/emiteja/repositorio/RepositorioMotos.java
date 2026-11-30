package emiteja.repositorio;

import emiteja.modelo.Moto;

import java.util.List;
import java.util.Optional;

/** Contrato de armazenamento das motos. Não diz onde nem como os dados são gravados. */
public interface RepositorioMotos {

    void salvar(Moto moto);

    Optional<Moto> buscarMoto(String chassi);

    List<Moto> listarMotos();
}
