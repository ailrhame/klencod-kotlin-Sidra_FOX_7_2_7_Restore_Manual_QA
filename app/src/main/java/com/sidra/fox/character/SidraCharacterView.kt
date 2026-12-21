package com.sidra.fox.character

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sceneview.SceneView
import io.github.sceneview.rememberModelInstance
import kotlin.math.roundToInt

/** Floating in-chat 3D companion. It intentionally reports a missing GLB instead of faking a 3D model. */
@Composable
fun SidraCharacterView(
    state: SidraCharacterUiState,
    onStateChange: (SidraCharacterUiState) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.visible) return
    val context = LocalContext.current
    val assets = remember(context) { SidraCharacterAssetRepository(context) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var retry by remember { mutableIntStateOf(0) }

    Surface(
        modifier = modifier
            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .width(if (state.compact) 58.dp else 156.dp)
            .height(if (state.compact) 58.dp else 214.dp)
            .border(1.dp, Color(0x66FF9B45), RoundedCornerShape(22.dp)),
        color = Color(0xE9151420),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 12.dp
    ) {
        if (state.compact) {
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGesturesAfterLongPress { change, amount ->
                    change.consume()
                    dragX += amount.x
                    dragY += amount.y
                }
            }, contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Pets, contentDescription = "سيدرا فوكس", tint = Color(0xFFFF9B45), modifier = Modifier.size(28.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val selectedModelAvailable = assets.modelExists(state.outfit)
                Row(Modifier.fillMaxSize().weight(1f).pointerInput(Unit) {
                    detectDragGesturesAfterLongPress { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                    }
                }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    if (assets.modelExists()) {
                        key(retry, state.outfit) {
                            SceneView(modifier = Modifier.fillMaxSize()) {
                                rememberModelInstance(modelLoader, assets.modelAssetPath(state.outfit))?.let { instance ->
                                    ModelNode(modelInstance = instance, scaleToUnits = 1.0f, autoAnimate = !state.reducedMotion)
                                }
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.Pets, contentDescription = null, tint = Color(0xFFFF9B45), modifier = Modifier.size(40.dp))
                            Text("ملف النموذج غير مضاف", color = Color.White, fontSize = 10.sp)
                            Text("models/sidra_fox.glb", color = Color(0xFFB8B5C2), fontSize = 8.sp)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("SIDRA FOX", color = Color(0xFFFFB46E), fontSize = 10.sp)
                        Text(moodLabel(state.mood), color = Color.White, fontSize = 9.sp)
                        if (state.outfit != SidraCharacterOutfit.BASE && !selectedModelAvailable) {
                            Text("ملف الزي غير متوفر؛ يعرض الأساسي", color = Color(0xFFFFC58B), fontSize = 7.sp)
                        }
                    }
                    IconButton(onClick = { onStateChange(state.copy(compact = true)) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ExpandLess, contentDescription = "تصغير", tint = Color.White)
                    }
                    IconButton(onClick = { onStateChange(state.copy(visible = false)) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "إخفاء", tint = Color.White)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(onClick = { onStateChange(SidraCharacterController.onTouch(state, SidraCharacterTouch.HEAD)) }, color = Color(0xFF292633), shape = CircleShape) {
                        Text("الرأس", Modifier.padding(horizontal = 5.dp, vertical = 3.dp), color = Color.White, fontSize = 8.sp)
                    }
                    Surface(onClick = { onStateChange(SidraCharacterController.onTouch(state, SidraCharacterTouch.LEFT_EAR)) }, color = Color(0xFF292633), shape = CircleShape) {
                        Text("الأذن", Modifier.padding(horizontal = 5.dp, vertical = 3.dp), color = Color.White, fontSize = 8.sp)
                    }
                    Surface(onClick = { onStateChange(SidraCharacterController.onTouch(state, SidraCharacterTouch.TAIL)) }, color = Color(0xFF292633), shape = CircleShape) {
                        Text("الذيل", Modifier.padding(horizontal = 5.dp, vertical = 3.dp), color = Color.White, fontSize = 8.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { onStateChange(state.copy(automaticOutfit = !state.automaticOutfit)) },
                        color = if (state.automaticOutfit) Color(0xFF4D376B) else Color(0xFF292633),
                        shape = CircleShape
                    ) {
                        Text(if (state.automaticOutfit) "تلقائي" else "يدوي", Modifier.padding(horizontal = 6.dp, vertical = 3.dp), color = Color.White, fontSize = 8.sp)
                    }
                    SidraCharacterOutfit.entries.forEach { outfit ->
                        Surface(
                            onClick = { onStateChange(SidraCharacterController.onOutfit(state, outfit)) },
                            color = if (state.outfit == outfit) Color(0xFF7B421F) else Color(0xFF292633),
                            shape = CircleShape
                        ) { Text(outfit.label.take(2), Modifier.padding(horizontal = 5.dp, vertical = 3.dp), color = Color.White, fontSize = 8.sp) }
                    }
                    if (!assets.modelExists()) {
                        IconButton(onClick = { retry++ }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = "إعادة الفحص", tint = Color(0xFFFFB46E))
                        }
                    }
                }
            }
        }
    }
}

private fun moodLabel(mood: SidraCharacterMood): String = when (mood) {
    SidraCharacterMood.IDLE -> "هادئة"
    SidraCharacterMood.THINKING -> "تفكر..."
    SidraCharacterMood.LISTENING -> "تستمع"
    SidraCharacterMood.TALKING -> "تتحدث"
    SidraCharacterMood.HAPPY -> "سعيدة"
    SidraCharacterMood.SAD -> "حزينة"
    SidraCharacterMood.ANGRY -> "منزعجة"
    SidraCharacterMood.SURPRISED -> "متفاجئة"
    SidraCharacterMood.TOUCHED -> "تفاعلت مع اللمس"
}
