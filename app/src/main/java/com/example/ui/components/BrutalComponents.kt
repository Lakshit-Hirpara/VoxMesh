package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PaperCanvas
import com.example.ui.theme.PureWhite

/**
 * Tactile Neo-Brutalist card with crisp Apple-rounded corners, obsidian ink border,
 * and solid offset hard shadow (inspired by Screenshot 2).
 */
@Composable
fun BrutalCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = PureWhite,
    borderColor: Color = InkBlack,
    shadowColor: Color = InkBlack,
    cornerRadius: Dp = 22.dp,
    borderWidth: Dp = 1.5.dp,
    shadowOffset: Dp = 3.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (onClick != null && pressed) shadowOffset else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 550f),
        label = "card_press",
    )

    Box(modifier = modifier) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .clip(shape)
                    .background(shadowColor),
            )
        }
        val clickableMod = if (onClick != null) {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
        } else Modifier

        Box(
            modifier = Modifier
                .offset(x = shift, y = shift)
                .clip(shape)
                .background(backgroundColor)
                .border(borderWidth, borderColor, shape)
                .then(clickableMod),
            content = content,
        )
    }
}

/**
 * Physical Neo-Brutalist pill/capsule button with tactile press-down animation.
 */
@Composable
fun BrutalPillButton(
    modifier: Modifier = Modifier,
    backgroundColor: Color = PureWhite,
    borderColor: Color = InkBlack,
    shadowColor: Color = InkBlack,
    shadowOffset: Dp = 3.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift by animateDpAsState(
        targetValue = if (pressed) shadowOffset else 0.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "btn_press",
    )

    Box(modifier = modifier) {
        if (shadowOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadowOffset, y = shadowOffset)
                    .clip(shape)
                    .background(shadowColor),
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .matchParentSize()
                .offset(x = shift, y = shift)
                .clip(shape)
                .background(backgroundColor)
                .border(1.5.dp, borderColor, shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            content = content,
        )
    }
}

/**
 * Crisp Neo-Brutalist status pill with dot indicator.
 */
@Composable
fun BrutalBadge(
    label: String,
    backgroundColor: Color = PureWhite,
    dotColor: Color? = null,
    textColor: Color = InkBlack,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .border(1.2.dp, InkBlack, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, InkBlack, CircleShape),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
        )
    }
}

/**
 * Delicate architectural dot-grid drafting paper canvas (warm studio vibe).
 */
@Composable
fun DotGridBackground(
    modifier: Modifier = Modifier,
    baseColor: Color = PaperCanvas,
    dotColor: Color = Color(0xFFD5D3C9),
    spacingDp: Dp = 20.dp,
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor),
    ) {
        val step = spacingDp.toPx()
        val radius = 1.4.dp.toPx()
        var y = step / 2f
        while (y < size.height) {
            var x = step / 2f
            while (x < size.width) {
                drawCircle(dotColor, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

/**
 * Boxed digital counter unit inspired by Screenshot 2's timer display (1 : 15 : 32).
 */
@Composable
fun BrutalDigitTile(
    value: String,
    label: String,
    accentColor: Color = PureWhite,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        BrutalCard(
            backgroundColor = accentColor,
            cornerRadius = 14.dp,
            shadowOffset = 2.dp,
            modifier = Modifier.size(width = 62.dp, height = 52.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                    fontSize = 22.sp,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = InkMuted,
            fontWeight = FontWeight.Medium,
        )
    }
}
