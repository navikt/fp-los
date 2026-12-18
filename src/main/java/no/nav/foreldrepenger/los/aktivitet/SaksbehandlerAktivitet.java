package no.nav.foreldrepenger.los.aktivitet;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotNull;
import no.nav.foreldrepenger.los.domene.typer.Fagsystem;
import no.nav.foreldrepenger.los.felles.BaseEntitet;
import no.nav.foreldrepenger.los.oppgave.BehandlingType;
import no.nav.foreldrepenger.los.oppgave.FagsakYtelseType;

@Entity(name = "SaksbehandlerAktivitet")
@Table(name = "SAKSBEHANDLER_AKTIVITET")
public class SaksbehandlerAktivitet extends BaseEntitet {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_GLOBAL_PK")
    private Long id;

    @NotNull
    @Column(name = "behandling_id", nullable = false, updatable = false)
    private UUID behandlingId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "aktivitet_type", nullable = false, updatable = false)
    private AktivitetType aktivitetType;

    @NotNull
    @Column(name = "tidspunkt", nullable = false, updatable = false)
    private LocalDateTime tidspunkt;

    @Column(name = "saksbehandler_ident", updatable = false)
    private String saksbehandlerIdent;

    @Column(name = "beslutter_ident", updatable = false)
    private String beslutterIdent;

    @Column(name = "behandlende_enhet", updatable = false)
    private String behandlendeEnhet;

    @Column(name = "saksbehandler_enhet", updatable = false)
    private String saksbehandlerEnhet;

    @Column(name = "beslutter_enhet", updatable = false)
    private String beslutterEnhet;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "ytelse", nullable = false, updatable = false)
    private FagsakYtelseType ytelse;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "behandlingstype", nullable = false, updatable = false)
    private BehandlingType behandlingstype;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "kildesystem", nullable = false, updatable = false)
    private Fagsystem kildesystem;

    @Version
    @Column(name = "versjon", nullable = false)
    private long versjon;

    protected SaksbehandlerAktivitet() {
        // Hibernate
    }

    public SaksbehandlerAktivitet(UUID behandlingId, AktivitetType aktivitetType, LocalDateTime tidspunkt,
                                  String saksbehandlerIdent, String beslutterIdent,
                                  String behandlendeEnhet, String saksbehandlerEnhet, String beslutterEnhet,
                                  FagsakYtelseType ytelse, BehandlingType behandlingstype, Fagsystem kildesystem) {
        this.behandlingId = Objects.requireNonNull(behandlingId, "behandlingId");
        this.aktivitetType = Objects.requireNonNull(aktivitetType, "aktivitetType");
        this.tidspunkt = Objects.requireNonNull(tidspunkt, "tidspunkt");
        this.saksbehandlerIdent = saksbehandlerIdent;
        this.beslutterIdent = beslutterIdent;
        this.behandlendeEnhet = behandlendeEnhet;
        this.saksbehandlerEnhet = saksbehandlerEnhet;
        this.beslutterEnhet = beslutterEnhet;
        this.ytelse = Objects.requireNonNull(ytelse, "ytelse");
        this.behandlingstype = Objects.requireNonNull(behandlingstype, "behandlingstype");
        this.kildesystem = Objects.requireNonNull(kildesystem, "kildesystem");
    }

    public UUID getBehandlingId() {
        return behandlingId;
    }

    public AktivitetType getAktivitetType() {
        return aktivitetType;
    }

    public LocalDateTime getTidspunkt() {
        return tidspunkt;
    }

    public String getSaksbehandlerIdent() {
        return saksbehandlerIdent;
    }

    public String getBeslutterIdent() {
        return beslutterIdent;
    }

    public String getBehandlendeEnhet() {
        return behandlendeEnhet;
    }

    public String getSaksbehandlerEnhet() {
        return saksbehandlerEnhet;
    }

    public String getBeslutterEnhet() {
        return beslutterEnhet;
    }

    public FagsakYtelseType getYtelse() {
        return ytelse;
    }

    public BehandlingType getBehandlingstype() {
        return behandlingstype;
    }

    public Fagsystem getKildesystem() {
        return kildesystem;
    }
}
