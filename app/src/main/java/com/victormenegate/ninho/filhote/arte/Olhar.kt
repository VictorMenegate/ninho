package com.victormenegate.ninho.filhote.arte

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.random.Random

/** Para onde ele olha: acompanha o dedo enquanto há um na tela e, sozinho, espia em volta de vez em quando. */
class Olhar {
    internal val mira = Animatable(Offset.Zero, Offset.VectorConverter)
    internal var dedo by mutableStateOf<Offset?>(null)
    internal var meio = Offset.Zero
    internal var alcance = 1f
    internal var canto = Offset.Zero

    val onde: Offset get() = mira.value
}

@Composable
fun lembrarOlhar(): Olhar {
    val olhar = remember { Olhar() }
    LaunchedEffect(olhar) {
        val mola = spring<Offset>(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
        val ligeira = spring<Offset>(.8f, Spring.StiffnessMedium)
        snapshotFlow { olhar.dedo }.collectLatest { dedo ->
            if (dedo != null) {
                val rumo = (dedo - olhar.meio) / olhar.alcance
                val longe = rumo.getDistance().coerceAtLeast(1f)
                olhar.mira.animateTo(rumo / longe, ligeira)
                return@collectLatest
            }
            delay(700)
            while (true) {
                olhar.mira.animateTo(Offset.Zero, mola)
                delay(Random.nextLong(2_200, 5_000))
                olhar.mira.animateTo(Offset(Random.nextFloat() * 2 - 1, Random.nextFloat() * .9f - .5f), mola)
                delay(Random.nextLong(700, 1_500))
            }
        }
    }
    return olhar
}

/** Na área em que o dedo chama a atenção dele. Só observa: não tira o toque de ninguém. */
fun Modifier.chamarOlhar(olhar: Olhar): Modifier = onGloballyPositioned { olhar.canto = it.positionInRoot() }.pointerInput(olhar) {
    awaitEachGesture {
        try {
            olhar.dedo = olhar.canto + awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).position
            do {
                val toque = awaitPointerEvent(PointerEventPass.Initial).changes.first()
                olhar.dedo = olhar.canto + toque.position
            } while (toque.pressed)
        } finally {
            olhar.dedo = null
        }
    }
}

/** No próprio filhote: diz onde ficam os olhos. */
internal fun Modifier.donoDoOlhar(olhar: Olhar): Modifier = onGloballyPositioned {
    val lado = it.size.toSize()
    olhar.meio = it.positionInRoot() + Offset(lado.width * .494f, lado.height * .305f)
    olhar.alcance = lado.width * .45f
}
