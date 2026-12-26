package local.paricalc.pari

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.Executors

object PariDispatchers {
    val engine: CoroutineDispatcher = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "calculer-pari-engine").apply { isDaemon = true }
    }.asCoroutineDispatcher()
}
