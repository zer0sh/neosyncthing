package net.syncthing.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class GuiCredentialsTest {

    @Test
    fun `generated password has expected length and unambiguous alphabet`() {
        val password = GuiCredentials.generatePassword()

        assertEquals(32, password.length)
        assertTrue(password.all { it.isLetterOrDigit() })
        assertTrue(password.none { it in "0O1lI" })
    }

    @Test
    fun `passwords differ between calls`() {
        assertNotEquals(GuiCredentials.generatePassword(), GuiCredentials.generatePassword())
    }

    @Test
    fun `generation is deterministic for a seeded source`() {
        assertEquals(
            GuiCredentials.generatePassword(Random(42), 16),
            GuiCredentials.generatePassword(Random(42), 16)
        )
    }
}
