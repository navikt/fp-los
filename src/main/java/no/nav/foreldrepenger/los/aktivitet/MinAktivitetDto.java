package no.nav.foreldrepenger.los.aktivitet;


public record MinAktivitetDto(long ferdigbehandletUtenTotrinn,
                                long ferdigbehandletMedTotrinn,
                                long påVent,
                                long venterPåBeslutter,
                                long returnertFraBeslutter,
                                long besluttet,
                                long returnertSomBeslutter) {
}
