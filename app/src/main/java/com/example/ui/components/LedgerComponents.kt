package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.finance.Formatters
import com.example.data.finance.InterestCalculator
import com.example.data.model.CardType
import com.example.data.model.CurrencyCode
import com.example.data.model.InterestDirection
import com.example.data.model.LedgerColorTheme
import com.example.data.model.PaymentCard
import com.example.ui.theme.CardBurgundyEnd
import com.example.ui.theme.CardBurgundyStart
import com.example.ui.theme.CardEmeraldEnd
import com.example.ui.theme.CardEmeraldStart
import com.example.ui.theme.CardGoldEnd
import com.example.ui.theme.CardGoldStart
import com.example.ui.theme.CardLedgerThemeExtras
import com.example.ui.theme.CardObsidianEnd
import com.example.ui.theme.CardObsidianStart
import com.example.ui.theme.CardOceanEnd
import com.example.ui.theme.CardOceanStart
import com.example.ui.theme.CardSlateEnd
import com.example.ui.theme.CardSlateStart
import com.example.ui.theme.FinancialNumberStyle
import com.example.ui.theme.JetBrainsMono

fun cardGradientColors(theme: LedgerColorTheme): Pair<Color, Color> = when (theme) {
  LedgerColorTheme.EMERALD -> CardEmeraldStart to CardEmeraldEnd
  LedgerColorTheme.OBSIDIAN -> CardObsidianStart to CardObsidianEnd
  LedgerColorTheme.GOLD -> CardGoldStart to CardGoldEnd
  LedgerColorTheme.OCEAN -> CardOceanStart to CardOceanEnd
  LedgerColorTheme.BURGUNDY -> CardBurgundyStart to CardBurgundyEnd
  LedgerColorTheme.SLATE -> CardSlateStart to CardSlateEnd
}

