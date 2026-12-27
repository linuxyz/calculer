package local.paricalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class PariDataInstallTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun copiesOncePerApkUpdate() {
        val directory = temporaryFolder.newFolder()
        var copies = 0

        preparePariData(directory, 100L) { copies++ }
        preparePariData(directory, 100L) { copies++ }
        assertEquals(1, copies)

        preparePariData(directory, 200L) { copies++ }
        preparePariData(directory, 200L) { copies++ }
        assertEquals(2, copies)
    }

    @Test
    fun retriesAfterFailedCopy() {
        val directory = temporaryFolder.newFolder()
        preparePariData(directory, 100L) {}
        assertThrows(IOException::class.java) {
            preparePariData(directory, 200L) { throw IOException("Copy failed") }
        }

        var copies = 0
        preparePariData(directory, 200L) { copies++ }
        preparePariData(directory, 200L) { copies++ }
        assertEquals(1, copies)
    }
}