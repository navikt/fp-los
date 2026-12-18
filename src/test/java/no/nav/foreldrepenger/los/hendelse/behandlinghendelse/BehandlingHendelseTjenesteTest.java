package no.nav.foreldrepenger.los.hendelse.behandlinghendelse;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.los.aktivitet.AktivitetTjeneste;
import no.nav.foreldrepenger.los.beskyttelsesbehov.Beskyttelsesbehov;
import no.nav.foreldrepenger.los.domene.typer.Fagsystem;
import no.nav.foreldrepenger.los.oppgave.Behandling;
import no.nav.foreldrepenger.los.oppgave.BehandlingTilstand;
import no.nav.foreldrepenger.los.oppgave.OppgaveRepository;
import no.nav.foreldrepenger.los.reservasjon.ReservasjonRepository;
import no.nav.vedtak.hendelser.behandling.Aksjonspunktstatus;
import no.nav.vedtak.hendelser.behandling.Aksjonspunkttype;
import no.nav.vedtak.hendelser.behandling.AktørId;
import no.nav.vedtak.hendelser.behandling.Behandlingsstatus;
import no.nav.vedtak.hendelser.behandling.Behandlingstype;
import no.nav.vedtak.hendelser.behandling.Kildesystem;
import no.nav.vedtak.hendelser.behandling.Ytelse;
import no.nav.foreldrepenger.los.oppgave.Oppgave;
import no.nav.foreldrepenger.los.reservasjon.Reservasjon;
import no.nav.foreldrepenger.los.domene.typer.BehandlingId;
import no.nav.vedtak.hendelser.behandling.los.LosBehandlingDto;
import no.nav.vedtak.hendelser.behandling.los.LosBehandlingDto.LosAksjonspunktDto;
import no.nav.vedtak.hendelser.behandling.los.LosFagsakEgenskaperDto;

class BehandlingHendelseTjenesteTest {

    @Test
    void registrerer_aktivitet_med_lagret_tilstand_og_reservasjon_før_behandlingen_lagres() {
        var behandlingTjeneste = mock(BehandlingTjeneste.class);
        var oppgaveRepository = mock(OppgaveRepository.class);
        var aktivitetTjeneste = mock(AktivitetTjeneste.class);
        var tjeneste = new BehandlingHendelseTjeneste(behandlingTjeneste, oppgaveRepository, mock(ReservasjonRepository.class),
            mock(Beskyttelsesbehov.class), aktivitetTjeneste);

        var eksisterende = mock(Behandling.class);
        when(eksisterende.getBehandlingTilstand()).thenReturn(BehandlingTilstand.BESLUTTER);
        var dto = avsluttetDto();
        when(oppgaveRepository.finnBehandling(dto.behandlingUuid())).thenReturn(Optional.of(eksisterende));
        var oppgave = mock(Oppgave.class);
        when(oppgave.getId()).thenReturn(1L);
        when(oppgaveRepository.hentAktivOppgave(new BehandlingId(dto.behandlingUuid()))).thenReturn(Optional.of(oppgave));
        var reservasjon = mock(Reservasjon.class);
        when(reservasjon.erAktiv()).thenReturn(true);
        when(reservasjon.getReservertAv()).thenReturn("Z111111");
        when(oppgaveRepository.hentReservasjon(1L)).thenReturn(Optional.of(reservasjon));

        tjeneste.lagreBehandlingOppdaterOppgaver(dto, new LosFagsakEgenskaperDto(List.of()), Fagsystem.FPSAK);

        var rekkefølge = inOrder(aktivitetTjeneste, behandlingTjeneste);
        rekkefølge.verify(aktivitetTjeneste).registrerOverganger(eq(dto), eq(Fagsystem.FPSAK), eq(Optional.of(BehandlingTilstand.BESLUTTER)),
            eq(BehandlingTilstand.AVSLUTTET), eq("Z111111"));
        rekkefølge.verify(behandlingTjeneste).lagreBehandling(eq(dto), eq(Fagsystem.FPSAK), any(), anySet());
    }

    private static LosBehandlingDto avsluttetDto() {
        var utført5016 = new LosAksjonspunktDto("5016", Aksjonspunkttype.BESLUTTER, Aksjonspunktstatus.UTFØRT, null);
        return new LosBehandlingDto(UUID.randomUUID(), Kildesystem.FPSAK, "42", Ytelse.FORELDREPENGER, new AktørId("1234567890123"),
            Behandlingstype.FØRSTEGANGS, Behandlingsstatus.AVSLUTTET, java.time.LocalDateTime.now(), java.time.LocalDateTime.now(), "4867",
            null, "Z111111", List.of(utført5016), List.of(), false, false, List.of(), null, List.of(), null, null);
    }
}
