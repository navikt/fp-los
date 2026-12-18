package no.nav.foreldrepenger.los.oppgavekø;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import no.nav.foreldrepenger.los.hendelse.behandlinghendelse.BehandlingTjeneste;
import no.nav.foreldrepenger.los.oppgave.BehandlingTilstand;
import no.nav.vedtak.felles.prosesstask.api.ProsessTask;
import no.nav.vedtak.felles.prosesstask.api.ProsessTaskData;
import no.nav.vedtak.felles.prosesstask.api.ProsessTaskHandler;

@Dependent
@ProsessTask(value = "vedlikehold.slettutdaterte", cronExpression = "30 15 2 15 * *", maxFailedRuns = 1)
public class SlettUtdaterteTask implements ProsessTaskHandler {

    private static final Logger LOG = LoggerFactory.getLogger(SlettUtdaterteTask.class);

    private static final String FØR = "foer";

    private final EntityManager entityManager;

    @Inject
    public SlettUtdaterteTask(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void doTask(ProsessTaskData prosessTaskData) {
        var før = LocalDate.now().minus(BehandlingTjeneste.BEHOLD_HELE_MÅNEDER).withDayOfMonth(1).atStartOfDay();
        int slettetReservasjonerAntall = slettEldreUtløpteReservasjoner(før);
        LOG.info("LOS vedlikehold: Slettet {} utdaterte reservasjoner", slettetReservasjonerAntall);

        var slettetOppgaverAntall = slettEldreUtløpteOppgaver(før);
        LOG.info("LOS vedlikehold: Slettet {} utdaterte oppgaver", slettetOppgaverAntall);

        var slettetBehandlingerAntall = slettEldreUtløpteBehandlinger(før);
        LOG.info("LOS vedlikehold: Slettet {} utdaterte behandlinger", slettetBehandlingerAntall);

        slettEldreUtløptStatistikk(før);

        var slettetAktiviteterAntall = slettEldreSaksbehandlerAktivitet(før);
        LOG.info("LOS vedlikehold: Slettet {} saksbehandleraktiviteter", slettetAktiviteterAntall);
        entityManager.flush();
    }

    private int slettEldreUtløpteReservasjoner(LocalDateTime før) {
        return entityManager.createQuery("delete from Reservasjon where reservertTil < :foer")
            .setParameter(FØR, før)
            .executeUpdate();
    }

    private int slettEldreUtløpteOppgaver(LocalDateTime før) {
        entityManager.createQuery("delete from Reservasjon where oppgave.id in" +
                " (select id from Oppgave where aktiv = false AND coalesce(endretTidspunkt, opprettetTidspunkt) < :foer)")
            .setParameter(FØR, før)
            .executeUpdate();
        entityManager.createNativeQuery("DELETE FROM oppgave_egenskap WHERE oppgave_id IN (SELECT id FROM oppgave WHERE aktiv = false AND coalesce(endret_tid, opprettet_tid) < :foer)")
            .setParameter(FØR, før)
            .executeUpdate();
        return entityManager.createQuery("delete from Oppgave where aktiv = false AND coalesce(endretTidspunkt, opprettetTidspunkt) < :foer")
            .setParameter(FØR, før)
            .executeUpdate();
    }

    private int slettEldreUtløpteBehandlinger(LocalDateTime før) {
        entityManager.createNativeQuery("DELETE FROM BEHANDLING_EGENSKAP WHERE BEHANDLING_ID IN" +
                " (SELECT id FROM BEHANDLING WHERE BEHANDLING_TILSTAND = 'AVSLUTTET' AND AVSLUTTET < :foer" +
                " AND id NOT IN (SELECT BEHANDLING_ID FROM OPPGAVE))")
            .setParameter(FØR, før)
            .executeUpdate();
        return entityManager.createQuery("delete from Behandling b where b.behandlingTilstand = :avsluttet AND b.avsluttet < :foer" +
                " AND b.id NOT IN (select behandling.id from Oppgave)")
            .setParameter(FØR, før)
            .setParameter("avsluttet", BehandlingTilstand.AVSLUTTET)
            .executeUpdate();
    }

    private int slettEldreSaksbehandlerAktivitet(LocalDateTime før) {
        return entityManager.createQuery("delete from SaksbehandlerAktivitet where tidspunkt < :foer")
            .setParameter(FØR, før)
            .executeUpdate();
    }

    private void slettEldreUtløptStatistikk(LocalDateTime før) {
        var instantms = før.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        entityManager.createQuery("delete from StatistikkEnhetYtelseBehandling where nøkkel.tidsstempel < :instantms")
            .setParameter("instantms", instantms)
            .executeUpdate();
        entityManager.createQuery("delete from StatistikkOppgaveFilter where nøkkel.tidsstempel < :instantms")
            .setParameter("instantms", instantms)
            .executeUpdate();
    }
}
