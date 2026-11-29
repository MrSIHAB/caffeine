package com.example.tile

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.service.CaffeineService

/**
 * Handles Quick Settings tile long-press (ACTION_QS_TILE_PREFERENCES) and serves as a fallback
 * dialog host so users can always pick a Caffeine duration or toggle ON/OFF from Quick Settings.
 */
class TilePreferencesActivity : ComponentActivity() {

  private var dialog: Dialog? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    dialog =
      CaffeineTileDialog.create(
          context = this,
          onStateChanged = {
            CaffeineService.requestTileSync(applicationContext)
          },
          onClosed = {
            if (!isFinishing) {
              finish()
              overridePendingTransition(0, 0)
            }
          },
        )
        .also { it.show() }
  }

  override fun onDestroy() {
    dialog?.setOnDismissListener(null)
    if (dialog?.isShowing == true) {
      dialog?.dismiss()
    }
    dialog = null
    super.onDestroy()
  }

  companion object {
    fun launch(context: Context) {
      val intent =
        Intent(context, TilePreferencesActivity::class.java).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
      context.startActivity(intent)
    }
  }
}
