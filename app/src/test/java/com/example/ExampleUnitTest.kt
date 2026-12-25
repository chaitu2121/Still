package com.example

import com.example.data.PomodoroSettings
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testFlipToStillDefaultSettings() {
    val settings = PomodoroSettings()
    assertFalse(settings.flipToStillEnabled)
    assertFalse(settings.hasSeenFlipToStillOnboarding)
    assertTrue(settings.hapticsEnabled)
    assertTrue(settings.hapticMilestonesEnabled)
    assertTrue(settings.flipSoundSignalsEnabled)
    assertEquals(10, settings.gracePeriodSeconds)
  }
}

