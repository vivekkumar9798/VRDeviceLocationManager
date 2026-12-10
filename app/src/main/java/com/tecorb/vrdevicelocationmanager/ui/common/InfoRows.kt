package com.tecorb.vrdevicelocationmanager.ui.common

import android.content.res.ColorStateList
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.tecorb.vrdevicelocationmanager.R
import com.tecorb.vrdevicelocationmanager.databinding.ItemInfoRowBinding

enum class Accent(@param:ColorRes val color: Int, @param:ColorRes val container: Int) {
    BLUE(R.color.accent_blue, R.color.accent_blue_container),
    PURPLE(R.color.accent_purple, R.color.accent_purple_container),
    ORANGE(R.color.accent_orange, R.color.accent_orange_container),
    TEAL(R.color.accent_teal, R.color.accent_teal_container),
    GREEN(R.color.accent_green, R.color.accent_green_container),
    PINK(R.color.accent_pink, R.color.accent_pink_container),
    AMBER(R.color.accent_amber, R.color.accent_amber_container),
    RED(R.color.accent_red, R.color.accent_red_container),
}

fun ItemInfoRowBinding.setup(@DrawableRes iconRes: Int, @StringRes labelRes: Int, accent: Accent) {
    val context = root.context
    icon.setImageResource(iconRes)
    icon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, accent.color))
    icon.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, accent.container))
    label.setText(labelRes)
}

fun ItemInfoRowBinding.setValue(text: String?) {
    UiAnimations.changeText(value, text?.ifBlank { null } ?: root.context.getString(R.string.value_unknown))
}
