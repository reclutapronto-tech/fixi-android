package com.techfix.app.fixi

/** Only an explicit authentication rejection proves that a persisted refresh session is invalid. */
internal fun shouldClearRefreshSession(httpStatus: Int): Boolean = httpStatus == 401

/** Prevents an older request result from repopulating state after the active workshop changes. */
internal data class ShopRequestEpoch(val value: Long)

internal fun ShopRequestEpoch.isCurrent(current: ShopRequestEpoch): Boolean = value == current.value
