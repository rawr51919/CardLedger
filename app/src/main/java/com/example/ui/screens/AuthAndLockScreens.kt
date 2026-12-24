package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.security.BiometricStatus
import com.example.ui.theme.CardLedgerThemeExtras

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  // Attempt silent sign-in once on launch (single GetGoogleIdOption request)
  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      scope = scope,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
    )
  }

  val extras = CardLedgerThemeExtras.colors

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF071F19), Color(0xFF0B1618), Color(0xFF091114))
        )
      )
      .safeDrawingPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 460.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 28.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Hero Artwork Card
      val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_vault_hero_1798137831326)
      } else null

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(16f / 9f)
          .clip(RoundedCornerShape(26.dp))
          .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp)),
      ) {
        AsyncImage(
          model = R.drawable.img_vault_hero_1798137831326,
          contentDescription = "CardLedger private vault artwork",
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(14.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = null,
              tint = Color(0xFF6EE7B7),
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Biometric-Protected Ledger",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
            )
          }
        }
      }

      // Brand header
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "CardLedger",
          style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
        )
        Text(
          text = "Track every debit & credit card, its linked bank account, and whether interest flows to you or from you.",
          style = MaterialTheme.typography.bodyLarge,
          color = Color(0xFFB5CBC3),
          textAlign = TextAlign.Center,
        )
      }

      // Feature highlights
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          AuthFeatureRow(
            icon = Icons.Rounded.CreditCard,
            accent = Color(0xFFE5C878),
            title = "Cards Linked to Bank Accounts",
            subtitle = "See which checking or savings account backs every card.",
          )
          AuthFeatureRow(
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            accent = Color(0xFF3AD9A1),
            title = "Interest Direction Clarity",
            subtitle = "Separate APY earnings flowing to you from APR costs going from you.",
          )
          AuthFeatureRow(
            icon = Icons.Rounded.Fingerprint,
            accent = Color(0xFF7DD3FC),
            title = "Secure Biometric Unlock",
            subtitle = "Lock balances behind fingerprint, face, or device credential.",
          )
        }
      }

      if (errorMessage != null) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = extras.payingContainer.copy(alpha = 0.25f),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF6E7E).copy(alpha = 0.5f)),
        ) {
          Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFFFC1C9),
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Button(
        onClick = {
          errorMessage = null
          isLoading = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isLoading = false
              errorMessage = msg
            },
            onAuthCancelled = {
              isLoading = false
            },
          )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = Color(0xFF34D399),
          contentColor = Color(0xFF032118),
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = Color(0xFF032118),
            strokeWidth = 2.5.dp,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.AccountBalance,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = "Sign in with Google",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      Text(
        text = "Manual tracking only. Never enter full card numbers, CVVs, PINs, or bank login credentials.",
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFF8CA39B),
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  accent: Color,
  title: String,
  subtitle: String,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(accent.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(22.dp),
      )
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFFA7BDB6),
      )
    }
  }
}

@Composable
fun BiometricLockScreen(
  userEmail: String?,
  biometricStatus: BiometricStatus,
  errorMessage: String?,
  onUnlockClick: () -> Unit,
  onContinueWithoutLock: () -> Unit,
  onSignOutClick: () -> Unit,
) {
  val previewPainter = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_vault_hero_1798137831326)
  } else null

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF071A15)),
  ) {
    AsyncImage(
      model = R.drawable.img_vault_hero_1798137831326,
      contentDescription = null,
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Crop,
      alpha = 0.28f,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              Color(0xFF071A15).copy(alpha = 0.72f),
              Color(0xFF081214).copy(alpha = 0.94f),
            )
          )
        )
        .safeDrawingPadding(),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 420.dp)
          .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Box(
          modifier = Modifier
            .size(86.dp)
            .clip(CircleShape)
            .background(Color(0xFF123F32))
            .border(1.5.dp, Color(0xFF34D399).copy(alpha = 0.5f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (biometricStatus == BiometricStatus.AVAILABLE) {
              Icons.Rounded.Fingerprint
            } else {
              Icons.Rounded.Lock
            },
            contentDescription = "Vault locked",
            tint = Color(0xFF6EE7B7),
            modifier = Modifier.size(44.dp),
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "CardLedger Locked",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
          )
          Text(
            text = if (biometricStatus == BiometricStatus.AVAILABLE) {
              "Verify with fingerprint, face, or device passcode to reveal your cards, balances, and rates."
            } else {
              "No fingerprint or screen lock is enrolled on this device yet. Add one in Android Settings to enable biometric gating."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFB3C9C1),
            textAlign = TextAlign.Center,
          )
        }

        if (!userEmail.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.1f),
          ) {
            Text(
              text = userEmail,
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFE5C878),
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }

        if (!errorMessage.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF54161F).copy(alpha = 0.85f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF6E7E).copy(alpha = 0.5f)),
          ) {
            Text(
              text = errorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFFFC5CC),
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Spacer(Modifier.height(4.dp))

        if (biometricStatus == BiometricStatus.AVAILABLE) {
          Button(
            onClick = onUnlockClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFF34D399),
              contentColor = Color(0xFF032118),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("unlock_biometric_button"),
          ) {
            Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text("Unlock Vault", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
          }
        } else {
          Button(
            onClick = onContinueWithoutLock,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFFE5C878),
              contentColor = Color(0xFF281E05),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("continue_without_lock_button"),
          ) {
            Text(
              "Continue without device lock",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          }
        }

        TextButton(
          onClick = onSignOutClick,
          modifier = Modifier.testTag("lock_screen_sign_out_button"),
        ) {
          Text("Sign out", color = Color(0xFF9CB4AC))
        }
      }
    }
  }
}
