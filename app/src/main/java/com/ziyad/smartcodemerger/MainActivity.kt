package com.ziyad.smartcodemerger

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var pendingContentToSave: String = ""
    private var pendingTargetField: String = "main"

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.data
            if (uri != null) {
                val fileName = queryDisplayName(uri) ?: "imported_file.txt"
                val content = readTextFromUri(uri)
                val escapedName = escapeJs(fileName)
                val escapedContent = escapeJs(content)
                runOnUiThread {
                    webView.evaluateJavascript(
                        "window.AndroidBridgeCallback && window.AndroidBridgeCallback.onFileLoaded('$pendingTargetField', '$escapedName', '$escapedContent');",
                        null
                    )
                }
            }
            filePathCallback?.onReceiveValue(uri?.let { arrayOf(it) } ?: emptyArray())
        } else {
            filePathCallback?.onReceiveValue(null)
        }
        filePathCallback = null
    }

    private val createNewFileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.data
            if (uri != null) {
                try {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                            writer.write(pendingContentToSave)
                            writer.flush()
                        }
                    }
                    val savedName = queryDisplayName(uri) ?: "new_file"
                    Toast.makeText(this, "تم حفظ الملف الجديد: $savedName", Toast.LENGTH_LONG).show()
                    runOnUiThread {
                        val safeName = escapeJs(savedName)
                        webView.evaluateJavascript(
                            "window.AndroidBridgeCallback && window.AndroidBridgeCallback.onFileSaved('$safeName');",
                            null
                        )
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "تعذر حفظ الملف: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
        pendingContentToSave = ""
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        setupWebView()
        webView.loadUrl("file:///android_asset/index.html")
    }

    private fun setupWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            textZoom = 100
        }

        webView.addJavascriptInterface(AndroidNativeBridge(), "AndroidBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                return false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback
                openSystemFilePicker("main")
                return true
            }
        }
    }

    private fun openSystemFilePicker(targetField: String) {
        pendingTargetField = targetField
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        filePickerLauncher.launch(intent)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    cursor.getString(nameIndex)
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readTextFromUri(uri: Uri): String {
        return try {
            contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            } ?: ""
        } catch (e: Exception) {
            "/* خطأ في قراءة الملف: ${e.message} */"
        }
    }

    private fun escapeJs(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace("\r", "\\n")
    }

    inner class AndroidNativeBridge {
        @JavascriptInterface
        fun pickFile(targetField: String) {
            runOnUiThread {
                openSystemFilePicker(targetField)
            }
        }

        @JavascriptInterface
        fun saveAsNewFile(suggestedName: String, content: String) {
            pendingContentToSave = content
            runOnUiThread {
                val cleanName = if (suggestedName.isBlank()) "merged_output.txt" else suggestedName.trim()
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_TITLE, cleanName)
                }
                createNewFileLauncher.launch(intent)
            }
        }

        @JavascriptInterface
        fun showToast(message: String) {
            runOnUiThread {
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
