package com.example.util

/**
 * Lightweight client-side guardrail rejecting clearly illegal or prohibited
 * marketplace listings before they are submitted to Supabase.
 */
object ProhibitedContentFilter {
    private val prohibitedKeywords = listOf(
        "gun for sale", "pistol", "revolver", "rifle", "ammunition", "ammo", "ak47", "ak-47",
        "firearm", "weapon", "grenade", "bomb", "explosive", "rdx", "detonator",
        "cocaine", "heroin", "charas", "ganja", "weed for sale", "mdma", "lsd", "methamphetamine",
        "stolen phone", "stolen bike", "stolen car", "fake note", "counterfeit currency",
        "fake currency", "nakli note", "escort service", "illegal drugs",
        "बंदूक", "पिस्तौल", "गोला बारूद", "गांजा", "चरस", "हेरोइन", "नकली नोट", "चोरी का",
    )

    fun findViolation(vararg fields: String): String? {
        val combined = fields.joinToString(" ").lowercase()
        return prohibitedKeywords.firstOrNull { keyword -> combined.contains(keyword) }
    }

    fun isAllowed(title: String, description: String, brand: String = "", model: String = ""): Boolean =
        findViolation(title, description, brand, model) == null
}
