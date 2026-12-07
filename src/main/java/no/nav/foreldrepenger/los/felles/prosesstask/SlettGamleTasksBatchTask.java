package no.nav.foreldrepenger.los.felles.prosesstask;

import java.time.LocalDateTime;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import no.nav.foreldrepenger.los.hendelse.behandlinghendelse.MottattHendelseRepository;
import no.nav.vedtak.felles.prosesstask.api.ProsessTask;
import no.nav.vedtak.felles.prosesstask.api.ProsessTaskData;
import no.nav.vedtak.felles.prosesstask.api.ProsessTaskHandler;
import no.nav.vedtak.felles.prosesstask.api.ProsessTaskTjeneste;

@Dependent
@ProsessTask(value = "vedlikehold.tasks.slettgamle", cronExpression = "0 30 1 * * *", maxFailedRuns = 1)
public class SlettGamleTasksBatchTask implements ProsessTaskHandler {

    private final ProsessTaskTjeneste prosessTaskTjeneste;
    private final MottattHendelseRepository hendelseRepository;

    @Inject
    public SlettGamleTasksBatchTask(ProsessTaskTjeneste prosessTaskTjeneste, MottattHendelseRepository hendelseRepository) {
        this.prosessTaskTjeneste = prosessTaskTjeneste;
        this.hendelseRepository = hendelseRepository;
    }

    @Override
    public void doTask(ProsessTaskData prosessTaskData) {
        prosessTaskTjeneste.slettFerdigeEldreEnn(LocalDateTime.now().minusWeeks(4));
        hendelseRepository.slettMånedsGamle();
    }
}
