package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ImportedPdfInfo(
    val title: String,
    val filePath: String,
    val totalPages: Int
)

object PdfEngine {

    fun ensureStarterPdfsExist(context: Context): List<ImportedPdfInfo> {
        val booksDir = File(context.filesDir, "books").apply { mkdirs() }
        val manualFile = File(booksDir, "Coramin_Hardcore_Protocol_Manual.pdf")
        if (!manualFile.exists() || manualFile.length() == 0L) {
            generateHardcoreProtocolPdf(manualFile)
        }
        val systemsFile = File(booksDir, "Deep_Systems_Architecture_Vol1.pdf")
        if (!systemsFile.exists() || systemsFile.length() == 0L) {
            generateSystemsArchitecturePdf(systemsFile)
        }
        return listOf(
            ImportedPdfInfo(
                title = "Coramin Hardcore Protocol Manual.pdf",
                filePath = manualFile.absolutePath,
                totalPages = getPageCount(manualFile.absolutePath).coerceAtLeast(8)
            ),
            ImportedPdfInfo(
                title = "Deep Systems Architecture Vol. 1.pdf",
                filePath = systemsFile.absolutePath,
                totalPages = getPageCount(systemsFile.absolutePath).coerceAtLeast(6)
            )
        )
    }

    suspend fun importPdfFromUri(context: Context, uri: Uri): ImportedPdfInfo? =
        withContext(Dispatchers.IO) {
            try {
                val booksDir = File(context.filesDir, "books").apply { mkdirs() }
                val displayName = queryFileName(context, uri)
                    ?: "Imported_Study_Text_${System.currentTimeMillis() % 10000}.pdf"
                val sanitizedName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val targetFile = File(booksDir, "${System.currentTimeMillis()}_$sanitizedName")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null

                val pages = getPageCount(targetFile.absolutePath)
                if (pages <= 0) {
                    targetFile.delete()
                    return@withContext null
                }
                ImportedPdfInfo(
                    title = displayName,
                    filePath = targetFile.absolutePath,
                    totalPages = pages
                )
            } catch (_: Throwable) {
                null
            }
        }

