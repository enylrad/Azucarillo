package es.enylrad.azucarillo.feature.update.common

import androidx.annotation.StringRes
import es.enylrad.azucarillo.core.update.model.UpdateError
import es.enylrad.azucarillo.feature.update.R

/** The message shown to the user for each updater failure. */
@StringRes
internal fun UpdateError.messageRes(): Int = when (this) {
    UpdateError.NO_TOKEN -> R.string.update_error_no_token
    UpdateError.BAD_TOKEN -> R.string.update_error_bad_token
    UpdateError.NOT_FOUND -> R.string.update_error_not_found
    UpdateError.NETWORK -> R.string.update_error_network
    UpdateError.DOWNLOAD -> R.string.update_error_download
    UpdateError.PERMISSION -> R.string.update_error_permission
    UpdateError.SIGNATURE -> R.string.update_error_signature
    UpdateError.INSTALL -> R.string.update_error_install
    UpdateError.CANCELLED -> R.string.update_error_cancelled
}
