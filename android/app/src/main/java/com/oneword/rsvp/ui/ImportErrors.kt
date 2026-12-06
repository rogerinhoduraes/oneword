package com.oneword.rsvp.ui

import android.content.Context
import com.oneword.rsvp.R
import com.oneword.rsvp.importer.ImportException.Reason

fun Context.importErrorMessage(reason: Reason): String = getString(
    when (reason) {
        Reason.INVALID_URL -> R.string.error_invalid_url
        Reason.NETWORK -> R.string.error_network
        Reason.NO_TEXT -> R.string.error_no_text
        Reason.UNSUPPORTED -> R.string.error_unsupported
        Reason.TOO_LARGE -> R.string.error_too_large
        Reason.ENCRYPTED -> R.string.error_encrypted
        Reason.CORRUPT -> R.string.error_corrupt
    }
)
