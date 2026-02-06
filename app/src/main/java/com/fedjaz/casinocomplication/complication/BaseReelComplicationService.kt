package com.fedjaz.casinocomplication.complication

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.SmallImage
import androidx.wear.watchface.complications.data.SmallImageComplicationData
import androidx.wear.watchface.complications.data.SmallImageType
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService

abstract class BaseReelComplicationService : SuspendingComplicationDataSourceService() {

    abstract val reelIndex: Int
    abstract val previewSymbol: SlotSymbol

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return when (type) {
            ComplicationType.SMALL_IMAGE -> createSmallImageData(previewSymbol, tapAction = null)
            else -> null
        }
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData {
        val slotState = SlotState(this)
        val blank = SlotState.blank
        val symbol = when (reelIndex) {
            0 -> slotState.reel1
            1 -> slotState.reel2
            else -> slotState.reel3
        }

        val intent = Intent(this, SpinActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(SpinActivity.EXTRA_REEL_INDEX, reelIndex)
        }
        val tapAction = PendingIntent.getActivity(
            this,
            reelIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return createSmallImageData(symbol, tapAction, blank)
    }

    private fun symbolIcon(symbol: SlotSymbol, size: Int = 256, padding: Int = 40): Icon {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val drawable = getDrawable(symbol.iconRes)
        if (drawable != null) {
            drawable.setBounds(padding, padding, size - padding, size - padding)
            drawable.draw(canvas)
        }
        return Icon.createWithBitmap(bitmap)
    }

    private fun createSmallImageData(
        symbol: SlotSymbol,
        tapAction: PendingIntent?,
        blank: Boolean = false
    ): ComplicationData {
        val icon = if (blank) {
            Icon.createWithBitmap(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
        } else {
            symbolIcon(symbol)
        }
        return SmallImageComplicationData.Builder(
            smallImage = SmallImage.Builder(icon, SmallImageType.ICON).build(),
            contentDescription = PlainComplicationText.Builder(
                if (blank) " " else symbol.display
            ).build()
        ).apply {
            if (tapAction != null) {
                setTapAction(tapAction)
            }
        }.build()
    }

    companion object {
        fun requestUpdateAll(context: Context) {
            listOf(
                Reel1ComplicationService::class.java,
                Reel2ComplicationService::class.java,
                Reel3ComplicationService::class.java
            ).forEach { serviceClass ->
                ComplicationDataSourceUpdateRequester.create(
                    context,
                    ComponentName(context, serviceClass)
                ).requestUpdateAll()
            }
        }
    }
}
