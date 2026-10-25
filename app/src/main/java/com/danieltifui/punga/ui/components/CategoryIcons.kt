package com.danieltifui.punga.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.vector.ImageVector

// Iconurile din design system, pe numele categoriei.
fun categoryIcon(category: String): ImageVector = when (category) {
    "Mobilă" -> Icons.Rounded.Chair
    "Abonamente și servicii digitale" -> Icons.Rounded.Subscriptions
    "Magazine locale" -> Icons.Rounded.Storefront
    "Transferuri Revolut" -> Icons.Rounded.SwapHoriz
    "Combustibil" -> Icons.Rounded.LocalGasStation
    "Utilități și telecom" -> Icons.Rounded.Lightbulb
    "Clinică" -> Icons.Rounded.MedicalServices
    "Restaurant" -> Icons.Rounded.Restaurant
    "PayU.ro (comerciant neclar)" -> Icons.AutoMirrored.Rounded.Help
    "Haine și sport" -> Icons.Rounded.Checkroom
    "Spypoint" -> Icons.Rounded.PhotoCamera
    "Bolt (curse)" -> Icons.Rounded.LocalTaxi
    "Tinervis" -> Icons.AutoMirrored.Rounded.ReceiptLong
    "Comision cont" -> Icons.Rounded.AccountBalance
    "Venit" -> Icons.Rounded.SouthWest
    "Supermarket" -> Icons.Rounded.ShoppingCart
    "Farmacie" -> Icons.Rounded.LocalPharmacy
    "Cărți și cultură" -> Icons.AutoMirrored.Rounded.MenuBook
    "Cheltuieli mașină" -> Icons.Rounded.DirectionsCar
    "Extragere numerar" -> Icons.Rounded.LocalAtm
    "Transferuri" -> Icons.Rounded.SwapHoriz
    else -> Icons.Rounded.Category
}