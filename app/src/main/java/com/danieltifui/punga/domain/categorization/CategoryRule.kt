package com.danieltifui.punga.domain.categorization

// Dacă numele comerciantului conține keyword, tranzacția primește categoria.
data class CategoryRule(val keyword: String, val category: String)

// Se verifică în ordine; prima potrivire câștigă. Portate din pas4.py.
object DefaultCategoryRules {
    val all = listOf(
        CategoryRule("revolut", "Transferuri Revolut"),
        CategoryRule("bolt", "Bolt (curse)"),
        CategoryRule("omv", "Combustibil"),
        CategoryRule("eon.ro", "Utilități și telecom"),
        CategoryRule("digi romania", "Utilități și telecom"),
        CategoryRule("orange", "Utilități și telecom"),
        CategoryRule("grencom", "Magazine locale"),
        CategoryRule("duo vio", "Magazine locale"),
        CategoryRule("spuvalex", "Magazine locale"),
        CategoryRule("depozit", "Magazine locale"),
        CategoryRule("gabi luci", "Magazine locale"),
        CategoryRule("profi", "Magazine locale"),
        CategoryRule("mobilier.ro", "Mobilă"),
        CategoryRule("muntesano", "Clinică"),
        CategoryRule("ave bistro", "Restaurant"),
        CategoryRule("pepco", "Haine și sport"),
        CategoryRule("decathlon", "Haine și sport"),
        CategoryRule("spypoint", "Spypoint"),
        CategoryRule("tinervis", "Tinervis"),
        CategoryRule("payu.ro", "PayU.ro (comerciant neclar)"),
        CategoryRule("comis", "Comision cont"),
        CategoryRule("google", "Abonamente și servicii digitale"),
        CategoryRule("youtube", "Abonamente și servicii digitale"),
        CategoryRule("voyo", "Abonamente și servicii digitale"),
        CategoryRule("battle.net", "Abonamente și servicii digitale"),
        CategoryRule("jbanca", "Abonamente și servicii digitale"),
        CategoryRule("pdfe.com", "Abonamente și servicii digitale"),
        CategoryRule("tbestpdf", "Abonamente și servicii digitale")
    )
    // Categoriile oferite la corecție: cele din reguli + "Altele".
    // Categoriile oferite la corecție manuală: cele din reguli + câteva generale + "Altele".
    val categories: List<String> =
        (all.map { it.category } + listOf("Supermarket", "Farmacie", "Cărți și cultură"))
            .distinct() + "Altele"

    // Categoriile oferite modelului AI. Doar categorii generale: fără cele legate de un singur
    // comerciant (Spypoint, Tinervis, PayU) sau de un tip de tranzacție (Venit, Comision).
    val aiCategories: List<String> = listOf(
        "Combustibil",
        "Utilități și telecom",
        "Magazine locale",
        "Supermarket",
        "Mobilă",
        "Clinică",
        "Farmacie",
        "Restaurant",
        "Haine și sport",
        "Cărți și cultură",
        "Abonamente și servicii digitale",
        "Altele"
    )
}