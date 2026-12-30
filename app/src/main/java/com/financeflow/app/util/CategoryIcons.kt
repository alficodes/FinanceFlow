package com.financeflow.app.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIcons {
    val availableKeys: List<String> = listOf(
        "restaurant",
        "home",
        "commute",
        "receipt",
        "shopping",
        "health",
        "school",
        "movie",
        "savings",
        "work",
        "laptop",
        "store",
        "gift",
        "trending",
        "wallet",
        "bank",
        "tag"
    )

    fun iconFor(key: String): ImageVector = when (key) {
        "work" -> Icons.Outlined.WorkOutline
        "laptop" -> Icons.Outlined.LaptopMac
        "store" -> Icons.Outlined.Storefront
        "gift" -> Icons.Outlined.CardGiftcard
        "trending" -> Icons.AutoMirrored.Outlined.TrendingUp
        "wallet" -> Icons.Outlined.AccountBalanceWallet
        "bank" -> Icons.Outlined.AccountBalance
        "restaurant" -> Icons.Outlined.Restaurant
        "home" -> Icons.Outlined.Home
        "commute" -> Icons.Outlined.DirectionsBus
        "receipt" -> Icons.AutoMirrored.Outlined.ReceiptLong
        "shopping" -> Icons.Outlined.ShoppingBag
        "health" -> Icons.Outlined.LocalHospital
        "school" -> Icons.Outlined.School
        "movie" -> Icons.Outlined.Movie
        "savings" -> Icons.Outlined.Savings
        else -> Icons.AutoMirrored.Outlined.Label
    }

    fun parseColor(hex: String, fallback: Color = Color(0xFF8A5A12)): Color {
        return try {
            val normalized = hex.trim().removePrefix("#")
            val parsed = when (normalized.length) {
                6 -> ("FF$normalized").toLong(16)
                8 -> normalized.toLong(16)
                else -> return fallback
            }
            Color(parsed)
        } catch (_: NumberFormatException) {
            fallback
        }
    }
}
