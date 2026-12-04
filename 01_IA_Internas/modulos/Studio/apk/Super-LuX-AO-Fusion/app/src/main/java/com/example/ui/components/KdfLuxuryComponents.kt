package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.DeviceCategory
import com.example.model.ScriptModule
import com.example.ui.theme.*
import com.example.viewmodel.KdfUiState
import kotlin.math.cos
import kotlin.math.sin

private val LuxuryCardBg = Color(0xFF110F1C)
private val LuxuryTileInactiveBg = Color(0xFF161522)
private val LuxuryTileActiveBg = Color(0xFF27183E)
private val LuxuryGoldBorder = Color(0xFFD8B14A)
private val LuxurySilverBorder = Color(0xFF8E93A6)
private val LuxuryPurpleAccent = Color(0xFFB388FF)
private val LuxuryPurpleDeepFill = Color(0xFF561B8C)

@Composable
fun KdfMewtwoNoirTopBar(
    uiState: KdfUiState,
    onOpenDrawer: () -> Unit,
    onOpenChatIa: () -> Unit,
    onToggleMewtwoTheme: () -> Unit,
    onOpenNetworkConfig: () -> Unit
) {
    val tel = uiState.deviceTelemetry
    val deviceTitle = if (tel != null) {
        "${tel.manufacturer.uppercase()} ${tel.model}"
    } else {
        "MOTOROLA moto g24"
    }
    var switchState by remember(uiState.selectedTheme) {
        mutableStateOf(uiState.selectedTheme == KdfLaunchTheme.MEWTWO_LUX || uiState.selectedTheme == KdfLaunchTheme.ORO_PLATA)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF090810))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Mini Crown Logo + KDF-TOOLS + Device Subtitle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenDrawer() }
                    .testTag("open_drawer_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFF6A1B9A), Color(0xFF120E1E))
                            )
                        )
                        .border(1.2.dp, LuxuryGoldBorder, RoundedCornerShape(10.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.kdf_logo),
                        contentDescription = "KDF Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = KdfGold,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Serif,
                                    letterSpacing = 1.2.sp
                                )
                            ) {
                                append("KDF-T")
                            }
                            withStyle(
                                SpanStyle(
                                    color = LuxuryPurpleAccent,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = FontFamily.Serif,
                                    letterSpacing = 1.2.sp
                                )
                            ) {
                                append("OOLS")
                            }
                        },
                        fontSize = 18.sp
                    )
                    Text(
                        text = "$deviceTitle • 4.85V • v2.6.1-AutoLuX",
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = KdfSilverBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onOpenNetworkConfig() }
                    )
                }
            }

            // Right: [Chat IA] pill button + "Mewtwo Noir" + Luxury Purple/Gold Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF151221),
                    modifier = Modifier
                        .border(1.dp, LuxuryGoldBorder, RoundedCornerShape(50))
                        .clickable { onOpenChatIa() }
                        .testTag("top_chat_ia_button")
                ) {
                    Text(
                        text = "Chat IA",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = KdfGoldLight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = "Mewtwo Noir",
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Serif,
                    color = KdfGoldLight,
                    modifier = Modifier.clickable { onToggleMewtwoTheme() }
                )

                // Custom Luxury Gradient Pill Toggle (matches screenshot top-right)
                Box(
                    modifier = Modifier
                        .width(50.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF5E17EB), Color(0xFF9C27B0), Color(0xFFD4AF37))
                            )
                        )
                        .border(1.5.dp, LuxuryGoldBorder, RoundedCornerShape(50))
                        .clickable {
                            switchState = !switchState
                            onToggleMewtwoTheme()
                        }
                        .padding(horizontal = 3.dp),
                    contentAlignment = if (switchState) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, KdfGold, CircleShape)
                    )
                }
            }
        }

        // Glowing Gold-to-Purple Bottom Line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            LuxuryGoldBorder.copy(alpha = 0.3f),
                            LuxuryGoldBorder,
                            LuxuryPurpleAccent,
                            LuxuryGoldBorder.copy(alpha = 0.3f)
                        )
                    )
                )
        )
    }
}

