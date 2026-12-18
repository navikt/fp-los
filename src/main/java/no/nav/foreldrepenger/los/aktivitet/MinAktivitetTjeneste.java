package no.nav.foreldrepenger.los.aktivitet;

import java.time.LocalDate;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import no.nav.foreldrepenger.los.felles.util.BrukerIdent;

@ApplicationScoped
public class MinAktivitetTjeneste {

    private AktivitetRepository aktivitetRepository;

    MinAktivitetTjeneste() {
        // CDI
    }

    @Inject
    public MinAktivitetTjeneste(AktivitetRepository aktivitetRepository) {
        this.aktivitetRepository = aktivitetRepository;
    }

    public MinAktivitetDto hentForInnloggetBruker() {
        return hentFor(BrukerIdent.brukerIdent(), LocalDate.now());
    }

    MinAktivitetDto hentFor(String ident, LocalDate dag) {
        var antall = aktivitetRepository.tell(ident, dag.atStartOfDay(), dag.plusDays(1).atStartOfDay());
        long transientVenterPåBeslutter = aktivitetRepository.tellVenterPåBeslutter(ident);
        return new MinAktivitetDto(
            antall.getOrDefault(AktivitetType.FERDIG_UTEN_TOTRINN, AktivitetRepository.Antall.INGEN).somSaksbehandler(),
            antall.getOrDefault(AktivitetType.GODKJENT_AV_BESLUTTER, AktivitetRepository.Antall.INGEN).somSaksbehandler(),
            antall.getOrDefault(AktivitetType.VENT_MANUELL, AktivitetRepository.Antall.INGEN).somSaksbehandler(),
            transientVenterPåBeslutter,
            antall.getOrDefault(AktivitetType.RETURNERT, AktivitetRepository.Antall.INGEN).somSaksbehandler(),
            antall.getOrDefault(AktivitetType.GODKJENT_AV_BESLUTTER, AktivitetRepository.Antall.INGEN).somBeslutter(),
            antall.getOrDefault(AktivitetType.RETURNERT, AktivitetRepository.Antall.INGEN).somBeslutter());
    }
}
