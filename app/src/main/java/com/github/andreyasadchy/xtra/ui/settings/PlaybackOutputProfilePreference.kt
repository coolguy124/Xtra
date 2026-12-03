package com.github.andreyasadchy.xtra.ui.settings

import android.content.Context
import android.util.AttributeSet
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.github.andreyasadchy.xtra.R
import com.google.android.material.button.MaterialButtonToggleGroup

class PlaybackOutputProfilePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : Preference(context, attrs) {
    private var headphonesSelected = false

    var onProfileSelected: ((headphonesSelected: Boolean) -> Unit)? = null

    fun setHeadphonesSelected(selected: Boolean) {
        if (headphonesSelected == selected) return
        headphonesSelected = selected
        notifyChanged()
    }

    init {
        layoutResource = R.layout.preference_playback_output_profile
        isSelectable = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val group = holder.itemView.findViewById<MaterialButtonToggleGroup>(R.id.playbackOutputProfileToggle)
        (group.tag as? MaterialButtonToggleGroup.OnButtonCheckedListener)?.let(group::removeOnButtonCheckedListener)
        group.check(if (headphonesSelected) R.id.playbackOutputProfileHeadphones else R.id.playbackOutputProfileSpeakers)
        val listener = MaterialButtonToggleGroup.OnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                headphonesSelected = checkedId == R.id.playbackOutputProfileHeadphones
                onProfileSelected?.invoke(headphonesSelected)
            }
        }
        group.addOnButtonCheckedListener(listener)
        group.tag = listener
    }
}
