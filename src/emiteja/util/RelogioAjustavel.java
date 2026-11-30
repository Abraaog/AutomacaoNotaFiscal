package emiteja.util;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Relógio que só anda quando mandamos. Permite testar o prazo de 24 horas (RN08)
 * sem esperar um dia e deixa a demonstração reproduzível.
 */
public class RelogioAjustavel extends Clock {

    private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");

    private Instant agora;

    public RelogioAjustavel(LocalDateTime inicio) {
        this.agora = inicio.atZone(FUSO).toInstant();
    }

    public void avancar(Duration tempo) {
        agora = agora.plus(tempo);
    }

    @Override
    public ZoneId getZone() {
        return FUSO;
    }

    @Override
    public Clock withZone(ZoneId zona) {
        throw new UnsupportedOperationException("O relógio ajustável usa sempre o fuso de Fortaleza");
    }

    @Override
    public Instant instant() {
        return agora;
    }
}
