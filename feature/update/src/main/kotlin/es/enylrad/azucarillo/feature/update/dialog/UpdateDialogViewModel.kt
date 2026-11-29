package es.enylrad.azucarillo.feature.update.dialog

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import es.enylrad.azucarillo.core.update.AppUpdates
import es.enylrad.azucarillo.core.update.model.UpdateState
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
internal class UpdateDialogViewModel @Inject constructor(
    private val updates: AppUpdates,
) : ViewModel() {

    val visible: StateFlow<Boolean> = updates.dialogVisible
    val state: StateFlow<UpdateState> = updates.state

    fun onUpdate() = updates.update()
    fun onHide() = updates.hideDialog()
    fun onPostpone() = updates.postpone()
}
