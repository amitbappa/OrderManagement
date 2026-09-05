package com.thinking.orderapplication.ui.notifications

internal fun shouldOfferNotificationPermission(sdkInt: Int, granted: Boolean, requestedThisVisit: Boolean): Boolean =
    sdkInt >= 33 && !granted && !requestedThisVisit
