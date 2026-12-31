package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.model.Product
import com.example.model.formatInr
import java.net.URLEncoder

object ContactActions {

    fun sanitizeIndianPhone(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> digits
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            else -> null
        }
    }

    fun openDialer(context: Context, phone: String?): Result<Unit> {
        val digits = sanitizeIndianPhone(phone)
            ?: return Result.failure(IllegalStateException("Seller has not shared a phone number for calls."))
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91$digits")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IllegalStateException("No phone dialer app found on this device."))
        }
    }

    fun openWhatsApp(context: Context, phone: String?, productTitle: String, priceInr: Long): Result<Unit> {
        val digits = sanitizeIndianPhone(phone)
            ?: return Result.failure(IllegalStateException("Seller has not shared a phone number for WhatsApp."))
        return try {
            val message = "Hi, I saw your listing on Buy Sell India: $productTitle (${formatInr(priceInr)}). Is it still available?"
            val encoded = URLEncoder.encode(message, "UTF-8")
            val uri = Uri.parse("https://wa.me/91$digits?text=$encoded")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(IllegalStateException("WhatsApp or browser could not be opened on this device."))
        }
    }

    fun shareListing(context: Context, product: Product) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "${product.title} — ${formatInr(product.priceInr)} in ${product.city} on Buy Sell India",
                )
            }
            val chooser = Intent.createChooser(intent, "Share listing").apply {
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
