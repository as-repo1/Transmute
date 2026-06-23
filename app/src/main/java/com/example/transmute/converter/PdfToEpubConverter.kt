package com.example.transmute.converter

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.siegmann.epublib.domain.Book
import nl.siegmann.epublib.domain.Resource
import nl.siegmann.epublib.epub.EpubWriter
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object PdfToEpubConverter {

    suspend fun convert(
        context: Context,
        inputUri: Uri,
        outputStream: java.io.OutputStream,
        titleFallback: String,
        onProgress: (progress: Float, status: String) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress(0.0f, "Opening PDF file...")
            val contentResolver = context.contentResolver
            val inputStream: InputStream = contentResolver.openInputStream(inputUri)
                ?: throw IllegalArgumentException("Could not open input stream for URI: $inputUri")

            var document: PDDocument? = null
            try {
                document = PDDocument.load(inputStream)
                val totalPages = document.numberOfPages
                if (totalPages <= 0) {
                    throw IllegalStateException("PDF document has no pages")
                }

                val book = Book()
                
                // Get title from PDF metadata or use file name
                val info = document.documentInformation
                val title = info?.title?.takeIf { it.isNotBlank() } ?: titleFallback
                book.metadata.addTitle(title)
                
                val author = info?.author?.takeIf { it.isNotBlank() } ?: "Unknown Author"
                book.metadata.addAuthor(nl.siegmann.epublib.domain.Author(author))

                val stripper = PDFTextStripper()

                for (pageIndex in 1..totalPages) {
                    kotlinx.coroutines.yield()
                    onProgress(
                        0.1f + (pageIndex.toFloat() / totalPages) * 0.7f,
                        "Extracting text from page $pageIndex of $totalPages..."
                    )
                    
                    stripper.startPage = pageIndex
                    stripper.endPage = pageIndex
                    val text = stripper.getText(document)
                    
                    val escapedText = escapeHtml(text)
                    val htmlContent = """
                        <?xml version="1.0" encoding="utf-8"?>
                        <!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.1//EN" "http://www.w3.org/TR/xhtml11/DTD/xhtml11.dtd">
                        <html xmlns="http://www.w3.org/1999/xhtml">
                        <head>
                            <title>Page $pageIndex</title>
                            <style type="text/css">
                                body { font-family: sans-serif; padding: 1em; line-height: 1.5; }
                                p { margin-bottom: 1em; text-indent: 1.5em; }
                            </style>
                        </head>
                        <body>
                            <h3>Page $pageIndex</h3>
                            <p>${escapedText.replace("\n", "</p><p>")}</p>
                        </body>
                        </html>
                    """.trimIndent()

                    val resource = Resource(htmlContent.toByteArray(Charsets.UTF_8), "page_$pageIndex.xhtml")
                    book.addSection("Page $pageIndex", resource)
                }

                onProgress(0.9f, "Writing EPUB file...")
                
                outputStream.use { os ->
                    EpubWriter().write(book, os)
                }
                
                onProgress(1.0f, "Conversion complete!")
            } finally {
                document?.close()
                try {
                    inputStream.close()
                } catch (_: Exception) {}
            }
        }
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
