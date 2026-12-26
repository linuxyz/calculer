package local.paricalc.docs

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts

class OpenGpDocument : ActivityResultContract<Array<String>, android.net.Uri?>() {
    private val inner = ActivityResultContracts.OpenDocument()

    override fun createIntent(context: Context, input: Array<String>): Intent {
        return inner.createIntent(context, input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
        )
    }

    override fun parseResult(resultCode: Int, intent: Intent?) = inner.parseResult(resultCode, intent)
}

class CreateGpDocument : ActivityResultContract<String, android.net.Uri?>() {
    private val inner = ActivityResultContracts.CreateDocument("text/plain")

    override fun createIntent(context: Context, input: String): Intent {
        return inner.createIntent(context, input).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
        )
    }

    override fun parseResult(resultCode: Int, intent: Intent?) = inner.parseResult(resultCode, intent)
}
