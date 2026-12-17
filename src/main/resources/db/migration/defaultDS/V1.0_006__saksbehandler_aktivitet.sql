CREATE TABLE saksbehandler_aktivitet (
    id bigint NOT NULL CONSTRAINT pk_saksbehandler_aktivitet PRIMARY KEY,
    behandling_id uuid NOT NULL,
    aktivitet_type varchar(50) NOT NULL,
    tidspunkt TIMESTAMP(3) NOT NULL,
    saksbehandler_ident varchar(20),
    beslutter_ident varchar(20),
    behandlende_enhet varchar(10),
    saksbehandler_enhet varchar(10),
    beslutter_enhet varchar(10),
    ytelse varchar(100) NOT NULL,
    behandlingstype varchar(100) NOT NULL,
    kildesystem varchar(100) NOT NULL,
    versjon bigint NOT NULL DEFAULT 0,
    opprettet_av varchar(20) NOT NULL DEFAULT 'VL',
    opprettet_tid TIMESTAMP(3) NOT NULL DEFAULT statement_timestamp(),
    endret_av varchar(20),
    endret_tid TIMESTAMP(3)
);

CREATE INDEX idx_sb_aktivitet_sbh_tid ON saksbehandler_aktivitet (saksbehandler_ident, tidspunkt);
CREATE INDEX idx_sb_aktivitet_besl_tid ON saksbehandler_aktivitet (beslutter_ident, tidspunkt);

COMMENT ON TABLE saksbehandler_aktivitet IS 'Overganger i behandlinger utført av saksbehandler eller beslutter';
COMMENT ON COLUMN saksbehandler_aktivitet.behandling_id IS 'Behandlingens uuid i kildesystemet';
COMMENT ON COLUMN saksbehandler_aktivitet.aktivitet_type IS 'Type overgang';
COMMENT ON COLUMN saksbehandler_aktivitet.tidspunkt IS 'Tidspunkt LOS registrerte overgangen';
COMMENT ON COLUMN saksbehandler_aktivitet.saksbehandler_ident IS 'Ansvarlig saksbehandler på tidspunktet for overgangen';
COMMENT ON COLUMN saksbehandler_aktivitet.beslutter_ident IS 'Ansvarlig beslutter på tidspunktet for overgangen';
COMMENT ON COLUMN saksbehandler_aktivitet.behandlende_enhet IS 'Enheten som behandlet saken';
COMMENT ON COLUMN saksbehandler_aktivitet.saksbehandler_enhet IS 'Enheten saksbehandler tilhører';
COMMENT ON COLUMN saksbehandler_aktivitet.beslutter_enhet IS 'Enheten beslutter tilhører';
COMMENT ON COLUMN saksbehandler_aktivitet.ytelse IS 'Ytelsestype for behandlingen';
COMMENT ON COLUMN saksbehandler_aktivitet.behandlingstype IS 'Behandlingstype';
COMMENT ON COLUMN saksbehandler_aktivitet.kildesystem IS 'Fagsystemet behandlingen kommer fra';
