package com.okallamitra.app.features.jobs.data.model

/** What a farmer has said about a job so far. Null means not said yet. */
data class VoiceJob(
    val category: String? = null,
    val workers: Int? = null,
    val date: String? = null,   // yyyy-MM-dd
    val days: Int? = null,
    val wage: Int? = null,      // per person per day
    val title: String? = null,
    val details: String? = null
) {
    /** Things a job can't be posted without, in the order they are asked. [key] is what the server calls them. */
    enum class Slot(val key: String) { CATEGORY("category"), WORKERS("workers"), DATE("date"), DAYS("days"), WAGE("wage") }

    fun nextMissing(): Slot? = when {
        category == null -> Slot.CATEGORY
        workers == null -> Slot.WORKERS
        date == null -> Slot.DATE
        days == null -> Slot.DAYS
        wage == null -> Slot.WAGE
        else -> null
    }

    /** Newer words win, so "no, six people" corrects an earlier five. */
    operator fun plus(newer: VoiceJob) = VoiceJob(
        category = newer.category ?: category,
        workers = newer.workers ?: workers,
        date = newer.date ?: date,
        days = newer.days ?: days,
        wage = newer.wage ?: wage,
        title = newer.title ?: title,
        details = newer.details ?: details
    )

    fun totalWages(): Double? = if (workers != null && days != null && wage != null) workers.toDouble() * days * wage else null

    fun toMap(): Map<String, Any?> = mapOf(
        "category" to category, "workers" to workers, "date" to date, "days" to days,
        "wage" to wage, "title" to title, "details" to details
    )

    companion object {
        fun from(map: Map<*, *>) = VoiceJob(
            category = map["category"] as? String,
            workers = (map["workers"] as? Number)?.toInt(),
            date = map["date"] as? String,
            days = (map["days"] as? Number)?.toInt(),
            wage = (map["wage"] as? Number)?.toInt(),
            title = map["title"] as? String,
            details = map["details"] as? String
        )
    }
}
