package org.designreasoning.proofdoku

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.designreasoning.proofdoku.audio.ProofSoundEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Proofdoku", appName)
  }

  @Test
  fun `sound engine toggles and persists preference`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val engine = ProofSoundEngine(context)
    assertTrue(engine.soundEnabled.value)
    engine.toggleSound()
    assertFalse(engine.soundEnabled.value)

    val reloaded = ProofSoundEngine(context)
    assertFalse(reloaded.soundEnabled.value)
  }
}
