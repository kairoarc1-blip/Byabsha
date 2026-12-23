package com.example.data

/**
 * Structured, copyright-safe mental-model pack summarizing core operational
 * principles from 6 classic business/strategy books.
 * Original concise paraphrases only — zero verbatim book passages.
 */
data class BookMentalModel(
    val id: String,
    val title: String,
    val corePrinciples: List<String>,
    val merchantApplication: String
)

object MustafaMentalModels {
    val pack: List<BookMentalModel> = listOf(
        BookMentalModel(
            id = "rich_dad",
            title = "Rich Dad Poor Dad",
            corePrinciples = listOf(
                "Assets put cash into your pocket; dead stock and ego expenses pull cash out.",
                "Prioritize cash-flow velocity over vanity revenue.",
                "Reinvest realized profit into fast-turning winning products."
            ),
            merchantApplication = "Separate high-turn SKUs from slow/dead stock tying up capital."
        ),
        BookMentalModel(
            id = "psych_money",
            title = "The Psychology of Money",
            corePrinciples = listOf(
                "Survival and a wide margin of safety outlast aggressive gambling.",
                "Avoid emotional over-buying or chasing hype during good weeks.",
                "Compounding rewards steady discipline and patience."
            ),
            merchantApplication = "Keep a cash buffer for rent/courier/returns before expanding inventory."
        ),
        BookMentalModel(
            id = "48_laws",
            title = "The 48 Laws of Power",
            corePrinciples = listOf(
                "Protect leverage with suppliers and avoid unnecessary dependence on one source.",
                "Win through quiet execution and clear numbers, never heated arguments.",
                "Guard sensitive cost/margin information and negotiate calmly from data."
            ),
            merchantApplication = "Use order volume and payment reliability to negotiate stronger trade terms."
        ),
        BookMentalModel(
            id = "emyth",
            title = "The E-Myth Revisited",
            corePrinciples = listOf(
                "Work on the business system, not only inside daily busywork.",
                "Document repeatable checklists for opening, stock counting, and closing.",
                "Consistent processes make quality predictable as you scale."
            ),
            merchantApplication = "Run daily Opening/Closing routines and complete draft prices immediately."
        ),
        BookMentalModel(
            id = "hundred_m_offers",
            title = "$100M Offers",
            corePrinciples = listOf(
                "Increase perceived value (better outcome, faster speed, lower risk/effort) instead of cutting price.",
                "Bundle complementary products or add guarantees to stand out.",
                "Price for strong margin so you can afford great service and marketing."
            ),
            merchantApplication = "Build combo packs, fast delivery reliability, or easy exchanges instead of race-to-the-bottom discounts."
        ),
        BookMentalModel(
            id = "essentialism",
            title = "Essentialism",
            corePrinciples = listOf(
                "Less but better: focus energy on the vital few profit drivers.",
                "Eliminate low-margin, high-headache items and distracting tasks.",
                "Make deliberate trade-offs instead of trying to sell everything to everyone."
            ),
            merchantApplication = "Cut chronic loss/return SKUs and double down on your top 20% earners."
        )
    )

    fun compactPromptPack(adminConfig: AdminConfig): String = buildString {
        appendLine("LOADED MENTAL-MODEL PACK (6 Copyright-Safe Business Frameworks):")
        appendLine("Admin weighting emphasis: Rich Dad / Cashflow ${adminConfig.abiRichDadWeight}%, Psychology of Money ${adminConfig.abiPsychMoneyWeight}%, Execution/Negotiation ${adminConfig.abiExecutionWeight}%.")
        pack.forEachIndexed { idx, model ->
            appendLine("${idx + 1}. ${model.title}: ${model.corePrinciples.joinToString(" ")} [Use: ${model.merchantApplication}]")
        }
    }.trim()
}
