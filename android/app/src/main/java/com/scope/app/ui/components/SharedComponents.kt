package com.scope.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.scope.app.ui.theme.ScopeColors
import com.scope.app.util.ColorUtils
import kotlin.math.roundToInt

@Composable
fun BrandLogo(modifier: Modifier = Modifier, textSize: Int = 22) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .liquidGlass(
                    cornerRadius = 13.dp,
                    bevel = 14.dp,
                    tintColor = ScopeColors.GlassMaterialBg,
                    accentColor = ScopeColors.Indigo500,
                    chromatic = true,
                    elevation = 10.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = "Scope logo",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = "Scope",
            color = Color.White,
            fontSize = textSize.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.3).sp
        )
    }
}

@Composable
fun AmbientBackground(modifier: Modifier = Modifier, dimmed: Boolean = false) {
    LiquidGlassAmbientBackdrop(modifier = modifier, dimmed = dimmed)
}

@Composable
fun DonutProgress(
    percentage: Int,
    color: Color,
    size: Dp = 100.dp,
    strokeWidth: Dp = 8.dp,
    centerContent: @Composable () -> Unit = {}
) {
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mounted = true }
    val target = if (mounted) percentage.coerceIn(0, 100).toFloat() else 0f
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "donut"
    )

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            // Glassy recessed track ring
            drawArc(
                color = Color.White.copy(alpha = 0.09f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx)
            )
            // Luminous progress arc with subtle outer bloom
            if (animated > 0f) {
                val sweep = (animated / 100f) * 360f
                drawArc(
                    color = color.copy(alpha = 0.25f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx + 5f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScopeColorPicker(
    selectedColor: String,
    onSelect: (String) -> Unit,
    subjectName: String
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    val contrast = remember(selectedColor) { ColorUtils.contrastRatio(selectedColor) }
    val isPoorContrast = selectedColor.startsWith("#") && selectedColor.length == 7 && contrast < 3.0
    val suggestedFix = remember(selectedColor, isPoorContrast) {
        if (isPoorContrast) ColorUtils.findReadableColor(selectedColor) else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SUBJECT COLOR",
                color = ScopeColors.Slate400,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Row(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 10.dp,
                        bevel = 10.dp,
                        tintColor = ScopeColors.Indigo500.copy(alpha = 0.20f),
                        accentColor = ScopeColors.Indigo400,
                        elevation = 4.dp
                    )
                    .clickable { onSelect(ColorUtils.suggestColor(subjectName)) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = ScopeColors.Indigo200,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "SUGGEST",
                    color = ScopeColors.Indigo200,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ColorUtils.PRESETS.forEach { hex ->
                val isSelected = selectedColor.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 34.dp else 32.dp)
                        .clip(CircleShape)
                        .background(ColorUtils.parseHexColor(hex))
                        .then(
                            if (isSelected) Modifier.border(2.5.dp, Color.White, CircleShape)
                            else Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        )
                        .clickable { onSelect(hex) }
                )
            }
            val isCustom = ColorUtils.PRESETS.none { it.equals(selectedColor, ignoreCase = true) }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .liquidGlass(
                        cornerRadius = 16.dp,
                        bevel = 12.dp,
                        tintColor = if (isCustom) ColorUtils.parseHexColor(selectedColor) else ScopeColors.GlassMaterialBg,
                        elevation = 4.dp
                    )
                    .clickable { showCustomDialog = true },
                contentAlignment = Alignment.Center
            ) {
                if (!isCustom) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Custom color",
                        tint = ScopeColors.Slate200,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("HEX", color = ScopeColors.Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = selectedColor.uppercase(),
                onValueChange = { value ->
                    val cleaned = value.trim()
                    if (cleaned.length <= 7) onSelect(cleaned)
                },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = Color.White,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Black.copy(alpha = 0.28f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.22f),
                    focusedBorderColor = Color.White.copy(alpha = 0.45f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.width(120.dp)
            )
        }

        if (isPoorContrast && suggestedFix != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        cornerRadius = 16.dp,
                        bevel = 14.dp,
                        tintColor = Color(0xFF78350F).copy(alpha = 0.30f),
                        accentColor = ScopeColors.Amber500,
                        elevation = 6.dp
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Rounded.Warning, null, tint = ScopeColors.Amber400, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Low Visibility Warning", color = ScopeColors.Amber200, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "This color is too dark. It may be hard to see against the dashboard background.",
                        color = ScopeColors.Amber200.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Row(
                        modifier = Modifier
                            .liquidGlass(
                                cornerRadius = 10.dp,
                                bevel = 10.dp,
                                tintColor = ScopeColors.Amber500.copy(alpha = 0.24f),
                                elevation = 4.dp
                            )
                            .clickable { onSelect(suggestedFix) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, null, tint = ScopeColors.Amber200, modifier = Modifier.size(14.dp))
                        Text("Auto-fix to $suggestedFix", color = ScopeColors.Amber200, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        val current = ColorUtils.parseHexColor(selectedColor)
        var r by remember { mutableFloatStateOf(current.red * 255f) }
        var g by remember { mutableFloatStateOf(current.green * 255f) }
        var b by remember { mutableFloatStateOf(current.blue * 255f) }
        val previewHex = String.format("#%02x%02x%02x", r.roundToInt(), g.roundToInt(), b.roundToInt())

        Dialog(onDismissRequest = { showCustomDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        cornerRadius = 28.dp,
                        bevel = 22.dp,
                        tintColor = ScopeColors.GlassMaterialBgStrong,
                        chromatic = true,
                        elevation = 20.dp
                    )
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Custom Color", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .liquidGlass(
                            cornerRadius = 16.dp,
                            bevel = 14.dp,
                            tintColor = Color(r.roundToInt(), g.roundToInt(), b.roundToInt()),
                            elevation = 6.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(previewHex.uppercase(), color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Text("Red (${r.roundToInt()})", color = ScopeColors.Red300, fontSize = 12.sp)
                Slider(value = r, onValueChange = { r = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = ScopeColors.Red500))
                Text("Green (${g.roundToInt()})", color = ScopeColors.Green300, fontSize = 12.sp)
                Slider(value = g, onValueChange = { g = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = ScopeColors.Green500))
                Text("Blue (${b.roundToInt()})", color = ScopeColors.Blue400, fontSize = 12.sp)
                Slider(value = b, onValueChange = { b = it }, valueRange = 0f..255f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = ScopeColors.Blue500))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showCustomDialog = false }) { Text("Cancel", color = ScopeColors.Slate300) }
                    TextButton(onClick = {
                        onSelect(previewHex)
                        showCustomDialog = false
                    }) { Text("Apply", color = ScopeColors.Indigo200, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
