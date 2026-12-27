package local.paricalc

import java.io.File

internal fun preparePariData(directory: File, packageUpdatedAt: Long, copyAssets: () -> Unit) {
    val marker = File(directory, ".apk-update-time")
    val installedAt = if (marker.isFile) marker.readText().toLongOrNull() else null
    if (installedAt == packageUpdatedAt) return

    copyAssets()
    marker.writeText(packageUpdatedAt.toString())
}