@Composable
fun KdfCircularHudLogoGauge(
    onClickLogo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(116.dp)
            .clickable { onClickLogo() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f - 4.dp.toPx()

            // Outer glowing arc
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        LuxuryGoldBorder,
                        LuxuryPurpleAccent,
                        Color(0xFF7C4DFF),
                        LuxurySilverBorder,
                        LuxuryGoldBorder
                    )
                ),
                startAngle = -110f,
                sweepAngle = 310f,
                useCenter = false,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = Size(outerRadius * 2f, outerRadius * 2f)
            )

            // 48 Radar / Tachometer Tick Marks around the perimeter
            val tickCount = 48
            for (i in 0 until tickCount) {
                val angleDeg = i * (360f / tickCount)
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val isMajor = i % 4 == 0
                val innerR = outerRadius - if (isMajor) 9.dp.toPx() else 5.dp.toPx()
                val outerR = outerRadius - 2.dp.toPx()

                val start = Offset(
                    x = center.x + (innerR * cos(angleRad)).toFloat(),
                    y = center.y + (innerR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    x = center.x + (outerR * cos(angleRad)).toFloat(),
                    y = center.y + (outerR * sin(angleRad)).toFloat()
                )

                val tickColor = when {
                    i in 0..15 -> KdfGoldLight
                    i in 16..32 -> LuxuryPurpleAccent
                    else -> KdfSilverBright
                }

                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Bottom indicator white orb dot (as seen at 6 o'clock in the screenshot)
            val bottomAngleRad = Math.toRadians(95.0)
            val dotRadius = outerRadius - 4.dp.toPx()
            drawCircle(
                color = Color.White,
                radius = 3.5.dp.toPx(),
                center = Offset(
                    x = center.x + (dotRadius * cos(bottomAngleRad)).toFloat(),
                    y = center.y + (dotRadius * sin(bottomAngleRad)).toFloat()
                )
            )
        }

        // Inner Metallic Rounded Square containing the KDF Crown Logo
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(74.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF2B223C), Color(0xFF120E1A))
                    )
                )
                .border(
                    width = 1.8.dp,
                    brush = Brush.linearGradient(
                        listOf(KdfSilverBright, KdfGold, LuxuryPurpleAccent)
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.kdf_logo),
                contentDescription = "KDF Studio IA Crown Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }
    }
}

@Composable
fun KdfLuxuryCircuitDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val midY = size.height / 2f
        val startX = 4.dp.toPx()
        val endX = size.width - 4.dp.toPx()
        val centerX = size.width / 2f

        // Left to center line (Gold to Purple)
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(LuxuryGoldBorder, LuxuryGoldBorder, LuxuryPurpleAccent)
            ),
            start = Offset(startX, midY),
            end = Offset(centerX - 6.dp.toPx(), midY),
            strokeWidth = 1.4.dp.toPx()
        )

        // Center to right line (Purple to Gold)
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(LuxuryPurpleAccent, LuxuryGoldBorder, LuxuryGoldBorder)
            ),
            start = Offset(centerX + 6.dp.toPx(), midY),
            end = Offset(endX, midY),
            strokeWidth = 1.4.dp.toPx()
        )

        // Left & Right gold terminal dots
        drawCircle(
            color = LuxuryGoldBorder,
            radius = 2.8.dp.toPx(),
            center = Offset(startX, midY)
        )
        drawCircle(
            color = LuxuryGoldBorder,
            radius = 2.8.dp.toPx(),
            center = Offset(endX, midY)
        )

        // Center glowing orb node
        drawCircle(
            color = LuxuryPurpleAccent,
            radius = 4.5.dp.toPx(),
            center = Offset(centerX, midY)
        )
        drawCircle(
            color = Color.White,
            radius = 2.2.dp.toPx(),
            center = Offset(centerX, midY)
        )
    }
}

