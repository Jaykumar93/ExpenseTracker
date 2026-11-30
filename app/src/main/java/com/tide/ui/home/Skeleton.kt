package com.tide.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tide.ui.design.Tide
import com.tide.ui.design.rememberReduceMotion

/** A soft placeholder block that pulses (or stays still when animations are off). */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(12.dp)) {
    val reduce = rememberReduceMotion()
    val transition = rememberInfiniteTransition(label = "skeleton")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(modifier.alpha(if (reduce) 1f else pulse).clip(shape).background(Tide.colors.accentSoft))
}

/** Home placeholder shown while the first data load is in flight. Mirrors the real layout. */
@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().semantics { contentDescription = "Loading your day" },
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(Modifier.width(120.dp).height(16.dp))
                SkeletonBlock(Modifier.width(200.dp).height(34.dp))
            }
            SkeletonBlock(Modifier.size(48.dp), CircleShape)
        }
        SkeletonBlock(Modifier.size(232.dp), CircleShape)
        SkeletonBlock(Modifier.width(180.dp).height(32.dp), RoundedCornerShape(16.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(200.dp), RoundedCornerShape(24.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(140.dp), RoundedCornerShape(24.dp))
    }
}

/** Dp helper kept public so other main screens can size placeholders consistently. */
val SkeletonRowHeight: Dp = 64.dp
