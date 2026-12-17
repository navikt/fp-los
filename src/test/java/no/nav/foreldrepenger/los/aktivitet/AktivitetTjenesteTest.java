package no.nav.foreldrepenger.los.aktivitet;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import no.nav.foreldrepenger.los.oppgave.BehandlingTilstand;
import no.nav.vedtak.hendelser.behandling.Aksjonspunktstatus;
import no.nav.vedtak.hendelser.behandling.Aksjonspunkttype;
import no.nav.vedtak.hendelser.behandling.AktørId;
import no.nav.vedtak.hendelser.behandling.Behandlingsstatus;
import no.nav.vedtak.hendelser.behandling.Behandlingstype;
import no.nav.vedtak.hendelser.behandling.Kildesystem;
import no.nav.vedtak.hendelser.behandling.Ytelse;
import no.nav.vedtak.hendelser.behandling.los.LosBehandlingDto;
import no.nav.vedtak.hendelser.behandling.los.LosBehandlingDto.LosAksjonspunktDto;

class AktivitetTjenesteTest {

    private static final String SAKSBEHANDLER = "Z111111";
    private static final String BESLUTTER = "Z222222";
    private static final LosAksjonspunktDto UTFØRT_5016 = new LosAksjonspunktDto("5016", Aksjonspunkttype.BESLUTTER, Aksjonspunktstatus.UTFØRT, null);
    private static final LosAksjonspunktDto AVBRUTT_5016 = new LosAksjonspunktDto("5016", Aksjonspunkttype.BESLUTTER, Aksjonspunktstatus.AVBRUTT, null);
    private static final LosAksjonspunktDto UTFØRT_5015 = new LosAksjonspunktDto("5015", Aksjonspunkttype.AKSJONSPUNKT, Aksjonspunktstatus.UTFØRT, null);
    private static final LosAksjonspunktDto OPPRETTET_7001 = new LosAksjonspunktDto("7001", Aksjonspunkttype.VENT, Aksjonspunktstatus.OPPRETTET, null);