@Composable
fun KdfLuxuryHeroCard(
    uiState: KdfUiState,
    onOpenLogoPreview: () -> Unit,
    onOpenNetworkConfig: () -> Unit
) {
    val tel = uiState.deviceTelemetry
    val totalRam = tel?.totalRamMb ?: 3773L
    val availRam = tel?.availableRamMb ?: 1175L
    val usedRamPercent = if (totalRam > 0) {
        (((totalRam - availRam).toFloat() / totalRam.toFloat()) * 100f).toInt().coerceIn(18, 96)
    } else 68
    val freeStorage = tel?.freeStorageGb ?: 160.4f

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LuxuryCardBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.8.dp,
                brush = Brush.linearGradient(
                    listOf(LuxuryGoldBorder, LuxurySilverBorder, LuxuryGoldBorder)
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(3.dp)
            .border(
                width = 0.8.dp,
                color = LuxuryPurpleAccent.copy(alpha = 0.35f),
                shape = RoundedCornerShape(19.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Circular HUD Gauge with KDF Logo
            KdfCircularHudLogoGauge(
                onClickLogo = onOpenLogoPreview
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Right Telemetry & Status Column
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Row: KDF-TOOLS • LUX + Autonomous Pill Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = KdfGold, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                                append("KDF-TOOLS ")
                            }
                            withStyle(SpanStyle(color = LuxuryPurpleAccent, fontFamily = FontFamily.Serif)) {
                                append("• LUX")
                            }
                        },
                        fontSize = 14.sp,
                        maxLines = 1
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF4A148C),
                                        Color(0xFF7B1FA2),
                                        Color(0xFFC8A45D)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                            .clickable { onOpenNetworkConfig() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Sistema Autónomo • Chatbot & GPU Activos",
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 11.sp
                        )
                    }
                }

                // Second Row: Módulo: Smartphones | Logo PNG (Ver)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Módulo: ${uiState.selectedCategory.shortName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KdfSilverBright
                    )
                    Text(
                        text = "Logo PNG (Ver)",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = LuxuryPurpleAccent,
                        modifier = Modifier
                            .clickable { onOpenLogoPreview() }
                            .testTag("view_logo_png_button")
                    )
                }

                // Third Row: 3 Metric Boxes (RAM | STORAGE | TEMP)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HudMetricMiniCard(
                        title = "RAM",
                        mainValue = "$usedRamPercent%",
                        subValue = "${availRam}/${totalRam}MB",
                        modifier = Modifier.weight(1f)
                    )
                    HudMetricMiniCard(
                        title = "STORAGE",
                        mainValue = "${"%.1f".format(freeStorage)} GB",
                        subValue = "Libre",
                        modifier = Modifier.weight(1f)
                    )
                    HudMetricMiniCard(
                        title = "TEMP",
                        mainValue = "34.0°C",
                        subValue = "Núcleo",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudMetricMiniCard(
    title: String,
    mainValue: String,
    subValue: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0B0A13),
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Text(
                text = title,
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = KdfGold
            )
            Text(
                text = mainValue,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = subValue,
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace,
                color = KdfSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun KdfRunShReloadCard(
    onRunReloadScript: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = LuxuryCardBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.6.dp,
                brush = Brush.horizontalGradient(
                    listOf(LuxuryGoldBorder, LuxurySilverBorder, LuxuryGoldBorder)
                ),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = KdfGold, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                            append("SIDEBAR KDF-LUX & RE")
                        }
                        withStyle(SpanStyle(color = LuxuryPurpleAccent, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                            append("CARGA ./RUN.SH")
                        }
                    },
                    fontSize = 13.5.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "6 categorías en barra lateral + 🛠 Herramientas de mantenimiento justo debajo.",
                    fontSize = 11.sp,
                    color = KdfSilverBright,
                    lineHeight = 14.sp
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Glowing Purple-Gold Pill Button: ▶ ./run.sh (Recargar UI)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF4A148C),
                                Color(0xFF7B1FA2),
                                Color(0xFF3B1B68)
                            )
                        )
                    )
                    .border(1.5.dp, LuxuryGoldBorder, RoundedCornerShape(50))
                    .clickable { onRunReloadScript() }
                    .testTag("reload_run_sh_button")
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "▶",
                        color = KdfGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "./run.sh (Recargar UI)",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun KdfSixCategoriesMatrixCard(
    categories: List<DeviceCategory>,
    selectedCategory: DeviceCategory,
    onSelectCategory: (DeviceCategory) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LuxuryCardBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.8.dp,
                brush = Brush.linearGradient(
                    listOf(LuxuryGoldBorder, LuxurySilverBorder, LuxuryGoldBorder)
                ),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = KdfGold, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                            append("SIDEBAR → MÓDULOS POR ")
                        }
                        withStyle(SpanStyle(color = LuxuryPurpleAccent, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                            append("DISPOSITIVO ")
                        }
                        withStyle(SpanStyle(color = KdfGoldLight, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                            append("(6 CATEGORÍAS)")
                        }
                    },
                    fontSize = 12.5.sp,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "adb / fastboot",
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = LuxuryPurpleAccent
                )
            }

            KdfLuxuryCircuitDivider()

            // 2 Rows x 3 Columns Grid of the 6 Categories
            val chunked = categories.chunked(3)
            chunked.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { category ->
                        val isSelected = category.id == selectedCategory.id
                        KdfLuxuryCategoryTile(
                            category = category,
                            isSelected = isSelected,
                            onClick = { onSelectCategory(category) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chip_category_${category.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KdfLuxuryCategoryTile(
    category: DeviceCategory,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) LuxuryTileActiveBg else LuxuryTileInactiveBg,
        modifier = modifier
            .border(
                width = if (isSelected) 1.6.dp else 1.dp,
                color = if (isSelected) LuxuryGoldBorder else LuxurySilverBorder.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            // 3D Metallic Gold & Silver Ring Icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(KdfGoldLight, KdfSilverBright, KdfGold, KdfSilverDark)
                        )
                    )
                    .padding(3.5.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color(0xFF1F1135) else Color(0xFF0E0D16))
                    .border(
                        1.dp,
                        if (isSelected) LuxuryPurpleAccent else KdfSilver.copy(alpha = 0.4f),
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = categoryIcon(category.id),
                    contentDescription = category.shortName,
                    tint = if (isSelected) LuxuryPurpleAccent else Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = category.shortName,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) KdfGoldLight else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = category.id,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
                color = if (isSelected) LuxuryPurpleAccent else KdfSilver,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KdfActiveMatrixCategoryCard(
    uiState: KdfUiState,
    onSelectBrand: (String) -> Unit,
    onSelectProcessor: (String) -> Unit,
    onRunCategoryScript: (ScriptModule) -> Unit
) {
    val cat = uiState.selectedCategory

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LuxuryCardBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.8.dp,
                brush = Brush.linearGradient(
                    listOf(LuxuryGoldBorder, LuxurySilverBorder, LuxuryGoldBorder)
                ),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = KdfGold, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                        append("MATRIZ ACTIVA: ")
                    }
                    withStyle(SpanStyle(color = LuxuryPurpleAccent, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                        append(cat.shortName.uppercase())
                    }
                },
                fontSize = 15.sp
            )

            Text(
                text = cat.description,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.92f),
                lineHeight = 16.sp
            )

            Text(
                text = "Ruta Config: ${cat.configPath}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = KdfGold
            )

            // Marcas Soportadas (brands):
            Text(
                text = "Marcas Soportadas (brands):",
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cat.brands.forEach { brand ->
                    val selected = uiState.selectedBrand == brand
                    LuxurySelectablePillChip(
                        text = brand,
                        selected = selected,
                        onClick = { onSelectBrand(brand) }
                    )
                }
            }

            // Arquitectura SoC / Procesadores (processors):
            Text(
                text = "Arquitectura SoC / Procesadores (processors):",
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cat.processors.forEach { proc ->
                    val selected = uiState.selectedProcessor == proc
                    LuxurySelectablePillChip(
                        text = proc,
                        selected = selected,
                        onClick = { onSelectProcessor(proc) }
                    )
                }
            }

            KdfLuxuryCircuitDivider()

            Text(
                text = "Scripts del Módulo de Dispositivo (Ejecución Directa):",
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = KdfGold
            )

            // Gold-Bordered Metallic Pill Buttons for Scripts (exact layout from screenshot)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                cat.scripts.forEach { script ->
                    LuxuryScriptPillButton(
                        scriptName = script.fileName,
                        onClick = { onRunCategoryScript(script) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LuxurySelectablePillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) LuxuryPurpleDeepFill else Color(0xFF12111C),
        modifier = Modifier
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) LuxuryGoldBorder else Color.White.copy(alpha = 0.65f),
                shape = RoundedCornerShape(50)
            )
            .clickable { onClick() }
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) KdfGoldLight else Color.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun LuxuryScriptPillButton(
    scriptName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF231F32),
                        Color(0xFF171523),
                        Color(0xFF282238)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(
                    listOf(KdfGold, KdfSilverBright, KdfGold)
                ),
                shape = RoundedCornerShape(50)
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "▶",
                fontSize = 11.sp,
                color = KdfGold,
                fontWeight = FontWeight.Black
            )
            Text(
                text = scriptName,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = KdfGoldLight
            )
        }
    }
}

