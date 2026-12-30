package com.financeflow.app.data.database

import com.financeflow.app.data.entity.CategoryEntity
import com.financeflow.app.data.model.TransactionType

object DefaultCategories {
    val editorialColorOptions: List<String> = listOf(
        "#8A5A12", // Brass accent
        "#1F702B", // OK green
        "#7430A3", // Info purple
        "#8F5400", // Caution amber
        "#A3420F", // Warning orange
        "#A8261B", // Danger red
        "#6B6153", // Muted warm umber
        "#52493D"  // Secondary ink
    )

    val all: List<CategoryEntity> = listOf(
        // Default income categories
        CategoryEntity(name = "Salary", type = TransactionType.INCOME, colorHex = "#1F702B", iconKey = "work", isDefault = true),
        CategoryEntity(name = "Freelance", type = TransactionType.INCOME, colorHex = "#8A5A12", iconKey = "laptop", isDefault = true),
        CategoryEntity(name = "Business", type = TransactionType.INCOME, colorHex = "#7430A3", iconKey = "store", isDefault = true),
        CategoryEntity(name = "Gifts", type = TransactionType.INCOME, colorHex = "#8F5400", iconKey = "gift", isDefault = true),
        CategoryEntity(name = "Interest", type = TransactionType.INCOME, colorHex = "#A3420F", iconKey = "trending", isDefault = true),
        CategoryEntity(name = "Other Income", type = TransactionType.INCOME, colorHex = "#6B6153", iconKey = "wallet", isDefault = true),

        // Default expense categories
        CategoryEntity(name = "Food", type = TransactionType.EXPENSE, colorHex = "#A3420F", iconKey = "restaurant", isDefault = true),
        CategoryEntity(name = "Rent", type = TransactionType.EXPENSE, colorHex = "#8A5A12", iconKey = "home", isDefault = true),
        CategoryEntity(name = "Transport", type = TransactionType.EXPENSE, colorHex = "#8F5400", iconKey = "commute", isDefault = true),
        CategoryEntity(name = "Bills", type = TransactionType.EXPENSE, colorHex = "#A8261B", iconKey = "receipt", isDefault = true),
        CategoryEntity(name = "Shopping", type = TransactionType.EXPENSE, colorHex = "#7430A3", iconKey = "shopping", isDefault = true),
        CategoryEntity(name = "Health", type = TransactionType.EXPENSE, colorHex = "#1F702B", iconKey = "health", isDefault = true),
        CategoryEntity(name = "Education", type = TransactionType.EXPENSE, colorHex = "#52493D", iconKey = "school", isDefault = true),
        CategoryEntity(name = "Entertainment", type = TransactionType.EXPENSE, colorHex = "#7430A3", iconKey = "movie", isDefault = true),
        CategoryEntity(name = "Savings", type = TransactionType.EXPENSE, colorHex = "#1F702B", iconKey = "savings", isDefault = true),
        CategoryEntity(name = "Other Expense", type = TransactionType.EXPENSE, colorHex = "#6B6153", iconKey = "tag", isDefault = true)
    )
}
