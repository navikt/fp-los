package no.nav.foreldrepenger.los.aktivitet;

import static no.nav.foreldrepenger.los.organisasjon.Avdeling.AVDELING_DRAMMEN_ENHET;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import jakarta.persistence.EntityManager;
import no.nav.foreldrepenger.los.DBTestUtil;
import no.nav.foreldrepenger.los.JpaExtension;
import no.nav.foreldrepenger.los.domene.typer.Fagsystem;
import no.nav.foreldrepenger.los.oppgave.AndreKriterierType;
import no.nav.foreldrepenger.los.oppgave.Behandling;
import no.nav.foreldrepenger.los.oppgave.BehandlingTilstand;
import no.nav.foreldrepenger.los.oppgave.BehandlingType;
import no.nav.foreldrepenger.los.oppgave.FagsakYtelseType;
import no.nav.foreldrepenger.los.oppgave.Oppgave;
import no.nav.foreldrepenger.los.oppgave.OppgaveRepository;

@ExtendWith(JpaExtension.class)
class AktivitetRepositoryTest {

    private static final String SAKSBEHANDLER = "Z111111";
    private static final String BESLUTTER = "Z222222";
    private static final LocalDate I_DAG = LocalDate.of(2026, 3, 10);

    private EntityManager entityManager;
    private AktivitetRepository aktivitetRepository;
    private MinAktivitetTjeneste minAktivitetTjeneste;

    @BeforeEach
    void setUp(EntityManager entityManager) {
        this.entityManager = entityManager;
        this.aktivitetRepository = new AktivitetRepository(entityManager);
        this.minAktivitetTjeneste = new MinAktivitetTjeneste(aktivitetRepository);
    }

    @Test
    void teller_dagens_aktiviteter_per_rolle() {
        lagre(AktivitetType.FERDIG_UTEN_TOTRINN, I_DAG.atTime(8, 0), SAKSBEHANDLER, null);
        lagre(AktivitetType.FERDIG_UTEN_TOTRINN, I_DAG.atTime(15, 30), SAKSBEHANDLER, null);
        lagre(AktivitetType.GODKJENT_AV_BESLUTTER, I_DAG.atTime(9, 0), SAKSBEHANDLER, BESLUTTER);
        lagre(AktivitetType.RETURNERT, I_DAG.atTime(10, 0), SAKSBEHANDLER, BESLUTTER);
        lagre(AktivitetType.RETURNERT, I_DAG.atTime(11, 0), SAKSBEHANDLER, BESLUTTER);
        lagre(AktivitetType.VENT_MANUELL, I_DAG.atTime(12, 0), SAKSBEHANDLER, null);
        // Utenfor dagen
        lagre(AktivitetType.FERDIG_UTEN_TOTRINN, I_DAG.minusDays(1).atTime(23, 59), SAKSBEHANDLER, null);
        lagre(AktivitetType.FERDIG_UTEN_TOTRINN, I_DAG.plusDays(1).atStartOfDay(), SAKSBEHANDLER, null);

        var saksbehandler = minAktivitetTjeneste.hentFor(SAKSBEHANDLER, I_DAG);
        assertThat(saksbehandler).isEqualTo(new MinAktivitetDto(2, 1, 1, 0, 2, 0, 0));

        var beslutter = minAktivitetTjeneste.hentFor(BESLUTTER, I_DAG);
        assertThat(beslutter).isEqualTo(new MinAktivitetDto(0, 0, 0, 0, 0, 1, 2));
    }

    @Test
    void venter_på_beslutter_teller_bare_aktive_oppgaver_der_identen_sendte_til_totrinn() {
        DBTestUtil.avdelingDrammen(entityManager);
        var oppgaveRepository = new OppgaveRepository(entityManager);
        lagreOppgave(oppgaveRepository, SAKSBEHANDLER, true);
        lagreOppgave(oppgaveRepository, SAKSBEHANDLER, false);
        lagreOppgave(oppgaveRepository, "Z333333", true);
        entityManager.flush();

        assertThat(aktivitetRepository.tellVenterPåBeslutter(SAKSBEHANDLER)).isEqualTo(1);
    }

    private void lagreOppgave(OppgaveRepository oppgaveRepository, String sendtAv, boolean aktiv) {
        var id = UUID.randomUUID();
        oppgaveRepository.lagreBehandling(
            Behandling.builder(Optional.empty()).dummyBehandling(AVDELING_DRAMMEN_ENHET, BehandlingTilstand.BESLUTTER).medId(id));
        var oppgave = Oppgave.builder().dummyOppgave(AVDELING_DRAMMEN_ENHET, oppgaveRepository.hentBehandling(id))
            .medKriterier(Set.of(AndreKriterierType.TIL_BESLUTTER), sendtAv)
            .medAktiv(aktiv)
            .build();
        entityManager.persist(oppgave);
    }

    private void lagre(AktivitetType type, LocalDateTime tidspunkt, String saksbehandler, String beslutter) {
        aktivitetRepository.lagre(new SaksbehandlerAktivitet(UUID.randomUUID(), type, tidspunkt, saksbehandler, beslutter,
            AVDELING_DRAMMEN_ENHET, null, null, FagsakYtelseType.FORELDREPENGER, BehandlingType.FØRSTEGANGSSØKNAD, Fagsystem.FPSAK));
        entityManager.flush();
    }
}
