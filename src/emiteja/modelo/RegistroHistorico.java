package emiteja.modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Uma linha do histórico do documento (RNF03): de qual estado, para qual, quando e por quem. */
public record RegistroHistorico(EstadoDocumento anterior, EstadoDocumento novo, LocalDateTime quando,
                                String responsavel) {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public RegistroHistorico {
        if (novo == null || quando == null || responsavel == null || responsavel.isBlank()) {
            throw new IllegalArgumentException("O histórico precisa do novo estado, da data e do responsável");
        }
    }

    @Override
    public String toString() {
        String de = anterior == null ? "Início" : anterior.toString();
        return quando.format(FORMATO) + "  " + de + " -> " + novo + "  (" + responsavel + ")";
    }
}
