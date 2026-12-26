package com.zen.calma.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallFilterPolicyTest {

  @Test
  fun allowsSavedContactWhenFilterEnabled() {
    val decision = CallFilterPolicy.evaluateCall(
      filterEnabled = true,
      isIncoming = true,
      incomingNumber = "+34600111222",
      hasContactsPermission = true,
      isSavedContact = true,
      hideFromCallLog = true
    )
    assertEquals(CallDecisionType.ALLOW, decision.type)
  }

  @Test
  fun blocksUnknownNumberSilently() {
    val decision = CallFilterPolicy.evaluateCall(
      filterEnabled = true,
      isIncoming = true,
      incomingNumber = "+34910000000",
      hasContactsPermission = true,
      isSavedContact = false,
      hideFromCallLog = false
    )
    assertEquals(CallDecisionType.BLOCK_SILENTLY, decision.type)
    assertFalse(decision.skipCallLog)
  }

  @Test
  fun blocksHiddenOrEmptyCallerIdSilently() {
    val decision = CallFilterPolicy.evaluateCall(
      filterEnabled = true,
      isIncoming = true,
      incomingNumber = "",
      hasContactsPermission = true,
      isSavedContact = false,
      hideFromCallLog = true
    )
    assertEquals(CallDecisionType.BLOCK_SILENTLY, decision.type)
    assertTrue(decision.skipCallLog)
  }

  @Test
  fun alwaysAllowsOutgoingCalls() {
    val decision = CallFilterPolicy.evaluateCall(
      filterEnabled = true,
      isIncoming = false,
      incomingNumber = "+34910000000",
      hasContactsPermission = true,
      isSavedContact = false,
      hideFromCallLog = true
    )
    assertEquals(CallDecisionType.ALLOW, decision.type)
  }

  @Test
  fun allowsAllCallsWhenFilterDisabled() {
    val decision = CallFilterPolicy.evaluateCall(
      filterEnabled = false,
      isIncoming = true,
      incomingNumber = "+34910000000",
      hasContactsPermission = true,
      isSavedContact = false,
      hideFromCallLog = false
    )
    assertEquals(CallDecisionType.ALLOW, decision.type)
  }

  @Test
  fun blocksIncomingCallWhenContactsPermissionMissingBecauseAndroidOnlyScreensNonContacts() {
    val decision = CallFilterPolicy.evaluateCall(
      filterEnabled = true,
      isIncoming = true,
      incomingNumber = "+34910000000",
      hasContactsPermission = false,
      isSavedContact = false,
      hideFromCallLog = false
    )
    assertEquals(CallDecisionType.BLOCK_SILENTLY, decision.type)
  }
}
