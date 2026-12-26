package gr.imerologia.app

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val greek = Locale("el", "GR")
    private val palettes = listOf(
        Palette("Κλασικό", Color.WHITE, Color.BLACK, Color.rgb(225, 235, 247), Color.rgb(190, 45, 55), Color.rgb(235, 235, 235)),
        Palette("Μπλε", Color.WHITE, Color.rgb(25, 55, 90), Color.rgb(210, 228, 248), Color.rgb(35, 95, 170), Color.rgb(232, 241, 250)),
        Palette("Πράσινο", Color.WHITE, Color.rgb(35, 70, 50), Color.rgb(215, 237, 220), Color.rgb(35, 125, 75), Color.rgb(235, 246, 235)),
        Palette("Ροζ", Color.WHITE, Color.rgb(90, 45, 65), Color.rgb(248, 220, 232), Color.rgb(185, 65, 115), Color.rgb(250, 238, 243)),
        Palette("Σκούρο", Color.rgb(30, 34, 42), Color.WHITE, Color.rgb(65, 78, 100), Color.rgb(255, 135, 135), Color.rgb(45, 51, 62))
    )
    private var selectedPalette = 0
    private var landscape = false
    private var yearly = false
    private var selectedYear = LocalDate.now().year
    private var selectedMonth = LocalDate.now().monthValue
    private lateinit var status: TextView
    private lateinit var monthContainer: LinearLayout

    private val createPdf = registerForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            try {
                val file = generatePdf()
                contentResolver.openOutputStream(uri)?.use { out -> FileInputStream(file).use { it.copyTo(out) } }
                status.text = "Το PDF αποθηκεύτηκε."
            } catch (e: Exception) {
                status.text = "Αποτυχία PDF: ${e.localizedMessage}"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(Color.rgb(246, 248, 251))
        }
        scroll.addView(layout)
        val title = TextView(this).apply {
            text = "ΗΜΕΡΟΛΟΓΙΑ"
            textSize = 26f
            setTextColor(Color.rgb(25, 55, 90))
            typeface = Typeface.DEFAULT_BOLD
            gravity = android.view.Gravity.CENTER
        }
        layout.addView(title, matchWrap())
        addSpace(layout, 18)
        addLabel(layout, "Τύπος ημερολογίου")
        val type = Spinner(this)
        type.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Μηνιαίο", "Ετήσιο — 12 σελίδες Α4"))
        type.setSelection(if (yearly) 1 else 0)
        type.onItemSelectedListener = listener { yearly = it == 1; updateMonthVisibility(monthContainer) }
        layout.addView(type, matchWrap())
        addSpace(layout, 12)

        addLabel(layout, "Έτος")
        val years = (1900..2100).map { it.toString() }
        val yearSpinner = Spinner(this)
        yearSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, years)
        yearSpinner.setSelection((selectedYear - 1900).coerceIn(0, years.lastIndex))
        yearSpinner.onItemSelectedListener = listener { selectedYear = years[it].toInt() }
        layout.addView(yearSpinner, matchWrap())

        monthContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addLabel(monthContainer, "Μήνας")
        val monthSpinner = Spinner(this)
        monthSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            (1..12).map { YearMonth.of(2024, it).month.getDisplayName(TextStyle.FULL, greek).replaceFirstChar { c -> c.uppercase(greek) } })
        monthSpinner.setSelection(selectedMonth - 1)
        monthSpinner.onItemSelectedListener = listener { selectedMonth = it + 1 }
        monthContainer.addView(monthSpinner, matchWrap())
        layout.addView(monthContainer, matchWrap())
        updateMonthVisibility(monthContainer)

        addSpace(layout, 14)
        addLabel(layout, "Χρωματικός συνδυασμός")
        val paletteSpinner = Spinner(this)
        paletteSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, palettes.map { it.name })
        paletteSpinner.setSelection(selectedPalette)
        paletteSpinner.onItemSelectedListener = listener { selectedPalette = it }
        layout.addView(paletteSpinner, matchWrap())

        addSpace(layout, 14)
        addLabel(layout, "Προσανατολισμός χαρτιού")
        val orientation = Spinner(this)
        orientation.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Κάθετος", "Οριζόντιος"))
        orientation.setSelection(if (landscape) 1 else 0)
        orientation.onItemSelectedListener = listener { landscape = it == 1 }
        layout.addView(orientation, matchWrap())

        addSpace(layout, 24)
        val save = Button(this).apply {
            text = "ΑΠΟΘΗΚΕΥΣΗ PDF"
            setOnClickListener { createPdf.launch(fileName()) }
        }
        layout.addView(save, matchWrap())
        val print = Button(this).apply {
            text = "ΕΚΤΥΠΩΣΗ Α4"
            setOnClickListener { printPdf() }
        }
        layout.addView(print, matchWrap())
        addSpace(layout, 12)
        status = TextView(this).apply {
            text = "Επίλεξε τις ρυθμίσεις και δημιούργησε το ημερολόγιο."
            textSize = 14f
            setTextColor(Color.DKGRAY)
            gravity = android.view.Gravity.CENTER
        }
        layout.addView(status, matchWrap())
        setContentView(scroll)
    }

    private fun updateMonthVisibility(view: View) { view.visibility = if (yearly) View.GONE else View.VISIBLE }
    private fun listener(action: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onNothingSelected(parent: AdapterView<*>?) {}
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = action(position)
    }
    private fun matchWrap() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
    private fun addLabel(parent: LinearLayout, value: String) {
        parent.addView(TextView(this).apply { text = value; textSize = 15f; setTextColor(Color.DKGRAY); setPadding(2, 8, 2, 5) }, matchWrap())
    }
    private fun addSpace(parent: LinearLayout, height: Int) { parent.addView(View(this), LinearLayout.LayoutParams(1, height)) }
    private fun fileName() = if (yearly) "Imerologio-$selectedYear.pdf" else "Imerologio-$selectedYear-${selectedMonth.toString().padStart(2, '0')}.pdf"

    private fun generatePdf(): File {
        val document = PdfDocument()
        val pageWidth = if (landscape) 842 else 595
        val pageHeight = if (landscape) 595 else 842
        val first = if (yearly) 1 else selectedMonth
        val last = if (yearly) 12 else selectedMonth
        for (month in first..last) {
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, month).create()
            val page = document.startPage(info)
            drawMonth(page.canvas, pageWidth, pageHeight, YearMonth.of(selectedYear, month), palettes[selectedPalette])
            document.finishPage(page)
        }
        val output = File(cacheDir, "calendar-export.pdf")
        FileOutputStream(output).use { document.writeTo(it) }
        document.close()
        return output
    }

    private fun drawMonth(canvas: Canvas, width: Int, height: Int, ym: YearMonth, p: Palette) {
        canvas.drawColor(p.background)
        val margin = 28f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.text; textSize = 25f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.text
            textSize = if (landscape) 11f else 9f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.text; textSize = 13f; typeface = Typeface.create("sans-serif", Typeface.BOLD) }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.text; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val monthName = ym.month.getDisplayName(TextStyle.FULL, greek).replaceFirstChar { it.uppercase(greek) }
        canvas.drawText("$monthName ${ym.year}", margin, 48f, titlePaint)
        val days = listOf("ΔΕΥΤΕΡΑ", "ΤΡΙΤΗ", "ΤΕΤΑΡΤΗ", "ΠΕΜΠΤΗ", "ΠΑΡΑΣΚΕΥΗ", "ΣΑΒΒΑΤΟ", "ΚΥΡΙΑΚΗ")
        val top = 70f
        val colWidth = (width - 2 * margin) / 7f
        val headerHeight = 30f
        days.forEachIndexed { index, label ->
            val x = margin + index * colWidth
            fillPaint.color = if (index >= 5) Color.rgb(255, 247, 204) else p.header
            canvas.drawRect(x, top, x + colWidth, top + headerHeight, fillPaint)
            canvas.drawText(label, x + colWidth / 2f, top + 19f, smallPaint)
        }
        val gridTop = top + headerHeight
        val rows = 6
        val availableHeight = height - gridTop - margin
        val cellHeight = availableHeight / rows
        val firstOffset = ym.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
        for (row in 0 until rows) {
            for (col in 0 until 7) {
                val x = margin + col * colWidth
                val y = gridTop + row * cellHeight
                val day = row * 7 + col - firstOffset + 1
                fillPaint.color = if (col >= 5) Color.rgb(255, 247, 204) else p.background
                canvas.drawRect(x, y, x + colWidth, y + cellHeight, fillPaint)
                canvas.drawRect(x, y, x + colWidth, y + cellHeight, linePaint)
                if (day in 1..ym.lengthOfMonth()) {
                    canvas.drawText(day.toString(), x + 5f, y + 17f, dayPaint)
                }
            }
        }
    }

    private fun printPdf() {
        try {
            val file = generatePdf()
            val manager = getSystemService(Context.PRINT_SERVICE) as PrintManager
            manager.print("Ημερολόγιο $selectedYear", PdfPrintAdapter(file), PrintAttributes.Builder()
                .setMediaSize(if (landscape) PrintAttributes.MediaSize.ISO_A4.asLandscape() else PrintAttributes.MediaSize.ISO_A4)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build())
        } catch (e: Exception) {
            status.text = "Αποτυχία εκτύπωσης: ${e.localizedMessage}"
        }
    }

    private class PdfPrintAdapter(private val file: File) : PrintDocumentAdapter() {
        override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?, cancellationSignal: android.os.CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
            if (cancellationSignal?.isCanceled == true) { callback.onLayoutCancelled(); return }
            callback.onLayoutFinished(PrintDocumentInfo.Builder(file.name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build(), true)
        }
        override fun onWrite(pages: Array<out android.print.PageRange>?, destination: android.os.ParcelFileDescriptor, cancellationSignal: android.os.CancellationSignal, callback: WriteResultCallback) {
            try {
                FileInputStream(file).use { input -> FileOutputStream(destination.fileDescriptor).use { output -> input.copyTo(output) } }
                callback.onWriteFinished(arrayOf(android.print.PageRange.ALL_PAGES))
            } catch (e: Exception) { callback.onWriteFailed(e.message) }
        }
    }

    private data class Palette(val name: String, val background: Int, val text: Int, val header: Int, val weekend: Int, val unused: Int)
}
