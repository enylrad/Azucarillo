package es.enylrad.azucarillo.feature.history

import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Injection
import es.enylrad.azucarillo.core.rotation.model.Site
import es.enylrad.azucarillo.core.rotation.model.usageBySite
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import javax.inject.Inject

@HiltViewModel
internal class ControlViewModel @Inject constructor(
    repository: RotationRepository,
    sync: SyncRepository,
) : HistoryViewModel<Injection, Site>(
    source = HistorySource(
        since = repository::injectionsSince,
        inMonth = repository::injectionsIn,
        firstDay = repository.firstInjectionDay(),
        usage = ::usageBySite,
    ),
    rotation = repository,
    sync = sync,
)
