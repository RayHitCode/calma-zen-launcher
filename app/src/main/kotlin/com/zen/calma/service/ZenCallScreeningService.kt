package com.zen.calma.service

import android.telecom.Call
import android.telecom.CallScreeningService
import com.zen.calma.data.ContactsLookupHelper
import com.zen.calma.data.ZenPreferences
import com.zen.calma.domain.CallDecisionType
import com.zen.calma.domain.CallFilterPolicy

class ZenCallScreeningService : CallScreeningService() {

  override fun onScreenCall(callDetails: Call.Details) {
    try {
      val preferences = ZenPreferences.getInstance(applicationContext)
      val settings = preferences.currentSettings()

      val isIncoming = callDetails.callDirection == Call.Details.DIRECTION_INCOMING
      val incomingNumber = callDetails.handle?.schemeSpecificPart
      val hasContactsPermission = ContactsLookupHelper.hasReadContactsPermission(applicationContext)
      val isSavedContact = if (isIncoming && hasContactsPermission) {
        ContactsLookupHelper.isNumberInSavedContacts(applicationContext, incomingNumber)
      } else {
        false
      }

      val decision = CallFilterPolicy.evaluateCall(
        filterEnabled = settings.callFilterEnabled,
        isIncoming = isIncoming,
        incomingNumber = incomingNumber,
        hasContactsPermission = hasContactsPermission,
        isSavedContact = isSavedContact,
        hideFromCallLog = settings.hideBlockedFromCallLog
      )

      val response = when (decision.type) {
        CallDecisionType.ALLOW -> {
          CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSilenceCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        }

        CallDecisionType.BLOCK_SILENTLY -> {
          preferences.incrementBlockedCallsToday()
          CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSilenceCall(true)
            .setSkipCallLog(decision.skipCallLog)
            .setSkipNotification(true)
            .build()
        }
      }

      respondToCall(callDetails, response)
    } catch (_: Throwable) {
      // Fallback seguro para nunca dejar bloqueada la cola de Telecom del sistema
      respondToCall(callDetails, CallResponse.Builder().build())
    }
  }
}
