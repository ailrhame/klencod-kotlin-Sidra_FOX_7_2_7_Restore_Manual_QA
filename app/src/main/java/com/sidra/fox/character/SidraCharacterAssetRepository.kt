package com.sidra.fox.character

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Validates the GLB container header before handing the asset to SceneView. */
class SidraCharacterAssetRepository(context: Context) {
    private val appContext = context.applicationContext

    fun modelExists(): Boolean = modelExists(MODEL_ASSET)

    fun modelExists(outfit: SidraCharacterOutfit): Boolean = modelExists(outfitAssetPath(outfit))

    fun modelAssetPath(): String = MODEL_ASSET

    fun modelAssetPath(outfit: SidraCharacterOutfit): String =
        if (outfit == SidraCharacterOutfit.BASE || modelExists(outfitAssetPath(outfit))) outfitAssetPath(outfit) else MODEL_ASSET

    private fun modelExists(path: String): Boolean = runCatching {
        appContext.assets.open(path).use { stream ->
            val header = ByteArray(GLB_HEADER_SIZE)
            var offset = 0
            while (offset < header.size) {
                val count = stream.read(header, offset, header.size - offset)
                if (count < 0) return@use false
                offset += count
            }
            val buffer = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val magic = buffer.int
            val version = buffer.int
            val declaredLength = buffer.int.toLong() and 0xFFFF_FFFFL
            val actualLength = stream.available().toLong() + GLB_HEADER_SIZE
            magic == GLB_MAGIC && version == GLB_VERSION &&
                declaredLength >= GLB_HEADER_SIZE && declaredLength <= actualLength
        }
    }.getOrDefault(false)

    private fun outfitAssetPath(outfit: SidraCharacterOutfit): String = when (outfit) {
        SidraCharacterOutfit.BASE -> MODEL_ASSET
        else -> "models/outfits/${outfit.id}.glb"
    }

    companion object {
        const val MODEL_ASSET = "models/sidra_fox.glb"
        private const val GLB_HEADER_SIZE = 12
        private const val GLB_MAGIC = 0x46546C67
        private const val GLB_VERSION = 2
    }
}