@Composable
fun DirectionPill(
  direction: InterestDirection,
  rateText: String,
  modifier: Modifier = Modifier,
  onDarkCard: Boolean = false,
) {
  val extras = CardLedgerThemeExtras.colors
  val (bg, fg, icon, prefixLabel) = when (direction) {
    InterestDirection.EARNING -> Quad(
      if (onDarkCard) Color(0xFF063D2B).copy(alpha = 0.72f) else extras.earningContainer,
      if (onDarkCard) Color(0xFF6EE7B7) else extras.earning,
      Icons.Rounded.ArrowUpward,
      "To you"
    )
    InterestDirection.PAYING -> Quad(
      if (onDarkCard) Color(0xFF4F131C).copy(alpha = 0.76f) else extras.payingContainer,
      if (onDarkCard) Color(0xFFFFA5B0) else extras.paying,
      Icons.Rounded.ArrowDownward,
      "From you"
    )
    InterestDirection.NONE -> Quad(
      if (onDarkCard) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
      if (onDarkCard) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
      Icons.Rounded.Remove,
      "No interest"
    )
  }

  Row(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(bg)
      .padding(horizontal = 9.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = prefixLabel,
      tint = fg,
      modifier = Modifier.size(13.dp),
    )
    Text(
      text = if (direction == InterestDirection.NONE) prefixLabel else "$rateText · $prefixLabel",
      style = MaterialTheme.typography.labelSmall.copy(
        fontFamily = if (direction == InterestDirection.NONE) MaterialTheme.typography.labelSmall.fontFamily else JetBrainsMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
      ),
      color = fg,
      maxLines = 1,
    )
  }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun StyledPaymentCard(
  card: PaymentCard,
  linkedAccountName: String?,
  currency: CurrencyCode,
  masked: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (startColor, endColor) = cardGradientColors(card.parsedTheme)
  val utilization = if (card.parsedCardType == CardType.CREDIT) {
    InterestCalculator.creditUtilization(card.balance, card.creditLimit)
  } else 0f

  val monthlyInterest = when {
    card.parsedDirection == InterestDirection.PAYING && card.aprRate > 0 ->
      InterestCalculator.monthlyInterestCost(card.balance, card.aprRate)
    card.parsedDirection == InterestDirection.EARNING && card.aprRate > 0 ->
      InterestCalculator.monthlyInterestEarned(card.balance, card.aprRate)
    else -> 0.0
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(Brush.linearGradient(listOf(startColor, endColor)))
      .clickable(onClick = onClick)
      .border(
        width = 1.dp,
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(22.dp),
      )
  ) {
    // Subtle decorative geometric sheen
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCircle(
        color = Color.White.copy(alpha = 0.08f),
        radius = size.height * 0.85f,
        center = Offset(size.width * 0.92f, size.height * 0.15f),
      )
      drawCircle(
        color = Color.Black.copy(alpha = 0.12f),
        radius = size.height * 0.7f,
        center = Offset(size.width * 0.1f, size.height * 1.15f),
      )
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top row: Card type badge, issuer & contactless icon
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = card.nickname,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${card.issuer} · ${card.parsedCardType.label}",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Contactless,
            contentDescription = "Contactless card",
            tint = Color.White.copy(alpha = 0.82f),
            modifier = Modifier.size(20.dp),
          )
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(Color.White.copy(alpha = 0.18f))
              .padding(horizontal = 8.dp, vertical = 3.dp),
          ) {
            Text(
              text = card.parsedNetwork.label.uppercase(),
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
              ),
              color = Color.White,
            )
          }
        }
      }

      // Middle: Stylized EMV chip + last four + interest direction badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Minimalist EMV Chip
          Box(
            modifier = Modifier
              .size(width = 34.dp, height = 24.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(
                Brush.linearGradient(
                  listOf(Color(0xFFEBD28F), Color(0xFFC09843))
                )
              )
              .border(1.dp, Color.Black.copy(alpha = 0.18f), RoundedCornerShape(5.dp))
          )
          Text(
            text = if (card.lastFour.isNotBlank()) "•••• ${card.lastFour}" else "No digits saved",
            style = FinancialNumberStyle.copy(fontSize = 14.sp),
            color = Color.White.copy(alpha = 0.9f),
          )
        }
        DirectionPill(
          direction = card.parsedDirection,
          rateText = "${Formatters.formatRate(card.aprRate)} ${if (card.parsedCardType == CardType.CREDIT) "APR" else "APY"}",
          onDarkCard = true,
        )
      }

      // Balance & monthly interest row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column {
          Text(
            text = if (card.parsedCardType == CardType.CREDIT) "Balance owed" else "Tracked balance",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
          )
          Text(
            text = Formatters.formatCurrency(card.balance, currency, masked),
            style = FinancialNumberStyle.copy(fontSize = 23.sp),
            color = Color.White,
          )
        }
        if (monthlyInterest > 0.0) {
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = if (card.parsedDirection == InterestDirection.PAYING) "Est. cost / mo" else "Est. earned / mo",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.7f),
            )
            val signed = if (card.parsedDirection == InterestDirection.PAYING) -monthlyInterest else monthlyInterest
            Text(
              text = Formatters.formatSignedCurrency(signed, currency, masked),
              style = FinancialNumberStyle.copy(fontSize = 14.sp),
              color = if (card.parsedDirection == InterestDirection.PAYING) Color(0xFFFFB4BE) else Color(0xFF86EFAC),
            )
          }
        }
      }

      // Credit utilization bar
      if (card.parsedCardType == CardType.CREDIT && card.creditLimit > 0.0) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          UtilizationBar(
            ratio = utilization,
            trackColor = Color.White.copy(alpha = 0.18f),
            forceHighContrast = true,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${(utilization * 100).toInt()}% utilized",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
            )
            Text(
              text = "Limit ${Formatters.formatCurrency(card.creditLimit, currency, masked, showDecimals = false)}",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
            )
          }
        }
      }

      // Linked bank account tag
      if (!linkedAccountName.isNullOrBlank()) {
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.22f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Link,
            contentDescription = "Linked bank account",
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Linked: $linkedAccountName",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun UtilizationBar(
  ratio: Float,
  modifier: Modifier = Modifier,
  trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
  forceHighContrast: Boolean = false,
) {
  val extras = CardLedgerThemeExtras.colors
  val fillColor = when {
    ratio < 0.30f -> if (forceHighContrast) Color(0xFF4ADE80) else extras.earning
    ratio < 0.50f -> if (forceHighContrast) Color(0xFFFCD34D) else extras.caution
    else -> if (forceHighContrast) Color(0xFFFF7A8A) else extras.paying
  }
  val clamped = ratio.coerceIn(0f, 1f)

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(6.dp)
      .clip(RoundedCornerShape(50))
  ) {
    drawRoundRect(
      color = trackColor,
      cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
    )
    if (clamped > 0f) {
      drawRoundRect(
        color = fillColor,
        size = Size(size.width * clamped, size.height),
        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
      )
    }
  }
}

