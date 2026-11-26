package com.example.myapplication.data.model

/**
 * Data model representing a curated personal-finance insight or promotional banner
 * displayed in the horizontal carousel on the Dashboard.
 */
data class FinancialBanner(
    val id: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String,
    val promptTopic: String,
)

object FinancialBannerCatalog {
    val defaultBanners: List<FinancialBanner> = listOf(
        FinancialBanner(
            id = "banner_high_yield_savings",
            tag = "SAVINGS PROMO",
            title = "High-Yield Savings Promo",
            subtitle = "Earn up to 3.8% p.a. on emergency funds with flexible monthly deposits and zero lock-in fees.",
            imageUrl = "https://images.unsplash.com/photo-1579621970563-ebec7560ff3e?auto=format&fit=crop&w=800&q=80",
            promptTopic = "How can I build an emergency fund using a 3.8% p.a. high-yield savings account based on my current budget?",
        ),
        FinancialBanner(
            id = "banner_smart_budgeting",
            tag = "BUDGET GUIDE",
            title = "Smart Budgeting Guide",
            subtitle = "Master the 50/30/20 rule to balance essential bills, lifestyle spending, and automated savings.",
            imageUrl = "https://images.unsplash.com/photo-1554224155-6726b3ff858f?auto=format&fit=crop&w=800&q=80",
            promptTopic = "Analyze my current income and expenses using the 50/30/20 budgeting rule and suggest adjustments.",
        ),
        FinancialBanner(
            id = "banner_student_cashback",
            tag = "CASHBACK DEAL",
            title = "Student Cashback Deals",
            subtitle = "Save up to 10% on campus dining, transit passes, and daily essentials with smart card perks.",
            imageUrl = "https://images.unsplash.com/photo-1556742049-0cfed4f6a45d?auto=format&fit=crop&w=800&q=80",
            promptTopic = "How can I reduce my food and transport expenses further using cashback strategies and weekly caps?",
        ),
        FinancialBanner(
            id = "banner_market_watch",
            tag = "MARKET WATCH",
            title = "Weekly Market Watch",
            subtitle = "MYR outlook & global inflation tips to protect your purchasing power and trim rising utility costs.",
            imageUrl = "https://images.unsplash.com/photo-1611974789855-9c2a0a7236a3?auto=format&fit=crop&w=800&q=80",
            promptTopic = "What practical steps should I take to protect my monthly budget against rising food and utility inflation?",
        ),
    )
}
