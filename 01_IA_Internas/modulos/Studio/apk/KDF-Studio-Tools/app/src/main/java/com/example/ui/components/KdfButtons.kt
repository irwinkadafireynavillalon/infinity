package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

/**
 * Botón principal metálico Dorado con Plateado (Gold & Silver).
 * Utiliza un degradado metálico de Oro 24K fundido con Plata bruñida y borde especular.
 */
@Composable
fun KdfGoldSilverButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 46.dp
) {
    val goldSilverBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFDF4F), // Oro brillante
            Color(0xFFD4AF37), // Oro imperial
            Color(0xFFE5E9F0), // Plata cromada central
            Color(0xFFC0C7D2), // Plata bruñida
            Color(0xFFFFD700)  // Remate oro puro
        )
    )
    val borderBrush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFFFFFFFF),
            Color(0xFFFFD700),
            Color(0xFFD8DEE9),
            Color(0xFF9B5DE5)
        )
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(14.dp))
            .background(goldSilverBrush)
            .border(1.5.dp, borderBrush, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF09080E),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = Color(0xFF09080E),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                letterSpacing = 0.3.sp
            )
        }
    }
}

/**
 * Botón secundario metálico Plateado con Dorado sobre base Negra/Morada.
 */
@Composable
fun KdfSilverGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 46.dp
) {
    val silverGoldSurfaceBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF232634), // Acero oscuro
            Color(0xFF171524), // Negro obsidiana
            Color(0xFF2D1E4A), // Sombra morado Mewtwo
            Color(0xFF2A2618)  // Reflejo bronce/oro oscuro
        )
    )
    val silverGoldBorderBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFF1F5F9), // Plata brillante
            Color(0xFFFFD700), // Oro
            Color(0xFFC0C0C0), // Plata
            Color(0xFFD4AF37)  // Oro profundo
        )
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = height)
            .clip(RoundedCornerShape(14.dp))
            .background(silverGoldSurfaceBrush)
            .border(1.5.dp, silverGoldBorderBrush, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KdfGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = KdfSilverBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
