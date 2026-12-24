package com.shdbuilds.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.shdbuilds.app.data.*
import java.io.File

/** Silhuetas originais (área 200×100), usadas quando o item não tem foto. */
object Art {
    private val weapon = mapOf(
        WeaponClass.AR to "M8,42 L40,36 L56,36 L56,30 L62,24 L92,24 L96,30 L96,36 L142,36 L142,40 L176,40 L176,37 L190,37 L190,46 L142,46 L142,52 L104,52 L112,82 L98,85 L88,54 L78,54 L72,76 L60,76 L64,52 L52,50 L14,62 L8,62 Z",
        WeaponClass.SMG to "M24,40 L28,36 L58,36 L58,40 L68,40 L68,32 L128,32 L128,38 L166,38 L166,46 L132,46 L128,54 L124,54 L124,88 L112,88 L112,54 L94,54 L88,76 L76,76 L80,52 L68,52 L68,47 L32,47 L32,62 L24,62 Z",
        WeaponClass.LMG to "M4,38 L42,34 L56,28 L120,28 L120,34 L160,34 L160,38 L194,38 L194,44 L160,44 L160,48 L152,48 L162,78 L156,78 L146,50 L142,50 L134,78 L128,78 L136,48 L118,48 L118,78 L84,78 L84,52 L74,52 L68,72 L56,72 L60,50 L44,48 L12,60 L4,60 Z",
        WeaponClass.RIFLE to "M6,44 L46,38 L62,34 L70,34 L70,26 L104,26 L104,34 L150,35 L150,39 L194,39 L194,44 L150,45 L150,50 L106,50 L108,66 L92,66 L90,51 L76,51 L66,68 L56,66 L60,50 L46,52 L14,64 L6,64 Z",
        WeaponClass.MMR to "M4,46 L40,40 L64,38 L70,32 L64,32 L64,20 L76,23 L104,23 L116,20 L116,32 L108,32 L106,38 L134,39 L134,42 L184,42 L184,39 L197,39 L197,49 L184,49 L184,46 L134,47 L130,52 L100,53 L100,62 L86,62 L86,53 L74,53 L64,70 L54,68 L58,52 L44,54 L12,66 L4,66 Z",
        WeaponClass.SHOTGUN to "M6,46 L48,38 L66,33 L112,33 L190,35 L190,41 L176,41 L176,48 L158,48 L158,52 L118,52 L118,48 L88,50 L84,56 L74,56 L70,51 L56,54 L16,68 L6,68 Z",
        WeaponClass.PISTOL to "M50,28 L54,24 L144,24 L148,28 L148,42 L108,44 L106,56 L94,58 L88,55 L84,86 L56,86 L62,46 L50,42 Z",
        WeaponClass.SIGNATURE to "M10,40 L44,40 L44,30 L76,30 L76,18 L104,18 L104,30 L118,30 L118,26 L186,26 L192,32 L192,50 L186,56 L118,56 L118,52 L98,52 L98,60 L88,60 L82,80 L68,80 L74,54 L44,54 L44,50 L18,58 L10,58 Z",
    )
    private val gear = mapOf(
        GearSlot.MASK to "M66,20 Q100,6 134,20 L138,48 Q134,58 124,62 L118,80 Q100,92 82,80 L76,62 Q66,58 62,48 Z M74,34 L94,38 L92,48 L78,48 Z M126,34 L106,38 L108,48 L122,48 Z M90,66 L110,66 L108,76 L92,76 Z",
        GearSlot.CHEST to "M72,8 L84,8 Q100,28 116,8 L128,8 L130,30 L142,42 L142,90 L58,90 L58,42 L70,30 Z M66,58 L84,58 L84,80 L66,80 Z M91,58 L109,58 L109,80 L91,80 Z M116,58 L134,58 L134,80 L116,80 Z",
        GearSlot.HOLSTER to "M46,12 L154,12 L154,26 L122,26 L122,36 L114,80 Q104,92 92,86 L82,36 L82,26 L46,26 Z M92,38 L112,38 L111,44 L93,44 Z",
        GearSlot.BACKPACK to "M84,14 Q86,4 100,4 Q114,4 116,14 L128,18 Q138,24 138,40 L146,46 L146,74 L138,78 L134,92 L66,92 L62,78 L54,74 L54,46 L62,40 Q62,24 72,18 Z M74,30 L126,30 L126,36 L74,36 Z M76,54 L124,54 L124,82 L76,82 Z",
        GearSlot.GLOVES to "M72,92 L72,62 L54,44 Q50,36 60,36 L76,48 L74,18 Q80,10 86,18 L88,40 L90,12 Q96,4 102,12 L103,40 L108,14 Q114,8 119,16 L117,42 L124,24 Q132,20 134,28 L126,64 L122,92 Z M76,76 L118,76 L117,82 L76,82 Z",
        GearSlot.KNEEPADS to "M70,14 L130,14 L128,26 Q142,48 126,72 L128,86 L72,86 L74,72 Q58,48 72,26 Z M84,34 Q100,26 116,34 Q122,50 112,64 L88,64 Q78,50 84,34 Z",
    )
    private const val SKILL = "M100,8 L136,28 L136,70 L100,92 L64,70 L64,28 Z M100,24 L122,36 L122,62 L100,76 L78,62 L78,36 Z M100,38 L110,44 L110,56 L100,62 L90,56 L90,44 Z"
    private val cache = HashMap<String, Path>()
    private fun path(d: String) = cache.getOrPut(d) { PathParser().parsePathString(d).toPath().apply { fillType = PathFillType.EvenOdd } }
    fun of(c: WeaponClass) = path(weapon.getValue(c))
    fun of(s: GearSlot) = path(gear.getValue(s))
    fun skill() = path(SKILL)
}

