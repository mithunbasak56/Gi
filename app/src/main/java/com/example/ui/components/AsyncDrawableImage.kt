package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberAsyncDrawableBitmap(@DrawableRes resId: Int): State<ImageBitmap?> {
  val context = LocalContext.current.applicationContext
  return produceState<ImageBitmap?>(initialValue = null, key1 = resId) {
    value =
      withContext(Dispatchers.IO) {
        BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()
      }
  }
}