@Composable
fun KdfSixTabBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val tabs = listOf(
        Triple(0, "Inicio", Icons.Default.GridView),
        Triple(1, "Diagnóstico", Icons.Default.PermDeviceInformation),
        Triple(2, "Herramientas", Icons.Default.Build),
        Triple(3, "Visual & GPU", Icons.Default.Hd),
        Triple(4, "Fondo", Icons.Default.Palette),
        Triple(5, "Scripts & IA", Icons.Default.Code)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0912))
            .navigationBarsPadding()
    ) {
        // Top glowing gold-silver border line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            LuxuryGoldBorder.copy(alpha = 0.5f),
                            LuxuryGoldBorder,
                            LuxuryPurpleAccent,
                            LuxuryGoldBorder
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (index, label, icon) ->
                val selected = selectedTab == index
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) Color(0xFF28193D) else Color.Transparent
                        )
                        .then(
                            if (selected) {
                                Modifier.border(1.4.dp, LuxuryGoldBorder, RoundedCornerShape(14.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelectTab(index) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag("bottom_nav_tab_$index")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) KdfGold else KdfSilver,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (selected) KdfGoldLight else KdfSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KdfLogoPngPreviewDialog(
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = LuxuryCardBg,
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, LuxuryGoldBorder, RoundedCornerShape(24.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "A&O • KDF STUDIO IA (LOGO PNG)",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = KdfGold
                )

                KdfCircularHudLogoGauge(
                    onClickLogo = {},
                    modifier = Modifier.size(160.dp)
                )

                Text(
                    text = "Icono PNG recortado de alta precisión • Paleta Dorado Imperial (#FFD700), Plata Metálica (#E0E0E8), Negro Obsidiana (#090810) y Morado Mewtwo (#8A2BE2).",
                    fontSize = 12.sp,
                    color = KdfSilverBright,
                    textAlign = TextAlign.Center
                )

                KdfGoldSilverButton(
                    text = "Cerrar Vista PNG",
                    icon = Icons.Default.Check,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun KdfHerramientasTab(
    uiState: KdfUiState,
    onTriggerOperation: (com.example.model.UtilityOperation) -> Unit,
    onInspectScript: (String) -> Unit,
    onSelectFunc3Platform: (String) -> Unit,
    onSelectFunc3Operation: (com.example.model.Func3RepairOperation) -> Unit,
    onUpdateFunc3Command: (String) -> Unit,
    onExecuteFunc3: () -> Unit,
    onVerifyPermissions: () -> Unit,
    onExportZip: () -> Unit
) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = LuxuryCardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.8.dp, LuxuryGoldBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🛠 HERRAMIENTAS DE MANTENIMIENTO & UTILIDAD",
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            color = KdfGold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "5 Módulos Universales",
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = KdfGoldLight
                        )
                    }
                    KdfLuxuryCircuitDivider()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KdfSilverGoldButton(
                            text = "Verificar Permisos",
                            icon = Icons.Default.VerifiedUser,
                            onClick = onVerifyPermissions,
                            height = 42.dp,
                            modifier = Modifier.weight(1f)
                        )
                        KdfGoldSilverButton(
                            text = "Empaquetar kdf-tool.zip",
                            icon = Icons.Default.FolderZip,
                            onClick = onExportZip,
                            height = 42.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Laboratorio USB Función 3 sin restricciones
        item {
            Func3UsbRepairLaboratoryCard(
                uiState = uiState,
                onSelectPlatform = onSelectFunc3Platform,
                onSelectOperation = onSelectFunc3Operation,
                onUpdateCommand = onUpdateFunc3Command,
                onExecuteFunc3 = onExecuteFunc3
            )
        }

        // Las 5 tarjetas de herramientas universales
        com.example.model.KdfRepositoryData.utilityOperations.forEach { op ->
            item(key = op.id) {
                LuxuryOperationCard(
                    operation = op,
                    onExecute = { onTriggerOperation(op) },
                    onViewScript = { onInspectScript(op.scriptPath) }
                )
            }
        }
    }
}

@Composable
fun LuxuryOperationCard(
    operation: com.example.model.UtilityOperation,
    onExecute: () -> Unit,
    onViewScript: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = LuxuryCardBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.6.dp,
                brush = Brush.horizontalGradient(
                    listOf(LuxuryGoldBorder, LuxurySilverBorder, LuxuryGoldBorder)
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("op_card_${operation.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(KdfGoldLight, KdfSilverBright, KdfGold)
                                )
                            )
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E1233))
                    ) {
                        Icon(
                            imageVector = operationIcon(operation.id),
                            contentDescription = operation.visibleName,
                            tint = KdfGoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = operation.visibleName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = KdfGoldLight
                        )
                        Text(
                            text = "${operation.internalName} • ${operation.scriptPath}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = LuxuryPurpleAccent
                        )
                    }
                }
            }

            Text(
                text = operation.description,
                fontSize = 12.sp,
                color = KdfSilverBright
            )

            Text(
                text = "Config: ${operation.configKey} • Permisos: ${operation.requiredPermissions}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = KdfGold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KdfSilverGoldButton(
                    text = "Ver Script .sh",
                    icon = Icons.Default.Code,
                    onClick = onViewScript,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                )
                KdfGoldSilverButton(
                    text = "Ejecutar",
                    icon = Icons.Default.PlayArrow,
                    onClick = onExecute,
                    height = 42.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("execute_btn_${operation.id}")
                )
            }
        }
    }
}

