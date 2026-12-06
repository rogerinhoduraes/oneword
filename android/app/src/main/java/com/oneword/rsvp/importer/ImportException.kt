package com.oneword.rsvp.importer

/** Falha de importação com motivo que a tela traduz para o usuário. */
class ImportException(val reason: Reason, cause: Throwable? = null) : Exception(reason.name, cause) {
    enum class Reason { INVALID_URL, NETWORK, NO_TEXT, UNSUPPORTED, TOO_LARGE, ENCRYPTED, CORRUPT }
}
