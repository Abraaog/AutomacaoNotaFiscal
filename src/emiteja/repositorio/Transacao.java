package emiteja.repositorio;

import java.util.function.Supplier;

/**
 * Tudo ou nada: se a operação terminar, todas as mudanças são gravadas juntas;
 * se der erro em qualquer ponto, nada é gravado e os dados voltam ao último estado salvo.
 */
public interface Transacao {

    <T> T executar(Supplier<T> operacao);
}
