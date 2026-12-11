package io.github.obitoo2005.blackout.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BlackoutWordmark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(Acid, CircleShape),
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = "blackout",
            color = Paper,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            ),
        )
    }
}

@Composable
fun PageHeader(
    kicker: String,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = kicker.uppercase(),
                color = Acid,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f),
            )
            trailing?.invoke()
        }
        Spacer(Modifier.height(10.dp))
        Text(text = title, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            color = Muted,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.10f),
        shape = RoundedCornerShape(100.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(Modifier.size(5.dp).background(color, CircleShape))
            Text(
                text = text.uppercase(),
                color = color,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            )
        }
    }
}

@Composable
fun PulsingDot(active: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "status-dot")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "status-dot-pulse",
    )
    val color = if (active) Acid else Color(0xFF4B5A53)
    Box(modifier.size(12.dp), contentAlignment = Alignment.Center) {
        if (active) {
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                        alpha = (1f - (pulse - 1f) / 0.9f).coerceIn(0f, 0.5f)
                    }
                    .background(color, CircleShape),
            )
        }
        Box(Modifier.size(7.dp).background(color, CircleShape))
    }
}

@Composable
fun ShieldMark(active: Boolean, modifier: Modifier = Modifier) {
    val glow by rememberInfiniteTransition(label = "shield-glow").animateFloat(
        initialValue = if (active) 0.3f else 0.08f,
        targetValue = if (active) 0.6f else 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shield-glow-alpha",
    )
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Acid.copy(alpha = glow * 0.35f), Color.Transparent),
                center = Offset(w / 2f, h / 2f),
                radius = w * 0.7f,
            ),
            radius = w * 0.7f,
        )
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.03f)
            lineTo(w * 0.9f, h * 0.18f)
            lineTo(w * 0.9f, h * 0.47f)
            cubicTo(w * 0.9f, h * 0.70f, w * 0.74f, h * 0.88f, w * 0.5f, h * 0.98f)
            cubicTo(w * 0.26f, h * 0.88f, w * 0.1f, h * 0.70f, w * 0.1f, h * 0.47f)
            lineTo(w * 0.1f, h * 0.18f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.verticalGradient(
                colors = if (active) {
                    listOf(Color(0xFFE4FF9B), Acid, AcidDim)
                } else {
                    listOf(Color(0xFF3B4A43), Color(0xFF202B26))
                },
            ),
        )
        val check = Path().apply {
            moveTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.46f, h * 0.61f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(
            path = check,
            color = if (active) Color(0xFF07100A) else Color(0xFF66756D),
            style = Stroke(
                width = w * 0.078f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
fun QuickTile(
    code: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 118.dp),
        color = InkCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Hairline),
    ) {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(15.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Acid.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Acid.copy(alpha = 0.22f)),
                ) {
                    Text(
                        text = code,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = Acid,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                        ),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(text = "→", color = Muted, fontSize = 16.sp)
            }
            Spacer(Modifier.height(13.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = Muted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun LabeledValue(
    label: String,
    value: String,
    valueColor: Color = Paper,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = label.uppercase(),
            color = Muted,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = valueColor,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
        )
    }
}

@Composable
fun InfoRow(text: String, accent: Color = Acid) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .background(accent, CircleShape),
        )
        Spacer(Modifier.width(11.dp))
        Text(
            text = text,
            color = Paper,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun QuietCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Hairline,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = InkCard,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(Modifier.padding(18.dp)) {
            content()
        }
    }
}

@Composable
fun DomainChip(domain: String, onRemove: () -> Unit) {
    Surface(
        color = InkRaised,
        shape = RoundedCornerShape(100.dp),
        border = BorderStroke(1.dp, Hairline),
    ) {
        Row(
            modifier = Modifier.padding(start = 11.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = domain,
                color = Paper,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
            )
            Spacer(Modifier.width(7.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .background(Hairline),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "×", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

fun formatNumber(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)

fun formatCompact(value: Long): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 100_000 -> String.format(Locale.US, "%.0fk", value / 1_000.0)
    value >= 10_000 -> String.format(Locale.US, "%.1fk", value / 1_000.0)
    else -> formatNumber(value)
}

fun formatClock(at: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(at))

fun formatStamp(at: Long): String =
    if (at <= 0L) "never" else SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()).format(Date(at))

fun openUrl(context: Context, url: String) {
    openIntent(
        context,
        Intent(Intent.ACTION_VIEW, Uri.parse(url)),
        "No app can open that link.",
    )
}

fun openIntent(context: Context, intent: Intent, failureMessage: String = "This device doesn't offer that screen.") {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
    }
}