@Composable
fun InterestFlowSplitCard(
  monthlyEarned: Double,
  monthlyPaid: Double,
  currency: CurrencyCode,
  masked: Boolean,
  onClickSimulator: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extras = CardLedgerThemeExtras.colors
  val total = (monthlyEarned + monthlyPaid).coerceAtLeast(0.01)
  val earnedFraction = (monthlyEarned / total).toFloat().coerceIn(0f, 1f)

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier
        .padding(18.dp)
        .animateContentSize(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Monthly Interest Flow",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "To you (savings APY) vs. from you (card APR)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        TextButton(
          onClick = onClickSimulator,
          modifier = Modifier.testTag("open_interest_hub_button"),
        ) {
          Text("Explore")
          Spacer(Modifier.width(2.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        }
      }

      // Diverging horizontal bar
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(14.dp)
          .clip(RoundedCornerShape(50))
      ) {
        if (monthlyEarned <= 0.0 && monthlyPaid <= 0.0) {
          drawRoundRect(
            color = Color.Gray.copy(alpha = 0.2f),
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
          )
        } else {
          val earnedWidth = size.width * earnedFraction
          if (earnedWidth > 0f) {
            drawRect(
              color = extras.earning,
              topLeft = Offset.Zero,
              size = Size(earnedWidth, size.height),
            )
          }
          val paidWidth = size.width - earnedWidth
          if (paidWidth > 0f) {
            drawRect(
              color = extras.paying,
              topLeft = Offset(earnedWidth, 0f),
              size = Size(paidWidth, size.height),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(extras.earning)
          )
          Column {
            Text(
              text = "To You",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = Formatters.formatSignedCurrency(monthlyEarned, currency, masked),
              style = FinancialNumberStyle.copy(fontSize = 15.sp),
              color = extras.earning,
            )
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "From You",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = Formatters.formatSignedCurrency(-monthlyPaid, currency, masked),
              style = FinancialNumberStyle.copy(fontSize = 15.sp),
              color = extras.paying,
            )
          }
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(extras.paying)
          )
        }
      }
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionLabel != null && onAction != null) {
      TextButton(onClick = onAction) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
fun EmptyLedgerState(
  title: String,
  body: String,
  ctaLabel: String,
  onCtaClick: () -> Unit,
  showIllustration: Boolean = true,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp, vertical = 32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (showIllustration) {
      val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_cards_1798137830256)
      } else null

      AsyncImage(
        model = R.drawable.img_empty_cards_1798137830256,
        contentDescription = title,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxWidth(0.72f)
          .aspectRatio(4f / 3f)
          .clip(RoundedCornerShape(24.dp)),
      )
    } else {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AccountBalance,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(30.dp),
        )
      }
    }

    Text(
      text = title,
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
    Button(
      onClick = onCtaClick,
      shape = RoundedCornerShape(14.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
      modifier = Modifier
        .padding(top = 6.dp)
        .height(50.dp)
        .testTag("empty_state_cta"),
    ) {
      Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
    }
  }
}

@Composable
fun ThemeSwatchRow(
  selected: LedgerColorTheme,
  onSelect: (LedgerColorTheme) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    LedgerColorTheme.entries.forEach { theme ->
      val (start, end) = cardGradientColors(theme)
      val isSelected = theme == selected
      Box(
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { onSelect(theme) },
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize(0.86f)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.linearGradient(listOf(start, end)))
            .border(
              width = if (isSelected) 2.5.dp else 1.dp,
              color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
              shape = RoundedCornerShape(10.dp),
            )
        )
      }
    }
  }
}
