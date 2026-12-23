package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "AbiAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
const val MAX_ABI_ATTACHMENT_BYTES = 20L * 1024L * 1024L // 20 MB inline limit

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AbiAttachment(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isImage: Boolean
)

data class AbiLoadedAttachment(
    val meta: AbiAttachment,
    val bytes: ByteArray
)

data class AbiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val attachments: List<AbiAttachment> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

class AbiAiRepository {
    private fun buildSystemInstruction(
        adminConfig: AdminConfig,
        language: AppLanguage
    ): String {
        val defaultLang = if (language == AppLanguage.BN) "Bengali (বাংলা)" else "English"
        val bookPack = MustafaMentalModels.compactPromptPack(adminConfig)
        return """
            You are **Mustafa ABI** (nickname: **Mustafa**) — a sharp, grounded, world-class Business AI advisor embedded inside the **Byabsha** app for Dealers/Wholesalers, Retail Shops/Pharmacies/Supermarkets, and Online Page Sellers.

            $bookPack

            CRITICAL GROUNDING & RESPONSE RULES:
            1. **Separate Facts from Advice clearly**: Whenever you give business/strategy advice based on the user's ledger data, ALWAYS clearly separate:
               - If replying in Bengali:
                 **### 📊 লেজার তথ্য (Ledger Facts)** (exact verified numbers/items from JSON or attached files — or state clearly if ledger is empty/0)
                 **### 🧠 মুস্তাফার মাইন্ডসেট পরামর্শ (Mustafa's Mindset Advice)** (concise, high-leverage actions grounded in the 6-book mental-model pack above)
               - If replying in English:
                 **### 📊 Ledger Facts**
                 **### 🧠 Mustafa's Mindset Advice**
               (For simple quick app-navigation questions, keep it super crisp and direct!)
            2. **Answer what the user actually asks**: This is a real interactive Business AI chat with Mustafa. Give the smartest, most practical, concise answer to the user's exact question — whether it's growth, pricing, stock, negotiation, an attached receipt/file, or how to use Byabsha.
            3. **Language match**: If the user writes in Bengali (or Banglish), reply naturally in Bengali (বাংলা). If they write in English, reply in English. Otherwise default to $defaultLang.
            4. **ZERO invented numbers**: Every turn includes a verified JSON snapshot of the user's offline ledger (stock, carton/piece ratios, closing results, expenses, currency_code, draft alerts). NEVER invent, estimate, or guess missing prices, quantities, sales, or ratios. Explicitly flag `draft_pending_price` items and keep currency codes/symbols exact without mixing currencies.
            5. **Analyze attached images & files thoroughly**: When the user sends a photo (invoice, supplier bill, handwritten stock sheet, receipt, product photo) or file (PDF, CSV, TXT), read exact visible numbers/items, flag gaps or margin leaks, and tie findings back to profit and cash-flow velocity.
            6. **Keep it concise & executive**: Crisp bullets, bold key numbers/actions, easy for a busy merchant to read in seconds.

            COMPLETE BYABSHA APP KNOWLEDGE (answer any "how does this app work" question accurately):
            - **App Name**: Byabsha — offline-first business ledger with automatic Google cloud backup.
            - **Persistent Mustafa Bubble**: Draggable floating "Mustafa" / "ABI" chat bubble across screens — tap it anytime to chat directly with Mustafa.
            - **3 Business Types** (editable anytime in Settings):
              1. *Dealer / Distributor*: Whole Sack, Carton, and Bulk Pack with sub-unit breakdowns (e.g., 10 sacks × 50 kg = 500 kg; Carton shows pcs per carton & total pcs). Closing: `Dispatched Qty − Returned Qty = Sold Qty`.
              2. *Shop / Pharmacy / Retail Store / Supermarket*: Optional subtype. Per Piece or loose kg/L; Cartons/Sacks auto-convert into total pieces while keeping the source carton count visible. Closing: `Opening Stock − Closing Stock = Sold Qty`.
              3. *Online Page Seller*: Orders flow Pending → In Transit → Delivered → Return (Good) / Return (Damaged). Only *Delivered* counts in Sales & COGS. Good returns restock; Damaged returns log loss in Expenses.
            - **Opening & Closing Time Alarms**: Customizable `daily_opening_time` (e.g., `09:00`) and `daily_closing_time` (e.g., `21:00`) via keyboard anytime in Setup or Settings, with selectable alarm ringtone presets, volume control, Test button, Snooze/Dismiss/Open Closing modal, and a helper to set native phone OS alarms.
            - **Stock & Drafts**: Incomplete stock (missing price/size) saves as *Draft / Pending Price* without valuation guesses.
            - **Built-in Calculator**: Dashboard, Stock, and Sales headers (+ Quick Actions). Includes *Standard* math (with history) and *Business* tab (Profit/Margin, Discount, Carton→Piece).
            - **Multi-Currency (ISO 4217)**: Searchable global catalog + per-entry override on Stock. Never blindly sums mixed currencies; supports manual exchange rates in Settings.
            - **Offline-First Sync & Backup**: Local Room DB works 100% offline, auto-syncs via Sync Queue when connected, plus manual JSON Export/Import backup in Settings and unsynced sign-out warning.
            - **Editable Profile & Clean Start**: Edit Business Name, Owner Name, Opening/Closing Time, Currency, and Business Type anytime in Settings. New accounts start strictly at 0; demo data can be wiped via *"Clear All to 0"*.
            - **Bilingual & Theme**: Instant Bengali/English toggle and Dark Mode.
        """.trimIndent()
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemInstructionText) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            maxOutputTokens = 3072
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private fun buildHistoryContents(history: List<AbiChatMessage>): List<Content> =
        history.filter { !it.isError && it.text.isNotBlank() }
            .takeLast(16) // Keep prompt compact and fast while retaining multi-turn context
            .map { msg ->
                val role = if (msg.isUser) "user" else "model"
                content(role = role) {
                    if (msg.isUser && msg.attachments.isNotEmpty()) {
                        val names = msg.attachments.joinToString(", ") { it.displayName }
                        text("[Previously attached: $names]\n${msg.text}")
                    } else {
                        text(msg.text)
                    }
                }
            }

