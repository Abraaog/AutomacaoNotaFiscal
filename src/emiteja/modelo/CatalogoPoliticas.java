package emiteja.modelo;

import java.util.List;

/** Lista das políticas de imposto que a gerente pode escolher. Uma nova variante entra aqui. */
public final class CatalogoPoliticas {

    private CatalogoPoliticas() {
    }

    public static List<PoliticaImposto> todas() {
        return List.of(new AliquotaUnica(), new PorCilindrada(), new PorFaixaDePreco());
    }
}
