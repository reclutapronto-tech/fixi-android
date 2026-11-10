package com.techfix.app.fixi

/** Returns an unresolved `{parameter}` path token, if one remains. */
internal fun findUnresolvedParityPathParameter(path: String): String? =
    Regex("""\{[^}]+\}""").find(path)?.value
