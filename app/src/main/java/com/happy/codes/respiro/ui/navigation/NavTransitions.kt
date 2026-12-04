package com.happy.codes.respiro.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import com.happy.codes.respiro.core.designsystem.theme.RespiroMotion

/*
 * Tabs drift sideways towards the tab you picked; overlays rise from below and sink back on
 * the way out. Short travel and a soft spring keep it calm rather than flashy.
 */

private const val TAB_ORDER = "respiro.tabOrder"

/** Entry metadata for a tab, so transitions know which way the tabs are moving. */
fun tabMetadata(tab: Tab): Map<String, Any> = mapOf(TAB_ORDER to tab.ordinal)

/** Push or tab switch. */
fun AnimatedContentTransitionScope<Scene<NavKey>>.forwardTransition(): ContentTransform {
    val from = initialState.metadata[TAB_ORDER] as? Int
    val to = targetState.metadata[TAB_ORDER] as? Int
    return if (from != null && to != null) tabSwitch(if (to >= from) 1 else -1) else overlayRise()
}

/** Back from an overlay, by button or gesture. */
fun popTransition(): ContentTransform =
    fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM))
        .togetherWith(slideOutVertically(RespiroMotion.slide) { it / 8 } + fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)))
        .apply { targetContentZIndex = -1f }

private fun overlayRise(): ContentTransform =
    (slideInVertically(RespiroMotion.slide) { it / 8 } + fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM)))
        .togetherWith(fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)) + scaleOut(RespiroMotion.eased(RespiroMotion.MEDIUM), targetScale = 0.97f))

private fun tabSwitch(dir: Int): ContentTransform =
    (slideInHorizontally(RespiroMotion.slide) { dir * it / 10 } + fadeIn(RespiroMotion.eased(RespiroMotion.MEDIUM, delay = 40)))
        .togetherWith(slideOutHorizontally(RespiroMotion.slide) { -dir * it / 10 } + fadeOut(RespiroMotion.eased(RespiroMotion.SHORT)))
