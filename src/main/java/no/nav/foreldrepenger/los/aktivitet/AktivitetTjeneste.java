package no.nav.foreldrepenger.los.aktivitet;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import no.nav.foreldrepenger.los.domene.typer.Fagsystem;
import no.nav.foreldrepenger.los.hendelse.hendelsehåndterer.fpsak.OppgaveUtil;
import no.nav.foreldrepenger.los.oppgave.BehandlingTilstand;
import no.nav.foreldrepenger.los.organisasjon.OrganisasjonRepository;
import no.nav.foreldrepenger.los.organisasjon.Saksbehandler;
import no.nav.vedtak.hendelser.behandling.Aksjonspunktstatus;
import no.nav.vedtak.hendelser.behandling.Aksjonspunkttype;
import no.nav.vedtak.hendelser.behandling.Kildesystem;
import no.nav.vedtak.hendelser.behandling.los.LosBehandlingDto;

/**
 * Registrerer saksbehandleraktivitet. En overgang gir høyst én aktivitet.
 * Ferdig uten totrinn krever utført foreslå vedtak. Henleggelse og automatisk vedtak telles derfor ikke.
 */
@ApplicationScoped
public class AktivitetTjeneste {

    private static final String UKJENT_ENHET = "9999";
    private static final Pattern NAV_IDENT = Pattern.compile("^[A-Z]\\d{6}$");
    // fp-sak: 5015 (totrinn) og 5028 (entrinn) foreslå vedtak. 5003, 5033, 5034 og 5055 er entrinns vurderinger i foreslå vedtak-steget.
    // Når fp-sak ikke oppretter 5015/5028, er bekreftelsen av disse saksbehandlerens vedtaksbeslutning.
    // fptilbake: 5004 foreslå vedtak (5003 er foreldelse der).
    private static final Set<String> FORESLÅ_VEDTAK_FPSAK = Set.of("5015", "5028", "5003", "5033", "5034", "5055");
    private static final Set<String> FORESLÅ_VEDTAK_FPTILBAKE = Set.of("5004");

    private AktivitetRepository aktivitetRepository;
    private OrganisasjonRepository organisasjonRepository;

    AktivitetTjeneste() {
        // CDI
    }

    @Inject
    public AktivitetTjeneste(AktivitetRepository aktivitetRepository, OrganisasjonRepository organisasjonRepository) {
        this.aktivitetRepository = aktivitetRepository;
        this.organisasjonRepository = organisasjonRepository;
    }

    public void registrerOverganger(LosBehandlingDto dto, Fagsystem kildeSystem, Optional<BehandlingTilstand> forrigeTilstand,
                                    BehandlingTilstand nyTilstand, String reservertAv) {
        fraOvergang(forrigeTilstand, nyTilstand, dto, reservertAv).ifPresent(a -> aktivitetRepository.lagre(
            new SaksbehandlerAktivitet(dto.behandlingUuid(), a.type(), LocalDateTime.now(), a.saksbehandlerIdent(), a.beslutterIdent(),
                dto.behandlendeEnhetId(), finnEnhet(a.saksbehandlerIdent()), finnEnhet(a.beslutterIdent()),
                OppgaveUtil.mapYtelse(dto.ytelse()), OppgaveUtil.mapBehandlingstype(dto.behandlingstype()), kildeSystem)));
    }

    static Optional<Aktivitet> fraOvergang(Optional<BehandlingTilstand> forrigeTilstand, BehandlingTilstand nyTilstand,
                                           LosBehandlingDto dto, String reservertAv) {
        if (forrigeTilstand.isEmpty() || nyTilstand == null || forrigeTilstand.get() == nyTilstand) {
            return Optional.empty();
        }
        var saksbehandler = navIdent(dto.ansvarligSaksbehandlerIdent());
        var beslutter = navIdent(dto.ansvarligBeslutterIdent());
        return aktivitetType(forrigeTilstand.get(), nyTilstand, dto)
            .map(type -> switch (type) {
                case GODKJENT_AV_BESLUTTER, RETURNERT -> new Aktivitet(type, saksbehandler, beslutter);
                case VENT_MANUELL -> new Aktivitet(type, saksbehandler != null ? saksbehandler : navIdent(reservertAv), null);
                default -> new Aktivitet(type, saksbehandler, null);
            })
            .filter(a -> a.saksbehandlerIdent() != null || a.beslutterIdent() != null)
            .filter(a -> a.type() != AktivitetType.RETURNERT || erReturFraAnnenBeslutter(a));
    }

