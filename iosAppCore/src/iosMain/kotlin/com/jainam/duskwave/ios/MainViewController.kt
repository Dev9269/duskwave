package com.jainam.duskwave.ios

import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.lastPathComponent
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.darwin.NSObject

fun MainViewController() = ComposeUIViewController { DuskwaveIosApp() }

@OptIn(ExperimentalForeignApi::class)
internal fun presentDocumentPicker(onPicked: (List<String>) -> Unit) {
    val types = listOf(UTTypeAudio)
    val picker = UIDocumentPickerViewController(forOpeningContentTypes = types, asCopy = true)
    picker.allowsMultipleSelection = true
    val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(
            controller: UIDocumentPickerViewController,
            didPickDocumentsAtURLs: List<*>,
        ) {
            val musicDir = documentsMusicDir()
            val fm = NSFileManager.defaultManager
            val imported = mutableListOf<String>()
            for (raw in didPickDocumentsAtURLs) {
                val url = raw as? NSURL ?: continue
                val name = url.lastPathComponent ?: "track-${imported.size}.m4a"
                val dest = "$musicDir/$name"
                if (fm.fileExistsAtPath(dest)) {
                    try { fm.removeItemAtPath(dest, error = null) } catch (_: Throwable) {}
                }
                try {
                    url.startAccessingSecurityScopedResource()
                    fm.copyItemAtPath(url.path ?: continue, toPath = dest, error = null)
                } catch (_: Throwable) {
                } finally {
                    try { url.stopAccessingSecurityScopedResource() } catch (_: Throwable) {}
                }
                if (fm.fileExistsAtPath(dest)) imported.add(dest)
            }
            onPicked(imported)
        }
    }
    picker.delegate = delegate
    PickerDelegateHolder.delegate = delegate
    val root = UIApplication.sharedApplication.keyWindow?.rootViewController
    root?.presentViewController(picker, animated = true, completion = null)
}

private object PickerDelegateHolder {
    var delegate: Any? = null
}
