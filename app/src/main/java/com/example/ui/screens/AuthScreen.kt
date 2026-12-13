package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.rememberAsyncDrawableBitmap
import com.example.ui.theme.ElectricMint
import com.example.ui.theme.WarmGoldAccent

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isSigningIn by remember { mutableStateOf(false) }
  var isCheckingSession by remember { mutableStateOf(true) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val heroBitmap by rememberAsyncDrawableBitmap(R.drawable.img_wealth_hero_1797162791056)

  LaunchedEffect(Unit) {
    withFrameNanos {}
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingSession = false
        onAuthSuccess()
      },
      onUnauthenticated = { isCheckingSession = false },
      scope = scope,
    )
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFF061B15), Color(0xFF0B2A20), Color(0xFF071410))
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    // Top seamless editorial hero banner fade
    heroBitmap?.let { bitmap ->
      Image(
        bitmap = bitmap,
        contentDescription = stringResource(R.string.cd_app_hero),
        contentScale = ContentScale.Crop,
        alpha = 0.55f,
        modifier = Modifier.fillMaxWidth().height(340.dp).align(Alignment.TopCenter),
      )
    }
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(350.dp)
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0x33061B15), Color(0xCC09221A), Color(0xFF09221A))
            )
          )
    )

    Column(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = ElectricMint,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(42.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.AutoGraph,
                contentDescription = null,
                tint = Color(0xFF04251A),
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Spacer(Modifier.width(12.dp))
          Column {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = Color.White,
            )
            Text(
              text = stringResource(R.string.tagline),
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFF9AC5B6),
            )
          }
        }

        Spacer(Modifier.height(64.dp))

        Text(
          text = "Track every monthly investment.\nProject your future wealth.",
          style = MaterialTheme.typography.displaySmall,
          color = Color.White,
        )

        Spacer(Modifier.height(14.dp))

        Text(
          text =
            "Save monthly contributions across dividend stocks, PPF, investment plans, and liquid funds—with real-time compounding projections.",
          style = MaterialTheme.typography.bodyLarge,
          color = Color(0xFFC2DDD3),
        )

        Spacer(Modifier.height(26.dp))

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          GlassFeaturePill(Icons.Rounded.ShowChart, "Dividend Stocks", ElectricMint)
          GlassFeaturePill(Icons.Rounded.AccountBalance, "PPF", Color(0xFF60A5FA))
          GlassFeaturePill(Icons.Rounded.AutoGraph, "Investment Plans", Color(0xFFA78BFA))
          GlassFeaturePill(Icons.Rounded.Savings, "Liquid Funds", WarmGoldAccent)
        }
      }

      Spacer(Modifier.height(32.dp))

      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
          color = Color(0x18FFFFFF),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(34.dp).clip(CircleShape).background(Color(0x2834DF9E)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = ElectricMint,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(Modifier.width(12.dp))
            Text(
              text = "Private cloud vault synced automatically across your devices.",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFFD0E7DE),
            )
          }
        }

        if (errorMessage != null) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = errorMessage!!,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Button(
          onClick = {
            errorMessage = null
            isSigningIn = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isSigningIn = false
                onAuthSuccess()
              },
              onAuthError = { msg ->
                isSigningIn = false
                errorMessage = msg
              },
              scope = scope,
              onAuthCancelled = { isSigningIn = false },
            )
          },
          enabled = !isSigningIn && !isCheckingSession,
          shape = RoundedCornerShape(50),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricMint,
              contentColor = Color(0xFF04251A),
            ),
          modifier =
            Modifier.fillMaxWidth()
              .height(56.dp)
              .testTag("google_sign_in_button"),
        ) {
          if (isSigningIn || isCheckingSession) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Color(0xFF04251A),
              strokeWidth = 2.5.dp,
            )
            Spacer(Modifier.width(10.dp))
            Text(
              text = if (isCheckingSession) "Checking session…" else "Signing in…",
              style = MaterialTheme.typography.labelLarge,
            )
          } else {
            Text(
              text = stringResource(R.string.sign_in_with_google),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GlassFeaturePill(icon: ImageVector, label: String, tint: Color) {
  Surface(
    color = Color(0x1EFFFFFF),
    shape = RoundedCornerShape(50),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(16.dp),
      )
      Spacer(Modifier.width(7.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
      )
    }
  }
}
