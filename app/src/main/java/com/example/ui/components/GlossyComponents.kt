package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.OFFICIAL_FACEBOOK_URL
import com.example.services.SystemPermissionHelper
import com.example.ui.theme.NoorDeepPurple
import com.example.ui.theme.NoorElectricViolet
import com.example.ui.theme.NoorLavender
import com.example.ui.theme.NoorLightLavender
import com.example.ui.theme.NoorPrimaryPurple
import com.example.ui.theme.NoorWhite

/**
 * Ambient radial purple/lavender atmospheric background fitting NOOR's 3D glossy aesthetic.
 */
@Composable
fun NoorAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val topGlow = if (isDark) NoorElectricViolet.copy(alpha = 0.28f) else NoorLavender.copy(alpha = 0.35f)
    val baseBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(topGlow, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.06f),
                        radius = size.width * 0.8f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (isDark) NoorPrimaryPurple else NoorLightLavender).copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.1f, size.height * 0.35f),
                        radius = size.width * 0.7f
                    )
                )
            }
    ) {
        content()
    }
}

/**
 * Signature NOOR glossy glass card with subtle bevel highlight and purple shadow.
 */
@Composable
fun GlossyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    accentGradient: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val shape = RoundedCornerShape(22.dp)
    val borderBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(NoorLavender.copy(alpha = 0.36f), Color.White.copy(alpha = 0.06f))
        } else {
            listOf(NoorLavender.copy(alpha = 0.55f), Color.White.copy(alpha = 0.9f))
        }
    )
    val bgBrush = when {
        accentGradient -> Brush.linearGradient(
            colors = listOf(NoorPrimaryPurple, Color(0xFF39237B), NoorDeepPurple)
        )
        isDark -> Brush.verticalGradient(
            colors = listOf(Color(0xFF23164B).copy(alpha = 0.94f), Color(0xFF170F34).copy(alpha = 0.94f))
        )
        else -> Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.98f), Color(0xFFF3EEFF).copy(alpha = 0.95f))
        )
    }

    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(clickableModifier)
            .padding(16.dp)
    ) {
        Column(content = content)
    }
}

/**
 * Premium 3D glossy purple/lavender rounded icon badge with top specular highlight.
 */
@Composable
fun GlossyFeatureIcon(
    icon: ImageVector,
    contentDescription: String?,
    size: Dp = 44.dp,
    tintStart: Color = NoorLavender,
    tintEnd: Color = NoorElectricViolet,
    iconTint: Color = NoorWhite
) {
    val corner = (size.value * 0.32f).dp
    val shape = RoundedCornerShape(corner)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(tintStart, tintEnd, NoorPrimaryPurple),
                    start = Offset.Zero,
                    end = Offset(100f, 100f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.6f), Color.Transparent)
                ),
                shape = shape
            )
    ) {
        // Specular top gloss
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.75f)
                .height(size * 0.24f)
                .padding(top = 3.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
                    )
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

/**
 * Official supplied NOOR rounded-square logo preserving exact proportions and glow.
 */
@Composable
fun NoorLogoImage(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.noor_logo),
        contentDescription = "NOOR official logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.24f))
            .border(
                1.dp,
                Brush.linearGradient(listOf(NoorLavender.copy(alpha = 0.7f), NoorElectricViolet.copy(alpha = 0.3f))),
                RoundedCornerShape(size * 0.24f)
            )
    )
}

@Composable
fun StatusPill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (active) Color(0xFF3AD29F).copy(alpha = 0.18f) else Color(0xFFFFB74D).copy(alpha = 0.18f)
    val fg = if (active) Color(0xFF3AD29F) else Color(0xFFFFB74D)
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

/**
 * MANDATORY Developer Credit Row (Part 21):
 * Exact arrangement: [SMALL CIRCULAR ORIGINAL PHOTO] Developer Mohammad Zihad
 * Thin, clean font, subtle, elegant, entire row clickable opening official Facebook URL.
 */
@Composable
fun DeveloperCreditRow(
    developerName: String = "Mohammad Zihad",
    facebookUrl: String = OFFICIAL_FACEBOOK_URL,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                SystemPermissionHelper.openExternalUrl(context, facebookUrl)
            }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("developer_credit_row")
    ) {
        Image(
            painter = painterResource(id = R.drawable.developer_zihad),
            contentDescription = "Developer $developerName",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(0.8.dp, NoorLavender.copy(alpha = 0.65f), CircleShape)
                .testTag("developer_credit_photo")
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Developer $developerName",
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("developer_credit_name")
        )
    }
}
