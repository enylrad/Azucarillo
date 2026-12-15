package es.enylrad.azucarillo.feature.history

import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.rotation.data.FingerRepository
import es.enylrad.azucarillo.core.rotation.data.RotationRepository
import es.enylrad.azucarillo.core.rotation.model.Fingertip
import es.enylrad.azucarillo.core.rotation.model.Measurement
import es.enylrad.azucarillo.core.rotation.model.usageByFingertip
import es.enylrad.azucarillo.core.sync.data.SyncRepository
import javax.inject.Inject

@HiltViewModel
internal class MeasurementHistoryViewModel @Inject constructor(
    fingers: FingerRepository,
    rotation: RotationRepository,
    sync: SyncRepository,
) : HistoryViewModel<Measurement, Fingertip>(
    source = HistorySource(
        since = fingers::measurementsSince,
        inMonth = fingers::measurementsIn,
        firstDay = fingers.firstMeasurementDay(),
        usage = ::usageByFingertip,
    ),
    rotation = rotation,
    sync = sync,
)
