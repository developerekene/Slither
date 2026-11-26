package com.devekene.neonsnake.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.neonsnake.domain.model.PlayerSettings
import com.devekene.neonsnake.domain.model.SnakeSkin
import com.devekene.neonsnake.domain.model.SnakeSkins
import com.devekene.neonsnake.ui.components.ArcadeStatusPill
import com.devekene.neonsnake.ui.components.resolveSegmentColor
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SkinsScreen(
    settings: PlayerSettings,
    bestScore: Int,
    onSelectSkin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSkin = SnakeSkins.findById(settings.selectedSkinId)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = if (maxWidth >= 680.dp) 3 else 2

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SNAKE SKINS",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        ArcadeStatusPill(
                            label = "BEST $bestScore PTS",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    LiveSkinPreviewBanner(
                        skin = activeSkin,
                        reducedMotion = settings.reducedMotionEnabled
                    )
                }
            }

            items(SnakeSkins.ALL, key = { it.id }) { skin ->
                val isEquipped = skin.id == settings.selectedSkinId
                val isUnlocked = bestScore >= skin.unlockScore
                SkinOptionCard(
                    skin = skin,
                    isEquipped = isEquipped,
                    isUnlocked = isUnlocked,
                    onEquip = { onSelectSkin(skin.id) }
                )
            }
        }
    }
}

@Composable
private fun LiveSkinPreviewBanner(
    skin: SnakeSkin,
    reducedMotion: Boolean
) {
    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "skin_preview")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        anim
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, skin.bodyPrimary.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = skin.name.uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = skin.headColor
                    )
                    Text(
                        text = skin.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ArcadeStatusPill(label = "EQUIPPED", tint = skin.bodyPrimary)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF6FBF7))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
            ) {
                val segments = 10
                val segSize = 24.dp.toPx().coerceAtMost(size.height * 0.42f)
                val startX = size.width * 0.80f
                val stepX = (size.width * 0.64f) / segments

                for (i in (segments - 1) downTo 0) {
                    val x = startX - i * stepX
                    val yOffset = if (reducedMotion) 0f else sin(phase - i * 0.65f) * (size.height * 0.2f)
                    val y = (size.height / 2f) - (segSize / 2f) + yOffset
                    val color = resolveSegmentColor(skin, i, segments)

                    drawRoundRect(
                        color = skin.glowColor.copy(alpha = 0.25f),
                        topLeft = Offset(x - 2f, y - 2f),
                        size = Size(segSize + 4f, segSize + 4f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(segSize, segSize),
                        cornerRadius = CornerRadius(7f, 7f)
                    )
                    if (i == 0) {
                        val eyeR = segSize * 0.13f
                        drawCircle(
                            color = Color.White,
                            radius = eyeR,
                            center = Offset(x + segSize * 0.72f, y + segSize * 0.3f)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = eyeR,
                            center = Offset(x + segSize * 0.72f, y + segSize * 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkinOptionCard(
    skin: SnakeSkin,
    isEquipped: Boolean,
    isUnlocked: Boolean,
    onEquip: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isEquipped) 2.dp else 1.dp,
            color = if (isEquipped) skin.bodyPrimary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("skin_card_${skin.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(skin.headColor, skin.bodyPrimary, skin.bodySecondary).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(swatch)
                    )
                }
            }

            Text(
                text = skin.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = skin.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2
            )

            if (isEquipped) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = skin.bodyPrimary.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = skin.bodyPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelLarge,
                            color = skin.bodyPrimary
                        )
                    }
                }
            } else if (isUnlocked) {
                Button(
                    onClick = onEquip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("equip_skin_${skin.id}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = skin.bodyPrimary,
                        contentColor = Color(0xFF061008)
                    )
                ) {
                    Text("EQUIP", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked skin",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${skin.unlockScore} PTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
