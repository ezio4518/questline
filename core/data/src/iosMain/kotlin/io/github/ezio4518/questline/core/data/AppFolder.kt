package io.github.ezio4518.questline.core.data

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** The folder that iOS backs up and doesn't show to the user. */
@OptIn(ExperimentalForeignApi::class)
internal fun appFolder(): String {
    val folder = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    return checkNotNull(folder?.path) { "There is no folder for the app's files" }
}