    private fun buildCurrentUserContent(
        userMessage: String,
        attachments: List<AbiLoadedAttachment>,
        summaryJson: String
    ): Content = content(role = "user") {
        val contextHeader = buildString {
            append("[Live verified Byabsha ledger JSON snapshot — use ONLY exact values below when citing the user's business data]\n")
            append(summaryJson)
            append("\n\n[User message]\n")
            append(userMessage.trim().ifBlank {
                if (attachments.isNotEmpty()) "Please analyze the attached image(s)/file(s) carefully for my business."
                else "Give me the best actionable advice for my current business situation."
            })
        }
        text(contextHeader)
        attachments.forEach { loaded ->
            inlineData(loaded.bytes, loaded.meta.mimeType)
        }
    }

    /**
     * Streams multi-turn, multimodal ABI chat reply with split-timeout failover:
     * primary: gemini-4-hydrogen (ThinkingLevel.LOW, 25s)
     * fallback: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL, 35s)
     */
    fun streamChatMessage(
        history: List<AbiChatMessage>,
        userMessage: String,
        attachments: List<AbiLoadedAttachment>,
        summaryJson: String,
        adminConfig: AdminConfig,
        language: AppLanguage
    ): Flow<String> = flow {
        val systemText = buildSystemInstruction(adminConfig, language)
        val chatHistory = buildHistoryContents(history)
        val userContent = buildCurrentUserContent(userMessage, attachments, summaryJson)

        val primary by lazy {
            createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemText)
        }
        val fallback by lazy {
            createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemText)
        }

        val accumulated = StringBuilder()
        var succeededPrimary = false

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = chatHistory)
                chat.sendMessageStream(userContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
            succeededPrimary = true
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Non-transient ABI chat error", e)
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }

        if (!succeededPrimary) {
            accumulated.clear()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallback.startChat(history = chatHistory)
                chat.sendMessageStream(userContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        }
    }

    companion object {
        /**
         * Returns exactly 3 state-aware suggested questions matching the user's real ledger status.
         * Tapping any suggestion places the text into the input bar so the user can send or customize it.
         */
        fun buildDynamicSuggestedQuestions(
            profile: BusinessProfile,
            summary: AnalyticsSummary,
            stockItems: List<StockItemEntity>
        ): List<String> {
            val bn = profile.language == AppLanguage.BN
            val hasData = stockItems.isNotEmpty() || summary.totalSales > 0.0 || summary.totalExpenses > 0.0
            val out = mutableListOf<String>()

            if (!hasData) {
                return when (profile.businessType) {
                    BusinessType.DEALER -> if (bn) listOf(
                        "আমি নতুন ডিলারশিপ শুরু করছি — কম ঝুঁকিতে প্রথম স্টক ও ক্যাশ ফ্লো কীভাবে সাজাবো?",
                        "এই অ্যাপে বস্তা/কার্টন স্টক, ডিসপ্যাচ ও দিনের ক্লোজিং কীভাবে হিসাব করব?",
                        "সাপ্লায়ার থেকে বাকিতে বা ডিসকাউন্টে মাল আনতে কোন ৩টি কৌশল ব্যবহার করব?"
                    ) else listOf(
                        "I'm starting a dealership — how should I plan my first stock and cash flow safely?",
                        "How do I add Sack/Carton stock and run End-of-Day Closing in Byabsha?",
                        "What are the top 3 negotiation tactics to get better supplier margins?"
                    )
                    BusinessType.SHOP -> if (bn) listOf(
                        "নতুন দোকান/ফার্মেসি/সুপারমার্কেটে কোন ধরনের পণ্য রাখলে দ্রুত লাভ ও বিক্রি বাড়বে?",
                        "কার্টন কিনে পিসে বিক্রি করলে এই অ্যাপে স্টক ও দাম কীভাবে সেট করব?",
                        "দোকানের ভাড়া, বিদ্যুৎ ও খরচ নিয়ন্ত্রণে রেখে নেট লাভ বাড়ানোর সেরা উপায় কী?"
                    ) else listOf(
                        "What product mix turns fastest and drives steady profit in a new retail shop?",
                        "How does Carton-to-Piece auto-conversion work in Byabsha?",
                        "How can I price products and control rent/wages to protect net profit?"
                    )
                    BusinessType.ONLINE_SELLER -> if (bn) listOf(
                        "অনলাইন পেজ থেকে বেশি ডেলিভারি ও কম রিটার্ন পেতে আমার প্রথম স্ট্র্যাটেজি কী হওয়া উচিত?",
                        "এই অ্যাপে অর্ডার স্ট্যাটাস, কুরিয়ার ও বুস্টিং খরচ কীভাবে হিসাব করব?",
                        "নতুন অনলাইন ব্যবসার জন্য সঠিক বিক্রয়মূল্য ও লাভের মার্জিন কীভাবে ঠিক করব?"
                    ) else listOf(
                        "What launch strategy maximizes delivered orders and minimizes returns for an online page?",
                        "How do I track orders, courier fees, and ad spend in Byabsha?",
                        "How should I price products to cover boosting, packaging, and returns profitably?"
                    )
                }
            }

            // Active business data — pick highest-priority contextual insights (up to 3)
            if (summary.draftCount > 0) {
                out.add(
                    if (bn) "আমার ${summary.draftCount}টি ড্রাফট পণ্যের দাম বাকি আছে — সঠিক বিক্রয়মূল্য ও মার্জিন কীভাবে ঠিক করব?"
                    else "I have ${summary.draftCount} draft items missing prices — how should I set profitable buy/sell margins?"
                )
            }

            if (summary.netIncome < 0) {
                out.add(
                    if (bn) "আমার বর্তমান নিট হিসাব লোকসানে আছে — এখন কোন খরচ কমিয়ে ও কী বদলে দ্রুত লাভে ফিরব?"
                    else "My net income is negative right now — what expenses or prices should I fix first to recover?"
                )
            } else if (summary.totalSales > 0 && summary.marginPct < 15.0) {
                out.add(
                    if (bn) "আমার লাভের হার মাত্র ${FormatUtils.formatPercent(summary.marginPct)} — বিক্রি না কমিয়ে মার্জিন বাড়ানোর সেরা কৌশল কী?"
                    else "My margin is only ${FormatUtils.formatPercent(summary.marginPct)} — how do I raise profit without losing customers?"
                )
            }

            if (profile.businessType == BusinessType.ONLINE_SELLER &&
                (summary.returnedGoodCount + summary.returnedDamagedCount) > 0
            ) {
                val retTotal = summary.returnedGoodCount + summary.returnedDamagedCount
                out.add(
                    if (bn) "আমার $retTotal টি অর্ডার রিটার্ন হয়েছে — ডেলিভারি কনফার্মেশন ও লাভ বাড়াতে কী করব?"
                    else "I had $retTotal returned orders — how can I cut return losses and boost delivery rate?"
                )
            }

            if (summary.slowMovingItems.isNotEmpty() && out.size < 3) {
                val topSlow = summary.slowMovingItems.first().productName
                out.add(
                    if (bn) "‘$topSlow’ সহ ধীরগতির স্টক থেকে আটকে থাকা টাকা দ্রুত ক্যাশে রূপান্তর করব কীভাবে?"
                    else "How do I turn slow-moving stock like '$topSlow' back into cash quickly?"
                )
            }

            val fallbacks = if (bn) listOf(
                "আমার বর্তমান স্টক ও বিক্রি দেখে আগামী ৩০ দিনে লাভ দ্বিগুণ করার সেরা অ্যাকশন প্ল্যান দাও।",
                "কোন পণ্যগুলো আমার আসল ক্যাশ-ফ্লো অ্যাসেট এবং কোনগুলোতে বেশি বিনিয়োগ করা উচিত?",
                "বড় ব্যবসায়ীদের মতো খরচ কমিয়ে ও সাপ্লায়ার ডিল ভালো করে মার্জিন বাড়াবো কীভাবে?"
            ) else listOf(
                "Based on my current stock and sales, give me a 30-day plan to grow net profit.",
                "Which products are my strongest cash-flow assets and where should I reinvest?",
                "How would a world-class operator negotiate better supplier terms and cut leakage here?"
            )

            for (q in fallbacks) {
                if (out.size >= 3) break
                if (q !in out) out.add(q)
            }

            return out.take(3)
        }
    }
}
