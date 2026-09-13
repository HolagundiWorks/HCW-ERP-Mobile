package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CarbonBlue10
import com.example.ui.theme.CarbonBlue60
import com.example.ui.theme.CarbonBlue70
import com.example.ui.theme.CarbonGray10
import com.example.ui.theme.CarbonGray100
import com.example.ui.theme.CarbonGray20
import com.example.ui.theme.CarbonGray30
import com.example.ui.theme.CarbonGray50
import com.example.ui.theme.CarbonGray60
import com.example.ui.theme.CarbonGray70
import com.example.ui.theme.CarbonGray80
import com.example.ui.theme.CarbonGreen10
import com.example.ui.theme.CarbonGreen50
import com.example.ui.theme.CarbonOrange10
import com.example.ui.theme.CarbonOrange40
import com.example.ui.theme.CarbonRed10
import com.example.ui.theme.CarbonRed60
import com.example.ui.theme.CarbonWhite

/**
 * IBM Carbon Design System Tile (Square 0dp corner, 1px border, flat white surface)
 */
@Composable
fun CarbonTile(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CarbonWhite, RectangleShape)
            .border(BorderStroke(1.dp, CarbonGray20), RectangleShape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        if (accentColor != null) {
            // Carbon top accent bar (3px height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (accentColor != null) 14.dp else 16.dp)
        ) {
            content()
        }
    }
}

/**
 * IBM Carbon Tag (Rectangular status badge with high-contrast type and subtle background)
 */
enum class CarbonTagType {
    BLUE, GREEN, RED, ORANGE, GRAY, PURPLE
}

@Composable
fun CarbonTag(
    text: String,
    type: CarbonTagType = CarbonTagType.GRAY,
    modifier: Modifier = Modifier
) {
    val (bg, textColor) = when (type) {
        CarbonTagType.BLUE -> Pair(CarbonBlue10, CarbonBlue70)
        CarbonTagType.GREEN -> Pair(CarbonGreen10, CarbonGreen50)
        CarbonTagType.RED -> Pair(CarbonRed10, CarbonRed60)
        CarbonTagType.ORANGE -> Pair(CarbonOrange10, CarbonOrange40)
        CarbonTagType.GRAY -> Pair(CarbonGray10, CarbonGray70)
        CarbonTagType.PURPLE -> Pair(Color(0xFFF6F2FF), Color(0xFF6929C4))
    }

    Surface(
        shape = RectangleShape,
        color = bg,
        modifier = modifier
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            letterSpacing = 0.3.sp
        )
    }
}

/**
 * IBM Carbon Primary Button (Flat sharp rectangle, Carbon Blue 60 #0F62FE, 48dp height)
 */
@Composable
fun CarbonPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    danger: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RectangleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (danger) CarbonRed60 else CarbonBlue60,
            contentColor = CarbonWhite,
            disabledContainerColor = CarbonGray20,
            disabledContentColor = CarbonGray50
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

/**
 * IBM Carbon Secondary / Tertiary Button (Sharp 1px outline or flat dark secondary)
 */
@Composable
fun CarbonSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        shape = RectangleShape,
        border = BorderStroke(1.dp, CarbonGray80),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = CarbonGray100
        ),
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = CarbonGray80)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
                color = CarbonGray100
            )
        }
    }
}

/**
 * IBM Carbon KPI Metric Tile
 */
@Composable
fun CarbonMetricTile(
    label: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    CarbonTile(
        modifier = modifier,
        accentColor = accentColor,
        onClick = onClick
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CarbonGray60,
                    letterSpacing = 0.6.sp
                )
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor ?: CarbonBlue60,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = CarbonGray100,
                fontFamily = FontFamily.Monospace
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = CarbonGray50
                )
            }
        }
    }
}

/**
 * Carbon Section Header
 */
@Composable
fun CarbonSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = CarbonGray100,
                letterSpacing = (-0.1).sp
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = CarbonGray60
                )
            }
        }
        if (action != null) {
            action()
        }
    }
}
