package com.zen.calma.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionLogicTest {

  @Test
  fun detectsNewerSemanticVersionsAccurately() {
    assertTrue(UpdateVersionLogic.isNewerVersion("v1.0.1", "1.0.0"))
    assertTrue(UpdateVersionLogic.isNewerVersion("v1.1.0", "1.0.9"))
    assertTrue(UpdateVersionLogic.isNewerVersion("v1.10.0", "1.2.0"))
    assertTrue(UpdateVersionLogic.isNewerVersion("2.0.0", "1.9.9"))
    assertFalse(UpdateVersionLogic.isNewerVersion("v1.0.0", "1.0.0"))
    assertFalse(UpdateVersionLogic.isNewerVersion("v0.9.9", "1.0.0"))
    assertFalse(UpdateVersionLogic.isNewerVersion("", "1.0.0"))
  }

  @Test
  fun formatsFileSizeInMegabytes() {
    assertEquals("4.5 MB", UpdateVersionLogic.formatFileSizeMb((4.5 * 1024 * 1024).toLong()))
    assertEquals("", UpdateVersionLogic.formatFileSizeMb(0L))
  }
}
