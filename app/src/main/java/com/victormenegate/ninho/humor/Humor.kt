package com.victormenegate.ninho.humor

import androidx.annotation.DrawableRes
import com.google.firebase.firestore.FieldValue
import com.victormenegate.ninho.R
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class Humor(val id: String, val nome: String, @DrawableRes val figura: Int) {
    APAIXONADO("apaixonado", "Apaixonado", R.drawable.humor_apaixonado),
    FELIZ("feliz", "Feliz", R.drawable.humor_feliz),
    TRANQUILO("tranquilo", "Tranquilo", R.drawable.humor_tranquilo),
    CANSADO("cansado", "Cansado", R.drawable.humor_cansado),
    TRISTE("triste", "Triste", R.drawable.humor_triste),
    BRAVO("bravo", "Bravo", R.drawable.humor_bravo),
    ;

    companion object {
        fun de(id: String?): Humor? = entries.firstOrNull { it.id == id }
    }
}

data class HumorDoDia(val autor: String, val dia: LocalDate, val humor: Humor, val frase: String)

/** O dia vira no fuso do casal, para os dois celulares concordarem. */
fun hoje(s: Sessao.Juntos): LocalDate = LocalDate.now(ZoneId.of(s.fuso))

/** Os humores dos dois nos últimos [dias], do mais novo para o mais velho. */
fun humores(s: Sessao.Juntos, dias: Long = 14): Flow<List<HumorDoDia>> =
    Nuvem.lista(Nuvem.noCasal(s, "humores").whereGreaterThan("dia", hoje(s).minusDays(dias).toString())).map { docs ->
        docs.mapNotNull { d ->
            HumorDoDia(
                d.getString("autor") ?: return@mapNotNull null,
                LocalDate.parse(d.getString("dia") ?: return@mapNotNull null),
                Humor.de(d.getString("humor")) ?: return@mapNotNull null,
                d.getString("frase").orEmpty(),
            )
        }.sortedByDescending { it.dia }
    }

fun contarHumor(s: Sessao.Juntos, humor: Humor, frase: String) {
    val dia = hoje(s).toString()
    Nuvem.semEsperar(
        "contando humor",
        Nuvem.noCasal(s, "humores").document("${dia}_${s.uid}").set(
            mapOf("autor" to s.uid, "dia" to dia, "humor" to humor.id, "frase" to frase.trim(), "em" to FieldValue.serverTimestamp()),
        ),
    )
}