@Composable
fun KdfVisualAndGpuTab(
    uiState: KdfUiState,
    onOpenLogoPreview: () -> Unit,
    onOpenNetworkConfig: () -> Unit,
    onSelectLocalAiModel: (String) -> Unit,
    onVerifyFunc5AndDns: () -> Unit
) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        item {
            KdfLuxuryHeroCard(
                uiState = uiState,
                onOpenLogoPreview = onOpenLogoPreview,
                onOpenNetworkConfig = onOpenNetworkConfig
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = LuxuryCardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.8.dp, LuxuryGoldBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "⚡ MOTOR VISUAL 3D, GPU & ORQUESTADOR :8888 / :4250",
                        fontSize = 13.5.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = KdfGold
                    )
                    KdfLuxuryCircuitDivider()
                    Text(
                        text = "• ID de Aplicación (X-KDF-App): ${com.example.model.KdfRepositoryData.KDF_APP_ID}\n" +
                            "• Llave Maestra (X-KDF-Token): ${com.example.model.KdfRepositoryData.KDF_MASTER_TOKEN}\n" +
                            "• Endpoint Activo: ${uiState.activeNetworkUrl} (${uiState.activeNetworkLabel})\n" +
                            "• DNS Interno Activo: ${com.example.model.KdfRepositoryData.ADGUARD_DNS_PRIMARY} y ${com.example.model.KdfRepositoryData.ADGUARD_DNS_SECONDARY} (AdGuard DNS)\n" +
                            "• Puerto Interno IAs Locales: :${com.example.model.KdfRepositoryData.INTERNAL_AI_PORT} (${uiState.activeLocalAiModelId})",
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = KdfSilverBright,
                        lineHeight = 17.sp
                    )

                    Text(
                        text = "Modelo IA Activo en Puerto :4250:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = KdfGoldLight
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.model.KdfRepositoryData.localAiModels.forEach { model ->
                            LuxurySelectablePillChip(
                                text = "${model.id} (${model.name})",
                                selected = uiState.activeLocalAiModelId == model.id,
                                onClick = { onSelectLocalAiModel(model.id) }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KdfSilverGoldButton(
                            text = "Red Multi-Enlace :8888",
                            icon = Icons.Default.Router,
                            onClick = onOpenNetworkConfig,
                            height = 42.dp,
                            modifier = Modifier.weight(1f)
                        )
                        KdfGoldSilverButton(
                            text = "Verificar DNS & Func5",
                            icon = Icons.Default.Shield,
                            onClick = onVerifyFunc5AndDns,
                            height = 42.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KdfFondoThemesTab(
    uiState: KdfUiState,
    onSelectTheme: (KdfLaunchTheme) -> Unit,
    onToggleAutoTts: (Boolean) -> Unit,
    onOpenLogoPreview: () -> Unit
) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = LuxuryCardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.8.dp, LuxuryGoldBorder, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "🎨 TEMAS DE LAUNCH KDF & FONDO MEWTWO NOIR",
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = KdfGold
                    )
                    Text(
                        text = "Personaliza el acabado metálico Dorado, Plateado, Negro Obsidiana y Morado Mewtwo de KDF-Tools Versión Completa.",
                        fontSize = 12.sp,
                        color = KdfSilverBright
                    )
                    KdfLuxuryCircuitDivider()

                    KdfLaunchTheme.entries.forEach { theme ->
                        val selected = uiState.selectedTheme == theme
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) LuxuryTileActiveBg else LuxuryTileInactiveBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (selected) 1.8.dp else 1.dp,
                                    color = if (selected) LuxuryGoldBorder else LuxurySilverBorder.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onSelectTheme(theme) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = theme.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) KdfGoldLight else Color.White
                                    )
                                    Text(
                                        text = theme.subtitle,
                                        fontSize = 11.sp,
                                        color = KdfSilverBright
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Activo",
                                        tint = KdfGold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🔊 Lectura Automática por Voz (TTS es-MX)",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Switch(
                            checked = uiState.autoTtsEnabled,
                            onCheckedChange = onToggleAutoTts
                        )
                    }

                    KdfGoldSilverButton(
                        text = "Ver Logo PNG Recortado (A&O KDF Studio)",
                        icon = Icons.Default.Image,
                        onClick = onOpenLogoPreview,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
