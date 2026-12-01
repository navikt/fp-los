package no.nav.foreldrepenger.los.organisasjon.ansatt;

import java.util.Optional;

import jakarta.enterprise.context.Dependent;
import no.nav.vedtak.felles.integrasjon.ansatt.AbstractAnsattInfoKlient;
import no.nav.vedtak.felles.integrasjon.rest.FpApplication;
import no.nav.vedtak.felles.integrasjon.rest.RestClientConfig;
import no.nav.vedtak.felles.integrasjon.rest.TokenFlow;

@Dependent
@RestClientConfig(tokenConfig = TokenFlow.AZUREAD_CC, application = FpApplication.FPTILGANG)
public class AnsattInfoKlient extends AbstractAnsattInfoKlient {

    public Optional<BrukerProfil> brukerProfil(String ident) {
        var profil = super.hentAnsattInfoForIdent(ident);
        return Optional.ofNullable(profil).map(p -> new BrukerProfil(p.ansattIdent(), p.navn(), p.ansattVedEnhetId()));
    }
}
