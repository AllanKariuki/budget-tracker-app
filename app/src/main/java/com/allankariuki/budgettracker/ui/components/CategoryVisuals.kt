package com.allankariuki.budgettracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.allankariuki.budgettracker.data.Category

val Category.icon: ImageVector
    get() = when (this) {
        Category.FOOD -> Icons.Rounded.Restaurant
        Category.GROCERIES -> Icons.Rounded.LocalGroceryStore
        Category.TRANSPORT -> Icons.Rounded.DirectionsCar
        Category.UTILITIES -> Icons.Rounded.Bolt
        Category.AIRTIME_DATA -> Icons.Rounded.SignalCellularAlt
        Category.RENT -> Icons.Rounded.Home
        Category.SHOPPING -> Icons.Rounded.ShoppingBag
        Category.ENTERTAINMENT -> Icons.Rounded.Movie
        Category.HEALTH -> Icons.Rounded.LocalHospital
        Category.EDUCATION -> Icons.Rounded.School
        Category.FAMILY -> Icons.Rounded.People
        Category.CASH -> Icons.Rounded.LocalAtm
        Category.SAVINGS -> Icons.Rounded.Savings
        Category.LOANS -> Icons.Rounded.AccountBalance
        Category.FEES -> Icons.Rounded.Percent
        Category.SALARY -> Icons.Rounded.Work
        Category.BUSINESS -> Icons.Rounded.Storefront
        Category.GIFTS_IN -> Icons.Rounded.CardGiftcard
        Category.REFUND -> Icons.Rounded.Replay
        Category.OTHER -> Icons.Rounded.MoreHoriz
    }

/** Soft pastel tones; the icon is drawn in near-black on top so they work in both themes. */
val Category.tint: Color
    get() = when (this) {
        Category.FOOD -> Color(0xFFFFC9A8)
        Category.GROCERIES -> Color(0xFFC6F24E)
        Category.TRANSPORT -> Color(0xFFA9D6FF)
        Category.UTILITIES -> Color(0xFFFFE27A)
        Category.AIRTIME_DATA -> Color(0xFF9EEBC9)
        Category.RENT -> Color(0xFFBDB2F7)
        Category.SHOPPING -> Color(0xFFFFB3D1)
        Category.ENTERTAINMENT -> Color(0xFFD7B8FF)
        Category.HEALTH -> Color(0xFFFFA7A0)
        Category.EDUCATION -> Color(0xFFA8E6F0)
        Category.FAMILY -> Color(0xFFF5D0A9)
        Category.CASH -> Color(0xFFD9DDCF)
        Category.SAVINGS -> Color(0xFF8FE3B0)
        Category.LOANS -> Color(0xFFF0B07A)
        Category.FEES -> Color(0xFFCFCFCF)
        Category.SALARY -> Color(0xFFB6F09C)
        Category.BUSINESS -> Color(0xFF9FE0D4)
        Category.GIFTS_IN -> Color(0xFFE6F59A)
        Category.REFUND -> Color(0xFFB9D2FF)
        Category.OTHER -> Color(0xFFDADCD4)
    }

@Composable
fun CategoryBadge(category: Category, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).background(category.tint, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(category.icon, contentDescription = category.label, tint = Color(0xFF111210), modifier = Modifier.size(size * 0.48f))
    }
}
