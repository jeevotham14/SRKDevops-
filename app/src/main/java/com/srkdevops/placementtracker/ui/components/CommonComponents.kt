package com.srkdevops.placementtracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srkdevops.placementtracker.ui.model.InterviewStatus
import com.srkdevops.placementtracker.ui.theme.BlueAccent
import com.srkdevops.placementtracker.ui.theme.BlueSoft
import com.srkdevops.placementtracker.ui.theme.CardBorder
import com.srkdevops.placementtracker.ui.theme.CardWhite
import com.srkdevops.placementtracker.ui.theme.GreenAccent
import com.srkdevops.placementtracker.ui.theme.GreenSoft
import com.srkdevops.placementtracker.ui.theme.IndigoPrimary
import com.srkdevops.placementtracker.ui.theme.InputBackground
import com.srkdevops.placementtracker.ui.theme.InputBorder
import com.srkdevops.placementtracker.ui.theme.OrangeAccent
import com.srkdevops.placementtracker.ui.theme.OrangeSoft
import com.srkdevops.placementtracker.ui.theme.PurpleAccent
import com.srkdevops.placementtracker.ui.theme.PurpleSoft
import com.srkdevops.placementtracker.ui.theme.RedAccent
import com.srkdevops.placementtracker.ui.theme.TextMuted
import com.srkdevops.placementtracker.ui.theme.TextPrimary
import com.srkdevops.placementtracker.ui.theme.TextSecondary

/**
 * Custom drawn Cloud + Infinity DevOps logo matching the SRK DevOps Team branding.
 */
@Composable
fun CloudInfinityLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val cloudPath = Path().apply {
            moveTo(w * 0.25f, h * 0.72f)
            cubicTo(w * 0.10f, h * 0.72f, w * 0.06f, h * 0.56f, w * 0.16f, h * 0.48f)
            cubicTo(w * 0.14f, h * 0.30f, w * 0.34f, h * 0.20f, w * 0.48f, h * 0.30f)
            cubicTo(w * 0.58f, h * 0.18f, w * 0.80f, h * 0.24f, w * 0.80f, h * 0.44f)
            cubicTo(w * 0.94f, h * 0.47f, w * 0.94f, h * 0.72f, w * 0.76f, h * 0.72f)
            close()
        }

        drawPath(
            path = cloudPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF38BDF8), Color(0xFF6366F1)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
        )

        val infinityPath = Path().apply {
            moveTo(w * 0.35f, h * 0.54f)
            cubicTo(w * 0.28f, h * 0.44f, w * 0.42f, h * 0.40f, w * 0.50f, h * 0.52f)
            cubicTo(w * 0.58f, h * 0.64f, w * 0.72f, h * 0.60f, w * 0.65f, h * 0.50f)
            cubicTo(w * 0.60f, h * 0.43f, w * 0.52f, h * 0.48f, w * 0.50f, h * 0.52f)
            cubicTo(w * 0.48f, h * 0.56f, w * 0.40f, h * 0.62f, w * 0.35f, h * 0.54f)
        }

        drawPath(
            path = infinityPath,
            color = Color(0xFF7DD3FC),
            style = Stroke(width = w * 0.065f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun KpiStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier
            .height(88.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = title,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = value,
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SearchInputField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                color = TextMuted,
                fontSize = 14.sp
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = TextMuted
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CardWhite,
            unfocusedContainerColor = CardWhite,
            focusedBorderColor = IndigoPrimary,
            unfocusedBorderColor = InputBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun CompanyBadge(
    companyName: String,
    size: Dp = 48.dp
) {
    val (bg, fg) = when (companyName.lowercase()) {
        "infosys" -> BlueSoft to BlueAccent
        "mphasis" -> PurpleSoft to PurpleAccent
        "evertz" -> GreenSoft to GreenAccent
        "nokia" -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
        else -> OrangeSoft to OrangeAccent
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = companyName.take(7),
                color = fg,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatusPill(status: InterviewStatus) {
    val (bg, fg) = when (status) {
        InterviewStatus.SCHEDULED -> BlueSoft to BlueAccent
        InterviewStatus.COMPLETED -> PurpleSoft to PurpleAccent
        InterviewStatus.FEEDBACK_PENDING -> OrangeSoft to OrangeAccent
        InterviewStatus.SELECTED -> GreenSoft to GreenAccent
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = status.label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
fun LabeledFormField(
    label: String,
    required: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    readOnly: Boolean = false,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = buildAnnotatedString {
                append(label)
                if (required) {
                    append(" ")
                    withStyle(SpanStyle(color = RedAccent)) {
                        append("*")
                    }
                }
            },
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            placeholder = {
                if (placeholder.isNotEmpty()) {
                    Text(placeholder, color = TextMuted, fontSize = 14.sp)
                }
            },
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardWhite,
                unfocusedContainerColor = InputBackground,
                focusedBorderColor = IndigoPrimary,
                unfocusedBorderColor = InputBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            trailingIcon = if (trailingIcon != null) {
                {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(enabled = onTrailingClick != null) {
                                onTrailingClick?.invoke()
                            }
                    )
                }
            } else null,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun LabeledDropdownField(
    label: String,
    required: Boolean,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = buildAnnotatedString {
                append(label)
                if (required) {
                    append(" ")
                    withStyle(SpanStyle(color = RedAccent)) {
                        append("*")
                    }
                }
            },
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = InputBackground,
                border = BorderStroke(1.dp, InputBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedValue,
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select $label",
                        tint = TextSecondary
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(CardWhite)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, color = TextPrimary) },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FeedbackDot(
    feedback: String,
    size: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    val dotColor = feedbackDotColor(feedback)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(dotColor)
    )
}

fun feedbackDotColor(feedback: String): Color {
    val text = feedback.trim().lowercase()
    if (text.isEmpty()) return BlueAccent

    val negativeKeywords = listOf(
        "negative",
        "not positive",
        "reject",
        "failed",
        "fail",
        "not selected",
        "declined",
        "dropped",
        "poor"
    )
    if (negativeKeywords.any { text.contains(it) }) {
        return RedAccent
    }

    val positiveKeywords = listOf(
        "positive",
        "selected",
        "cleared",
        "passed",
        "offer",
        "hired",
        "shortlisted",
        "strong",
        "good"
    )
    if (positiveKeywords.any { text.contains(it) }) {
        return GreenAccent
    }

    return BlueAccent
}

@Composable
fun InitialAvatar(
    initials: String,
    bgColor: Color,
    textColor: Color,
    size: Dp = 44.dp,
    fontSizeSp: Int = 17
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = textColor,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