val LocalImages = compositionLocalOf<(String) -> File?> { { null } }

/** Imagem do item: foto do usuário, foto da wiki ou silhueta da categoria. */
@Composable
fun ItemImage(name: String, art: Path, tint: Color, modifier: Modifier = Modifier, frame: Boolean = true) {
    val photo = LocalImages.current(name)
    val shape = RoundedCornerShape(12.dp)
    Box(
        if (!frame) modifier else modifier.clip(shape).background(Brush.linearGradient(listOf(tint.copy(alpha = .26f), Panel2, Bg)))
            .border(1.dp, tint.copy(alpha = .45f), shape),
        contentAlignment = Alignment.Center,
    ) {
        // Foto do usuário, ou a da wiki (fica em cache); a silhueta aparece enquanto não houver imagem.
        val model: Any? = photo ?: Catalog.imageUrl(name)
        var loaded by remember(model) { mutableStateOf(false) }
        if (!loaded) Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val k = minOf(size.width / 200f, size.height / 100f)
            translate((size.width - 200 * k) / 2, (size.height - 100 * k) / 2) {
                scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                    drawPath(art, Brush.verticalGradient(listOf(Color(0xFFE6ECF0), Color(0xFF77848F)), 0f, 100f))
                }
            }
        }
        val emblem = photo == null && Catalog.isEmblem(name)
        if (model != null) AsyncImage(
            model, "Imagem de ${name.substringBefore('#')}", Modifier.fillMaxSize().padding(4.dp), onSuccess = { loaded = true },
            alignment = if (emblem) EmblemStart else Alignment.Center, contentScale = if (emblem) EmblemScale else ContentScale.Fit,
        )
        // Peça sem foto própria: emblema da marca com o ícone do espaço no canto.
        if (emblem && loaded && '#' in name) ArtIcon(art, Color(0xFFE6ECF0), Modifier.align(Alignment.BottomEnd).padding(3.dp).fillMaxSize(.42f).background(Bg.copy(alpha = .8f), RoundedCornerShape(6.dp)).padding(2.dp))
    }
}

/** O emblema dos conjuntos é uma faixa com o símbolo à esquerda: em espaços estreitos, mostra só o símbolo. */
private val EmblemScale = object : ContentScale {
    override fun computeScaleFactor(srcSize: Size, dstSize: Size) =
        (if (srcSize.width > srcSize.height * 3 && dstSize.width < dstSize.height * 1.8f) ContentScale.Crop else ContentScale.Fit).computeScaleFactor(srcSize, dstSize)
}
private val EmblemStart = Alignment { size, space, _ ->
    IntOffset(if (size.width > space.width) 0 else (space.width - size.width) / 2, (space.height - size.height) / 2)
}

/** Silhueta simples, para ícones de espaço. */
@Composable
fun ArtIcon(art: Path, tint: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
    val k = minOf(size.width / 100f, size.height / 100f)
    translate((size.width - 200 * k) / 2, (size.height - 100 * k) / 2) {
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawPath(art, tint) }
    }
}