    @Test
    void beslutter_til_avsluttet_gir_godkjent_med_begge_identer() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.BESLUTTER), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, BESLUTTER, UTFØRT_5016), null);
        assertThat(resultat).contains(new AktivitetTjeneste.Aktivitet(AktivitetType.GODKJENT_AV_BESLUTTER, SAKSBEHANDLER, BESLUTTER));
    }

    @Test
    void utført_beslutter_ap_gir_godkjent_selv_om_beslutter_tilstand_ble_hoppet_over() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, BESLUTTER, UTFØRT_5015, UTFØRT_5016), null);
        assertThat(resultat).map(AktivitetTjeneste.Aktivitet::type).contains(AktivitetType.GODKJENT_AV_BESLUTTER);
    }

    @Test
    void aksjonspunkt_til_avsluttet_uten_beslutter_gir_ferdig_uten_totrinn() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.AVSLUTTET,
            dto("z111111", null, UTFØRT_5015), null);
        assertThat(resultat).contains(new AktivitetTjeneste.Aktivitet(AktivitetType.FERDIG_UTEN_TOTRINN, SAKSBEHANDLER, null));
    }

    @Test
    void avslutning_fra_systemvent_gir_ingen_aktivitet() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.VENT_SØKNAD), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, null, UTFØRT_5015), null);
        assertThat(resultat).isEmpty();
    }

    @Test
    void avslutning_fra_vent_manuell_gir_ferdig_uten_totrinn() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.VENT_MANUELL), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, null, UTFØRT_5015), null);
        assertThat(resultat).contains(new AktivitetTjeneste.Aktivitet(AktivitetType.FERDIG_UTEN_TOTRINN, SAKSBEHANDLER, null));
    }

    @Test
    void foreslå_vedtak_manuelt_og_tilbakekreving_gir_ferdig_uten_totrinn() {
        var manuelt = new LosAksjonspunktDto("5028", Aksjonspunkttype.AKSJONSPUNKT, Aksjonspunktstatus.UTFØRT, null);
        var tilbakekreving = new LosAksjonspunktDto("5004", Aksjonspunkttype.AKSJONSPUNKT, Aksjonspunktstatus.UTFØRT, null);
        assertThat(AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, null, manuelt), null)).map(AktivitetTjeneste.Aktivitet::type).contains(AktivitetType.FERDIG_UTEN_TOTRINN);
        assertThat(AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.AVSLUTTET,
            dto(Kildesystem.FPTILBAKE, Behandlingsstatus.AVSLUTTET, SAKSBEHANDLER, null, tilbakekreving), null))
            .map(AktivitetTjeneste.Aktivitet::type).contains(AktivitetType.FERDIG_UTEN_TOTRINN);
    }

    @Test
    void foreldelse_i_tilbakekreving_er_ikke_foreslå_vedtak() {
        var foreldelse = new LosAksjonspunktDto("5003", Aksjonspunkttype.AKSJONSPUNKT, Aksjonspunktstatus.UTFØRT, null);
        assertThat(AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.AVSLUTTET,
            dto(Kildesystem.FPTILBAKE, Behandlingsstatus.AVSLUTTET, SAKSBEHANDLER, null, foreldelse), null)).isEmpty();
    }

    @Test
    void vurdering_før_vedtak_uten_foreslå_vedtak_gir_ferdig_uten_totrinn() {
        // Uten andre utførte aksjonspunkt oppretter ikke fp-sak 5028, og bekreftelse av 5033 fører rett til vedtak
        var annenYtelse = new LosAksjonspunktDto("5033", Aksjonspunkttype.AKSJONSPUNKT, Aksjonspunktstatus.UTFØRT, null);
        assertThat(AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, null, annenYtelse), null)).map(AktivitetTjeneste.Aktivitet::type).contains(AktivitetType.FERDIG_UTEN_TOTRINN);
    }

    @Test
    void henleggelse_eller_automatisk_vedtak_uten_utført_foreslå_vedtak_gir_ingen_aktivitet() {
        // Henleggelse setter åpne aksjonspunkter til avbrutt
        var avbrutt5015 = new LosAksjonspunktDto("5015", Aksjonspunkttype.AKSJONSPUNKT, Aksjonspunktstatus.AVBRUTT, null);
        var utførtAnnet = new LosAksjonspunktDto("5058", Aksjonspunkttype.AKSJONSPUNKT, Aksjonspunktstatus.UTFØRT, null);
        assertThat(AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, null, utførtAnnet, avbrutt5015), null)).isEmpty();
        assertThat(AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.VENT_MANUELL), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, null), null)).isEmpty();
    }

    @Test
    void beslutter_til_aksjonspunkt_med_avbrutt_beslutter_ap_gir_returnert() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.BESLUTTER), BehandlingTilstand.AKSJONSPUNKT, dto(SAKSBEHANDLER, BESLUTTER, AVBRUTT_5016), null);
        assertThat(resultat).contains(new AktivitetTjeneste.Aktivitet(AktivitetType.RETURNERT, SAKSBEHANDLER, BESLUTTER));
    }

    @Test
    void godkjent_under_iverksetting_gir_ingen_retur() {
        // Etter godkjenning er ingen aksjonspunkt åpne mens vedtaket iverksettes, så LOS utleder INGEN
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.BESLUTTER), BehandlingTilstand.INGEN,
            dto(SAKSBEHANDLER, BESLUTTER, UTFØRT_5015, UTFØRT_5016), null);
        assertThat(resultat).isEmpty();
    }

    @Test
    void tilbakeføring_fra_beslutter_uten_beslutter_ident_gir_ingen_retur() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.BESLUTTER), BehandlingTilstand.AKSJONSPUNKT, dto(SAKSBEHANDLER, null, AVBRUTT_5016), null);
        assertThat(resultat).isEmpty();
    }

    @Test
    void retur_der_beslutter_er_saksbehandleren_selv_gir_ingen_retur() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.BESLUTTER), BehandlingTilstand.AKSJONSPUNKT, dto(SAKSBEHANDLER, SAKSBEHANDLER, AVBRUTT_5016), null);
        assertThat(resultat).isEmpty();
    }

    @Test
    void retur_sammenligner_normaliserte_identer_og_ignorerer_systemident() {
        var normalisertLik = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.BESLUTTER), BehandlingTilstand.AKSJONSPUNKT, dto(SAKSBEHANDLER.toLowerCase(), " " + SAKSBEHANDLER + " ", AVBRUTT_5016), null);
        var systemident = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.BESLUTTER), BehandlingTilstand.AKSJONSPUNKT, dto(SAKSBEHANDLER, "VL", AVBRUTT_5016), null);
        assertThat(normalisertLik).isEmpty();
        assertThat(systemident).isEmpty();
    }

    @Test
    void ny_hendelse_mens_behandlingen_allerede_er_i_retur_gir_ingen_ny_retur() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.AKSJONSPUNKT, dto(SAKSBEHANDLER, BESLUTTER, AVBRUTT_5016), null);
        assertThat(resultat).isEmpty();
    }

    @Test
    void saksbehandler_setter_på_vent_registreres_på_reservasjonen() {
        // fp-sak og fptilbake nullstiller ansvarlig saksbehandler når behandlingen settes på vent
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AKSJONSPUNKT), BehandlingTilstand.VENT_MANUELL,
            påVentDto(null, null, UTFØRT_5015, OPPRETTET_7001), SAKSBEHANDLER);
        assertThat(resultat).contains(new AktivitetTjeneste.Aktivitet(AktivitetType.VENT_MANUELL, SAKSBEHANDLER, null));
    }

    @Test
    void retur_rett_på_vent_telles_bare_for_beslutter() {
        // BESLUTTER -> VENT_MANUELL: saksbehandler satte på vent før LOS hentet behandlingen etter returen.
        // Ansvarlig saksbehandler er nullstilt, og oppgaven er fortsatt reservert på beslutter.
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.BESLUTTER), BehandlingTilstand.VENT_MANUELL, påVentDto(null, BESLUTTER, AVBRUTT_5016, OPPRETTET_7001), BESLUTTER);
        assertThat(resultat).contains(new AktivitetTjeneste.Aktivitet(AktivitetType.RETURNERT, null, BESLUTTER));
    }

    @Test
    void første_hendelse_for_behandling_gir_ingen_aktivitet() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.empty(), BehandlingTilstand.AVSLUTTET, dto(SAKSBEHANDLER, null), null);
        assertThat(resultat).isEmpty();
    }

    @Test
    void allerede_avsluttet_gir_ingen_ny_aktivitet() {
        var resultat = AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.AVSLUTTET), BehandlingTilstand.AVSLUTTET,
            dto(SAKSBEHANDLER, BESLUTTER, UTFØRT_5016), null);
        assertThat(resultat).isEmpty();
    }

    @Test
    void manglende_ident_eller_systemident_gir_ingen_aktivitet() {
        assertThat(AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.INGEN), BehandlingTilstand.AVSLUTTET, dto(null, null), null))
            .isEmpty();
        assertThat(AktivitetTjeneste.fraOvergang(Optional.of(BehandlingTilstand.INGEN), BehandlingTilstand.AVSLUTTET, dto("VL", null), null))
            .isEmpty();
    }

    private static LosBehandlingDto dto(String saksbehandler, String beslutter, LosAksjonspunktDto... aksjonspunkt) {
        return dto(Behandlingsstatus.AVSLUTTET, saksbehandler, beslutter, aksjonspunkt);
    }

    private static LosBehandlingDto påVentDto(String saksbehandler, String beslutter, LosAksjonspunktDto... aksjonspunkt) {
        return dto(Behandlingsstatus.UTREDES, saksbehandler, beslutter, aksjonspunkt);
    }

    private static LosBehandlingDto dto(Behandlingsstatus status, String saksbehandler, String beslutter, LosAksjonspunktDto... aksjonspunkt) {
        return dto(Kildesystem.FPSAK, status, saksbehandler, beslutter, aksjonspunkt);
    }

    private static LosBehandlingDto dto(Kildesystem kilde, Behandlingsstatus status, String saksbehandler, String beslutter,
                                        LosAksjonspunktDto... aksjonspunkt) {
        return new LosBehandlingDto(UUID.randomUUID(), kilde, "42", Ytelse.FORELDREPENGER, new AktørId("1234567890123"),
            Behandlingstype.FØRSTEGANGS, status, LocalDateTime.now(), null, "4867",
            LocalDate.now(), saksbehandler, List.of(aksjonspunkt), List.of(), false, false, List.of(), null, List.of(), null, beslutter);
    }
}
