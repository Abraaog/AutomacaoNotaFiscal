package emiteja.repositorio;

import emiteja.modelo.DocumentoFiscal;

import java.util.List;
import java.util.Optional;

/** Contrato de armazenamento dos documentos fiscais (cada um carrega a sua venda). */
public interface RepositorioDocumentos {

    void salvar(DocumentoFiscal documento);

    Optional<DocumentoFiscal> buscarDocumento(int numero);

    Optional<DocumentoFiscal> buscarPorVenda(String codigoVenda);

    List<DocumentoFiscal> listarDocumentos();
}
