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
        val manualFile = File(booksDir, "Academic_Formula_And_Study_Guide_v2.pdf")
        if (!manualFile.exists() || manualFile.length() == 0L) {
            generateHardcoreProtocolPdf(manualFile)
        }
        val systemsFile = File(booksDir, "Deep_Systems_Architecture_Vol1.pdf")
        if (!systemsFile.exists() || systemsFile.length() == 0L) {
            generateSystemsArchitecturePdf(systemsFile)
        }
        return listOf(
            ImportedPdfInfo(
                title = "Physics, Calculus & Core Formulas.pdf",
                filePath = manualFile.absolutePath,
                totalPages = getPageCount(manualFile.absolutePath).coerceAtLeast(8)
            ),
            ImportedPdfInfo(
                title = "Computer Science & Systems Notes.pdf",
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

    @Volatile
    private var darkStarterPdfsRefreshed: Boolean = false

    suspend fun renderPageBitmap(
        filePath: String,
        pageIndex: Int,
        zoomPercent: Int
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!darkStarterPdfsRefreshed && (
                file.name == "Academic_Formula_And_Study_Guide_v2.pdf" ||
                    file.name == "Deep_Systems_Architecture_Vol1.pdf"
                )
        ) {
            darkStarterPdfsRefreshed = true
            runCatching {
                val parent = file.parentFile
                if (parent != null) {
                    generateHardcoreProtocolPdf(File(parent, "Academic_Formula_And_Study_Guide_v2.pdf"))
                    generateSystemsArchitecturePdf(File(parent, "Deep_Systems_Architecture_Vol1.pdf"))
                }
            }
        }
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
                "CH 01 // CALCULUS & DIFFERENTIAL EQUATIONS",
                "FUNDAMENTAL THEOREMS, DERIVATIVES & INTEGRALS",
                listOf(
                    "1. FUNDAMENTAL THEOREM OF CALCULUS:",
                    "   If F'(x) = f(x) on [a, b], then the definite integral",
                    "   of f(x) dx from a to b equals F(b) - F(a).",
                    "   • Chain Rule: d/dx [f(g(x))] = f'(g(x)) * g'(x)",
                    "   • Integration by Parts: ∫ u dv = u*v - ∫ v du",
                    "",
                    "2. TAYLOR & MACLAURIN SERIES EXPANSIONS:",
                    "   • e^x = 1 + x + x^2/2! + x^3/3! + ... (for all x)",
                    "   • sin(x) = x - x^3/3! + x^5/5! - x^7/7! + ...",
                    "   • cos(x) = 1 - x^2/2! + x^4/4! - x^6/6! + ...",
                    "   • ln(1+x) = x - x^2/2 + x^3/3 - x^4/4 + ... (|x| < 1)",
                    "",
                    "3. SECOND-ORDER LINEAR DIFFERENTIAL EQUATIONS:",
                    "   a*y'' + b*y' + c*y = 0  =>  Characteristic eq: ar^2 + br + c = 0",
                    "   • Distinct real roots: y(x) = C1*e^(r1*x) + C2*e^(r2*x)",
                    "   • Complex roots (α ± iβ): y(x) = e^(αx)[C1*cos(βx) + C2*sin(βx)]"
                )
            ),
            Triple(
                "CH 02 // CLASSICAL MECHANICS & KINEMATICS",
                "NEWTONIAN DYNAMICS, WORK-ENERGY & ROTATION",
                listOf(
                    "1. KINEMATIC EQUATIONS (CONSTANT ACCELERATION):",
                    "   • v = v0 + a*t",
                    "   • Δx = v0*t + (1/2)*a*t^2",
                    "   • v^2 = v0^2 + 2*a*Δx",
                    "",
                    "2. CONSERVATION OF ENERGY & MOMENTUM:",
                    "   • Work-Kinetic Energy Theorem: W_net = ΔK = (1/2)mv_f^2 - (1/2)mv_i^2",
                    "   • Linear Momentum: p = m*v,  F_net = dp/dt",
                    "   • Elastic Collision: Both momentum (Σp) and kinetic energy (ΣK)",
                    "     are strictly conserved.",
                    "",
                    "3. ROTATIONAL DYNAMICS & ANGULAR MOMENTUM:",
                    "   • Torque: τ = r × F = I * α",
                    "   • Rotational Kinetic Energy: K_rot = (1/2) * I * ω^2",
                    "   • Angular Momentum: L = I * ω = r × p"
                )
            ),
            Triple(
                "CH 03 // ELECTROMAGNETISM & MAXWELL'S EQUATIONS",
                "ELECTROSTATICS, MAGNETOSTATICS & INDUCTION",
                listOf(
                    "1. MAXWELL'S FOUR FUNDAMENTAL EQUATIONS:",
                    "   • Gauss's Law (E): ∮ E · dA = Q_enc / ε0",
                    "   • Gauss's Law (B): ∮ B · dA = 0 (no magnetic monopoles)",
                    "   • Faraday's Law:   ∮ E · dl = -dΦ_B / dt",
                    "   • Ampere-Maxwell:  ∮ B · dl = μ0*I_enc + μ0*ε0*(dΦ_E / dt)",
                    "",
                    "2. CIRCUIT ANALYSIS & CAPACITANCE:",
                    "   • Ohm's Law & Power: V = I*R,  P = V*I = I^2*R = V^2/R",
                    "   • Energy in Capacitor: U_C = (1/2)*C*V^2 = Q^2 / (2C)",
                    "   • Energy in Inductor:  U_L = (1/2)*L*I^2",
                    "   • RC Time Constant: τ = R*C,  q(t) = Q_max * (1 - e^(-t/RC))"
                )
            ),
            Triple(
                "CH 04 // THERMODYNAMICS & STATISTICAL PHYSICS",
                "LAWS OF THERMODYNAMICS, ENTROPY & GAS KINETICS",
                listOf(
                    "1. IDEAL GAS LAW & KINETIC THEORY:",
                    "   • P*V = n*R*T = N*k_B*T",
                    "   • Root-Mean-Square Speed: v_rms = sqrt(3*R*T / M)",
                    "   • Internal Energy: U = (f/2)*n*R*T (f = degrees of freedom)",
                    "",
                    "2. FIRST & SECOND LAWS OF THERMODYNAMICS:",
                    "   • First Law: ΔU = Q - W (where W = ∫ P dV)",
                    "   • Entropy Change: ΔS = ∫ dQ_rev / T >= 0 (isolated system)",
                    "   • Carnot Engine Efficiency: η_max = 1 - (T_cold / T_hot)"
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

        // Sleek Apple Books / Readwise Dark Study Theme
        val bgPaint = Paint().apply { color = Color.rgb(16, 20, 29) }
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        // Subtle outer card surface
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 28, 40)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(24f, 24f, 571f, 818f, 20f, 20f, cardPaint)

        // Subtle top header container
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 36, 52)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(40f, 40f, 555f, 128f, 16f, 16f, headerBgPaint)

        val cleanHeader = header.replace("//", "•")
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(56, 189, 248) // Soft Sky Blue
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            "STUDY EDITION  •  PAGE $pageNumber OF $totalPages",
            58f,
            64f,
            metaPaint
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            textSize = 15.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(cleanHeader, 58f, 90f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(subheader, 58f, 111f, subPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            textSize = 13.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 185, 129) // Soft Emerald Mint
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        var y = 172f
        for (line in bodyLines) {
            val isHeading = line.endsWith(":") && (line.startsWith("1.") || line.startsWith("2.") || line.startsWith("3."))
            canvas.drawText(line, 52f, y, if (isHeading) boldBodyPaint else bodyPaint)
            y += if (line.isEmpty()) 18f else 28f
        }

        // Minimalist bottom tip pill
        val footerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 36, 52)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(40f, 736f, 555f, 794f, 14f, 14f, footerBgPaint)

        val footerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(56, 189, 248)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            "Study Tip • Page $pageNumber",
            58f,
            758f,
            footerTitlePaint
        )
        val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "Tap '+ PDF' above to open any textbook or PDF from your phone storage.",
            58f,
            778f,
            footerTextPaint
        )

        doc.finishPage(page)
    }
}