    // Uten beslutter er det en tilbakeføring, f.eks. ny inntektsmelding.
    private static boolean erReturFraAnnenBeslutter(Aktivitet aktivitet) {
        return aktivitet.beslutterIdent() != null && !aktivitet.beslutterIdent().equals(aktivitet.saksbehandlerIdent());
    }

    private static Optional<AktivitetType> aktivitetType(BehandlingTilstand forrige, BehandlingTilstand nyTilstand,
                                                         LosBehandlingDto dto) {
        if (nyTilstand == BehandlingTilstand.AVSLUTTET) {
            if (harBeslutterAksjonspunktMedStatus(dto, Aksjonspunktstatus.UTFØRT)) {
                return Optional.of(AktivitetType.GODKJENT_AV_BESLUTTER);
            }
            return !venterPåSystemet(forrige) && harUtførtForeslåVedtak(dto) ? Optional.of(AktivitetType.FERDIG_UTEN_TOTRINN) : Optional.empty();
        }
        if (forrige == BehandlingTilstand.BESLUTTER && harBeslutterAksjonspunktMedStatus(dto, Aksjonspunktstatus.AVBRUTT)) {
            return Optional.of(AktivitetType.RETURNERT);
        }
        if (nyTilstand == BehandlingTilstand.VENT_MANUELL) {
            return Optional.of(AktivitetType.VENT_MANUELL);
        }
        return Optional.empty();
    }

    // Avslutning fra systemvent telles ikke. Det utelater også manuell henleggelse fra systemvent.
    private static boolean venterPåSystemet(BehandlingTilstand tilstand) {
        return tilstand.erPåVent() && tilstand != BehandlingTilstand.VENT_MANUELL;
    }

    private static boolean harBeslutterAksjonspunktMedStatus(LosBehandlingDto dto, Aksjonspunktstatus status) {
        return aksjonspunkter(dto).anyMatch(a -> a.type() == Aksjonspunkttype.BESLUTTER && a.status() == status);
    }

    private static boolean harUtførtForeslåVedtak(LosBehandlingDto dto) {
        var koder = dto.kildesystem() == Kildesystem.FPTILBAKE ? FORESLÅ_VEDTAK_FPTILBAKE : FORESLÅ_VEDTAK_FPSAK;
        return aksjonspunkter(dto).anyMatch(a -> koder.contains(a.definisjon()) && a.status() == Aksjonspunktstatus.UTFØRT);
    }

    private static Stream<LosBehandlingDto.LosAksjonspunktDto> aksjonspunkter(LosBehandlingDto dto) {
        return Optional.ofNullable(dto.aksjonspunkt()).orElseGet(List::of).stream();
    }

    private static String navIdent(String ident) {
        if (ident == null) {
            return null;
        }
        var normalisert = ident.trim().toUpperCase(Locale.ROOT);
        return NAV_IDENT.matcher(normalisert).matches() ? normalisert : null;
    }

    private String finnEnhet(String ident) {
        if (ident == null) {
            return null;
        }
        return organisasjonRepository.hentSaksbehandlerHvisEksisterer(ident)
            .map(Saksbehandler::getAnsattVedEnhet)
            .filter(enhet -> !UKJENT_ENHET.equals(enhet))
            .orElse(null);
    }

    record Aktivitet(AktivitetType type, String saksbehandlerIdent, String beslutterIdent) {
        Aktivitet {
            Objects.requireNonNull(type, "type");
        }
    }
}
