package emiteja.repositorio;

import emiteja.modelo.Cliente;

import java.util.List;
import java.util.Optional;

/** Contrato de armazenamento dos clientes, identificados pelo CPF ou CNPJ só com dígitos. */
public interface RepositorioClientes {

    void salvar(Cliente cliente);

    Optional<Cliente> buscarCliente(String documento);

    List<Cliente> listarClientes();
}
