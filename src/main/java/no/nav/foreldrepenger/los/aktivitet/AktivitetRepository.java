package no.nav.foreldrepenger.los.aktivitet;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import no.nav.foreldrepenger.los.oppgave.AndreKriterierType;

@ApplicationScoped
public class AktivitetRepository {

    private EntityManager entityManager;

    AktivitetRepository() {
        // CDI
    }

    @Inject
    public AktivitetRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void lagre(SaksbehandlerAktivitet aktivitet) {
        entityManager.persist(aktivitet);
    }

    public Map<AktivitetType, Antall> tell(String ident, LocalDateTime fom, LocalDateTime tom) {
        var rader = entityManager.createQuery("""
                select a.aktivitetType,
                       sum(case when a.saksbehandlerIdent = :ident then 1 else 0 end),
                       sum(case when a.beslutterIdent = :ident then 1 else 0 end)
                from SaksbehandlerAktivitet a
                where (a.saksbehandlerIdent = :ident or a.beslutterIdent = :ident)
                  and a.tidspunkt >= :fom and a.tidspunkt < :tom
                group by a.aktivitetType
                """, Object[].class)
            .setParameter("ident", ident)
            .setParameter("fom", fom)
            .setParameter("tom", tom)
            .getResultList();
        var resultat = new EnumMap<AktivitetType, Antall>(AktivitetType.class);
        rader.forEach(r -> resultat.put((AktivitetType) r[0], new Antall(((Number) r[1]).longValue(), ((Number) r[2]).longValue())));
        return resultat;
    }

    public record Antall(long somSaksbehandler, long somBeslutter) {
        static final Antall INGEN = new Antall(0, 0);
    }

    public long tellVenterPåBeslutter(String ident) {
        return entityManager.createQuery("""
                select count(o) from Oppgave o join o.oppgaveEgenskaper oe
                where o.aktiv = true
                  and oe.andreKriterierType = :tilbeslutter
                  and oe.sisteSaksbehandlerForTotrinn = :ident
                """, Long.class)
            .setParameter("tilbeslutter", AndreKriterierType.TIL_BESLUTTER)
            .setParameter("ident", ident)
            .getSingleResult();
    }
}
