package local.paricalc

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource
import java.io.File

class ClearPersistedHistoryRule : ExternalResource() {
    override fun before() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.filesDir, "session-history.json").delete()
    }
}