    fun getPageCount(filePath: String): Int {
        val file = File(filePath)
        if (!file.exists()) return 0
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        } catch (_: Throwable) {
            0
        }
    }

    suspend fun renderPageBitmap(
        filePath: String,
        pageIndex: Int,
        zoomPercent: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@withContext null
                    val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val scale = (zoomPercent.coerceIn(50, 250) / 100f) * 2.0f
                        val width = (page.width * scale).toInt().coerceIn(300, 2600)
                        val height = (page.height * scale).toInt().coerceIn(400, 3400)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(
                            bitmap,
                            Rect(0, 0, width, height),
                            null,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                        )
                        bitmap
                    }
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    cursor.getString(nameIndex)
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun generateHardcoreProtocolPdf(destFile: File) {
        val doc = PdfDocument()
        val pagesContent = listOf(
            Triple(
                "01 // THE 57/3 HOURLY LOCKDOWN DOCTRINE",
                "ZERO COMPROMISE COGNITIVE ARCHITECTURE",
                listOf(
                    "1. THE 57-MINUTE HARD LOCK PHASE:",
                    "   During active Study Hours while bound to the Home Router,",
                    "   all external entertainment vectors are 100% severed.",
                    "   Your viewport is restricted strictly to this PDF Reader",
                    "   and the 20-Day Tactical Habit Execution Matrix.",
                    "",
                    "2. THE 3-MINUTE MICRO-BREAK WINDOW (180 SECONDS):",
                    "   Triggered either at XX:57 of every clock hour or after",
                    "   57 minutes of uninterrupted study. Use these 180 seconds",
                    "   exclusively for hydration, ocular decompression, and",
                    "   postural reset. At 00:00, the Red Lockdown Gate slams",
                    "   shut automatically and forces focus back to your text.",
                    "",
                    "3. TAB-SWITCH ALARM & INACTIVITY GUILT:",
                    "   Leaving the terminal during a 57m Lock fires a dual-tone",
                    "   siren and logs a permanent Focus Violation. Remaining",
                    "   idle for 180s without turning a page or logging a task",
                    "   triggers the Crimson Screen-Time Guilt Overlay."
                )
            ),
            Triple(
                "02 // ACTIVE READING & RETENTION TELEMETRY",
                "ELIMINATING PASSIVE PAGE SCANNING",
                listOf(
                    "1. ACTIVE READING TIMER MECHANICS:",
                    "   Coramin OS only credits reading time when the PDF Reader",
                    "   is actively open inside an enforced 57-minute lock cycle.",
                    "   Accumulating 15 minutes of verified active reading",
                    "   automatically clears your daily 'NO ZERO DAY' requirement.",
                    "",
                    "2. THE FEYNMAN RECONSTRUCTION LOOP:",
                    "   At the bottom of every second page, pause for 20 seconds",
                    "   and mentally reconstruct the primary theorem or argument",
                    "   without looking at the paragraph. If recall fails, re-read",
                    "   immediately before advancing the page counter.",
                    "",
                    "3. AUTO-BOOKMARK PERSISTENCE:",
                    "   Every page transition and zoom adjustment is committed",
                    "   instantly to local non-volatile storage so you resume",
                    "   at the exact coordinate when the next 57m cycle starts."
                )
            ),
            Triple(
                "03 // THE 20-DAY BRUTAL HABIT PROTOCOL",
                "PHASED CONDITIONING & INSTANT ZERO RESET",
                listOf(
                    "1. WHY 20 CONSECUTIVE DAYS:",
                    "   Habit neural myelination requires relentless daily",
                    "   repetition under structured escalation:",
                    "   • DAYS 01–05 [FOUNDATION]: Establish baseline ritual.",
                    "   • DAYS 06–14 [INTENSITY]: Double cognitive load & output.",
                    "   • DAYS 15–20 [MASTERY]: Unassisted peak execution.",
                    "",
                    "2. THE BRUTAL RESET RULE (DAY 0 PENALTY):",
                    "   There are no 'streak freezes' or partial credits in",
                    "   Coramin Hardcore OS. Missing a single calendar day",
                    "   wipes your current streak strictly back to Day 0 and",
                    "   increments your permanent Reset Penalty counter.",
                    "",
                    "3. NO ZERO DAY BADGE:",
                    "   The top command bar remains Neon Red until you complete",
                    "   at least 1 habit/goal micro-task OR log 15 minutes of",
                    "   active PDF study today."
                )
            ),
            Triple(
                "04 // ROUTER & ANDROID HARD-BLOCK ENFORCEMENT",
                "NETWORK-LEVEL & DEVICE-LEVEL ISOLATION",
                listOf(
                    "1. HOME ROUTER FIREWALL CRON (57M DROP / 3M ACCEPT):",
                    "   Software willpower fails when fatigue sets in. By",
                    "   binding Coramin OS to your Home Router SSID and gateway",
                    "   IP, you can deploy the generated iptables cron script",
                    "   directly onto OpenWrt/Linux routers to drop packets to",
                    "   blacklisted domains from minute 00 to 56 of every hour.",
                    "",
                    "2. MACRODROID & TASKER AUTOMATION SCRIPTS:",
                    "   Pair the on-device script generator with MacroDroid or",
                    "   Tasker to poll foreground package names every 2 seconds",
                    "   during Study Hours and immediately force-return to",
                    "   Coramin OS if a blacklisted social or video app opens."
                )
            ),
            Triple(
                "05 // DEEP WORK MATHEMATICAL PROOFS",
                "ATTENTION RESIDUE & CONTEXT SWITCHING COST",
                listOf(
                    "1. SOPHIE LEROY'S ATTENTION RESIDUE EQUATION:",
                    "   Every brief check of a messaging or social feed during",
                    "   a study block leaves cognitive residue that degrades",
                    "   working memory capacity for 18 to 23 minutes.",
                    "",
                    "2. EFFECTIVE STUDY OUTPUT (E):",
                    "   E = T_focus * (1 - 0.35 * N_switches)^2",
                    "   Where N_switches is the number of tab/app switches per",
                    "   hour. Even 2 switches during a 57-minute block cuts net",
                    "   analytical comprehension by more than 70%.",
                    "",
                    "3. THE 57/3 SOLUTION:",
                    "   Compressing all discretionary checks into a strict,",
                    "   pre-scheduled 180-second window at minute 57 eliminates",
                    "   anticipatory dopamine checking during minutes 00–56."
                )
            ),
            Triple(
                "06 // DELIBERATE PRACTICE PROBLEM SETS",
                "STRUCTURED COGNITIVE LOAD ESCALATION",
                listOf(
                    "1. WARM-UP CALIBRATION (MINUTES 00–08):",
                    "   Review yesterday's Daily Proof Log and inspect the exact",
                    "   page bookmark where the previous session terminated.",
                    "",
                    "2. HIGH-FRICTION SYNTHESIS (MINUTES 08–48):",
                    "   Tackle the hardest proofs, dense chapters, or primary",
                    "   source texts while prefrontal glycogen is highest.",
                    "   Keep your hand on the page navigation controls; if 3",
                    "   minutes pass without turning a page or checking a task,",
                    "   the Guilt Overlay will flash red.",
                    "",
                    "3. CONSOLIDATION & PROOF LOGGING (MINUTES 48–57):",
                    "   Synthesize key takeaways and prepare your Daily Proof",
                    "   statement before the 3-minute micro-break unlocks."
                )
            ),
            Triple(
                "07 // MEMORY CONSOLIDATION & SLEEP HYGIENE",
                "POST-LOCKDOWN NEURAL REPLAY",
                listOf(
                    "1. HIPPOCAMPAL SHARP-WAVE RIPPLES:",
                    "   Both the 180-second micro-break and post-study sleep",
                    "   trigger compressed neural replay of dense technical",
                    "   material read during the 57-minute lock phase.",
                    "",
                    "2. MICRO-BREAK PROTOCOL (DO NOT SCROLL):",
                    "   During the 3-minute cyan window, avoid high-dopamine",
                    "   short-form video feeds. Stand up, look at a distant",
                    "   horizon (20-20-20 ocular rule), drink 200ml of water,",
                    "   and let the countdown return you cleanly to the text."
                )
            ),
            Triple(
                "08 // DAILY ACCOUNTABILITY & PROOF MANIFESTO",
                "CLOSING THE LOOP EVERY SINGLE DAY",
                listOf(
                    "1. VERIFIABLE DAILY OUTPUT:",
                    "   Before Study Hours conclude, open the Proof & Log tab",
                    "   and commit your daily proof record: pages mastered,",
                    "   20-day habit phases executed, and zero violations.",
                    "",
                    "2. PEER COHORT BENCHMARKING:",
                    "   The live peer ticker in your top bar tracks top-decile",
                    "   operators across the Coramin network. Outwork the",
                    "   benchmark, protect your 20-day streak from a Day 0",
                    "   reset, and never allow a Zero Day."
                )
            )
        )

        pagesContent.forEachIndexed { idx, (header, subheader, lines) ->
            renderBrutalistPdfPage(
                doc = doc,
                pageNumber = idx + 1,
                totalPages = pagesContent.size,
                bookCode = "CORAMIN-MANUAL-V4",
                header = header,
                subheader = subheader,
                bodyLines = lines
            )
        }

        FileOutputStream(destFile).use { out ->
            doc.writeTo(out)
        }
        doc.close()
    }

    private fun generateSystemsArchitecturePdf(destFile: File) {
        val doc = PdfDocument()
        val pagesContent = listOf(
            Triple(
                "CH 01 // DISTRIBUTED CONSENSUS & FAULT TOLERANCE",
                "RAFT, PAXOS & STATE MACHINE REPLICATION",
                listOf(
                    "1. THE DETERMINISTIC STATE MACHINE AXIOM:",
                    "   If two identical, deterministic state machines begin in",
                    "   the same initial state and execute the exact same",
                    "   sequence of inputs in the same order, they are",
                    "   guaranteed to arrive at the exact same final state.",
                    "",
                    "2. RAFT LEADER ELECTION TIMERS:",
                    "   Randomized election timeouts (150ms–300ms) prevent",
                    "   split-vote livelocks across cluster nodes without",
                    "   requiring synchronized physical clocks.",
                    "",
                    "3. LOG REPLICATION SAFETY INVARIANT:",
                    "   If two logs contain an entry with the same index and",
                    "   term, then the logs are identical in all entries up",
                    "   through the given index."
                )
            ),
            Triple(
                "CH 02 // STORAGE ENGINES: B-TREES VS LSM-TREES",
                "WRITE AMPLIFICATION & COMPACTION TRADE-OFFS",
                listOf(
                    "1. LOG-STRUCTURED MERGE (LSM) PIPELINE:",
                    "   Writes append sequentially to an on-disk Write-Ahead",
                    "   Log (WAL) and insert into an in-memory MemTable",
                    "   (SkipList or B+Tree). When the MemTable reaches",
                    "   capacity, it flushes immutably as an SSTable.",
                    "",
                    "2. BLOOM FILTERS FOR POINT LOOKUPS:",
                    "   Bit-array probabilistic hashes sit in front of each",
                    "   SSTable run, eliminating unnecessary disk seeks for",
                    "   keys that do not exist in a given level.",
                    "",
                    "3. SIZE-TIERED VS LEVELED COMPACTION:",
                    "   Leveled compaction (RocksDB/LevelDB) bounds space",
                    "   amplification at the cost of higher I/O bandwidth."
                )
            ),
            Triple(
                "CH 03 // MEMORY HIERARCHY & CACHE COHERENCY",
                "MESI PROTOCOL, FALSE SHARING &SIMD PIPELINES",
                listOf(
                    "1. CACHE LINE GRANULARITY (64 BYTES):",
                    "   Modern CPUs fetch memory in 64-byte cache lines.",
                    "   When two threads on separate cores mutate independent",
                    "   variables that reside on the same 64-byte line, cache",
                    "   invalidation ping-pongs across the interconnect.",
                    "",
                    "2. CACHE-OBLIVIOUS DATA STRUCTURES:",
                    "   Contiguous arena arrays and Van Emde Boas layouts",
                    "   maximize spatial locality and hardware prefetcher hit",
                    "   rates compared to pointer-chasing linked lists."
                )
            ),
            Triple(
                "CH 04 // KERNEL NETWORKING & ZERO-COPY I/O",
                "EPOLL, IO_URING & KERNEL BYPASS",
                listOf(
                    "1. THE COST OF SYSCALL CONTEXT SWITCHES:",
                    "   Traditional blocking read()/write() pipelines copy",
                    "   buffers from NIC DMA ring -> kernel sk_buff -> user",
                    "   space -> kernel socket buffer.",
                    "",
                    "2. IO_URING SUBMISSION & COMPLETION RINGS:",
                    "   Shared lockless ring buffers between user space and",
                    "   kernel space allow batched asynchronous I/O with zero",
                    "   syscall overhead under high-throughput workloads."
                )
            ),
            Triple(
                "CH 05 // CRYPTOGRAPHIC PRIMITIVES & ZERO-TRUST",
                "AUTHENTICATED ENCRYPTION & MERKLE PROOFS",
                listOf(
                    "1. AEAD (CHACHA20-POLY1305 & AES-GCM):",
                    "   Never deploy unauthenticated block ciphers. AEAD",
                    "   binds ciphertext integrity directly to associated",
                    "   metadata headers and nonces.",
                    "",
                    "2. MERKLE AUDIT PATHS (O(LOG N) VERIFICATION):",
                    "   Content-addressed cryptographic trees allow any leaf",
                    "   record to be verified against a pinned root hash in",
                    "   logarithmic steps."
                )
            ),
            Triple(
                "CH 06 // FORMAL VERIFICATION & TLA+ INVARIANTS",
                "PROVING LIVENESS AND SAFETY BEFORE DEPLOYMENT",
                listOf(
                    "1. SAFETY ('NOTHING BAD EVER HAPPENS'):",
                    "   Expressed as state invariants that must hold across",
                    "   every reachable state transition in the system graph.",
                    "",
                    "2. LIVENESS ('SOMETHING GOOD EVENTUALLY HAPPENS'):",
                    "   Temporal properties verifying that requests never",
                    "   deadlock or starve under fair scheduling assumptions."
                )
            )
        )

        pagesContent.forEachIndexed { idx, (header, subheader, lines) ->
            renderBrutalistPdfPage(
                doc = doc,
                pageNumber = idx + 1,
                totalPages = pagesContent.size,
                bookCode = "SYS-ARCH-VOL1",
                header = header,
                subheader = subheader,
                bodyLines = lines
            )
        }

        FileOutputStream(destFile).use { out ->
            doc.writeTo(out)
        }
        doc.close()
    }

    private fun renderBrutalistPdfPage(
        doc: PdfDocument,
        pageNumber: Int,
        totalPages: Int,
        bookCode: String,
        header: String,
        subheader: String,
        bodyLines: List<String>
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.rgb(248, 249, 251) }
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        // Brutalist frame border
        val borderPaint = Paint().apply {
            color = Color.rgb(20, 23, 30)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(28f, 28f, 567f, 814f, borderPaint)

        // Top header banner
        val headerBgPaint = Paint().apply { color = Color.rgb(12, 14, 18) }
        canvas.drawRect(28f, 28f, 567f, 118f, headerBgPaint)

        val redAccentPaint = Paint().apply { color = Color.rgb(255, 23, 68) }
        canvas.drawRect(28f, 114f, 567f, 120f, redAccentPaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(
            "CORAMIN HARDCORE OS // $bookCode // PAGE $pageNumber OF $totalPages",
            44f,
            52f,
            metaPaint
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(header, 44f, 80f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 145, 0)
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText(subheader, 44f, 102f, subPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 26, 34)
            textSize = 13.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 12, 44)
            textSize = 14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        var y = 164f
        for (line in bodyLines) {
            val isHeading = line.endsWith(":") && (line.startsWith("1.") || line.startsWith("2.") || line.startsWith("3."))
            canvas.drawText(line, 46f, y, if (isHeading) boldBodyPaint else bodyPaint)
            y += if (line.isEmpty()) 18f else 28f
        }

        // Bottom tactical callout box
        val boxPaint = Paint().apply {
            color = Color.rgb(235, 238, 244)
            style = Paint.Style.FILL
        }
        canvas.drawRect(44f, 700f, 551f, 782f, boxPaint)
        canvas.drawRect(44f, 700f, 551f, 782f, borderPaint)

        val footerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 23, 30)
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(
            "ACTIVE STUDY VERIFICATION CHECKPOINT [PAGE 0$pageNumber]",
            58f,
            724f,
            footerTitlePaint
        )
        val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 68, 82)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText(
            "• Keep reading during the 57m Lock to increment your Active Reading Timer.",
            58f,
            746f,
            footerTextPaint
        )
        canvas.drawText(
            "• Turn pages or log micro-tasks within 180s to prevent Guilt Overlay activation.",
            58f,
            766f,
            footerTextPaint
        )

        doc.finishPage(page)
    }
}
