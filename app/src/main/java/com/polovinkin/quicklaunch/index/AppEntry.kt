package com.polovinkin.quicklaunch.index

import android.content.ComponentName
import com.polovinkin.quicklaunch.search.FrecencyEntry
import com.polovinkin.quicklaunch.search.TextNormalizer

/** Precomputed normalized forms of an alternate searchable label so ranking never allocates. */
class SearchLabel(raw: String) {
    @JvmField val norm: String = TextNormalizer.normalize(raw)
    @JvmField val words: Array<String> = TextNormalizer.splitWords(raw)
    @JvmField val initials: String = TextNormalizer.initials(words)
}

/** One launchable activity. Immutable except for the frecency reference, which is attached after load. */
class AppEntry(
    @JvmField val userSerial: Long,
    @JvmField val component: ComponentName,
    @JvmField val label: String,
    @JvmField val isWork: Boolean,
    @JvmField val paused: Boolean,
    @JvmField val altLabels: List<String> = emptyList(),
) {
    @JvmField val key: String = "$userSerial|${component.flattenToShortString()}"
    @JvmField val normLabel: String = TextNormalizer.normalize(label)
    @JvmField val words: Array<String> = TextNormalizer.splitWords(label)
    @JvmField val initials: String = TextNormalizer.initials(words)
    @JvmField val altSearchLabels: Array<SearchLabel> =
        if (altLabels.isEmpty()) EMPTY_ALTS else Array(altLabels.size) { SearchLabel(altLabels[it]) }

    /** Direct reference so ranking never does a map lookup. Mutated only via FrecencyStore. */
    @JvmField var frecency: FrecencyEntry? = null

    /** Device-wide usage score 0..1 from [UsageSource], 0 when unknown or not permitted. */
    @Volatile @JvmField var usage: Float = 0f

    /** Position in the user's pinned order, or -1 when not pinned. Written only by PinStore.attach. */
    @Volatile @JvmField var pinOrder: Int = -1

    /** Identity used to detect index changes: same component, same label, same alternates, same paused state. */
    fun signature(): String = if (altLabels.isEmpty()) {
        "$key|$label|$paused"
    } else {
        "$key|$label|$paused|${altLabels.joinToString("\u0000")}"
    }

    override fun toString(): String = "AppEntry($label, $key)"

    companion object {
        private val EMPTY_ALTS = emptyArray<SearchLabel>()
    }
}
