package com.quenan.duji.ui

import android.content.Context
import android.widget.Toast

private var currentToast: Toast? = null

internal fun Context.showToast(message: String) {
    currentToast?.cancel()
    currentToast = Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).also { it.show() }
}
