package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StockGreen
import com.example.ui.theme.StockOrange
import com.example.ui.theme.StockRed

@Composable
fun StockBadge(
    quantite: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val (bgColor, textColor, label) = when {
        quantite <= 0 -> Triple(
            StockRed.copy(alpha = 0.15f),
            StockRed,
            if (compact) "0 en stock" else "Épuisé (0)"
        )
        quantite <= 10 -> Triple(
            StockOrange.copy(alpha = 0.15f),
            StockOrange,
            if (compact) "$quantite dispo" else "Stock faible ($quantite)"
        )
        else -> Triple(
            StockGreen.copy(alpha = 0.15f),
            StockGreen,
            if (compact) "$quantite dispo" else "En stock ($quantite)"
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
