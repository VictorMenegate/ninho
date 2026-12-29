package com.victormenegate.ninho.humor

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.google.firebase.firestore.FieldValue
import com.victormenegate.ninho.R
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.nuvem.Sessao
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Os nomes servem para ela e para ele, sozinhos ou depois de "está". Os mesmos do aviso, em servidor/src/humor. */
enum class Humor(val id: String, val nome: String, @DrawableRes val figura: Int) {
    APAIXONADO("apaixonado", "Amando", R.drawable.humor_apaixonado),
    FELIZ("feliz", "Feliz", R.drawable.humor_feliz),
    TRANQUILO("tranquilo", "De boa", R.drawable.humor_tranquilo),
    CANSADO("cansado", "Com sono", R.drawable.humor_cansado),
    TRISTE("triste", "Triste", R.drawable.humor_triste),
    BRAVO("bravo", "Com raiva", R.drawable.humor_bravo),
    ;

    companion object {
        fun de(id: String?): Humor? = entries.firstOrNull { it.id == id }
    }
}

/** A [frase] só vem de quem contou num app antigo: hoje quem quer dizer mais manda um recado. */
data class HumorDoDia(val autor: String, val dia: LocalDate, val humor: Humor, val frase: String = "")

/** O dia vira no fuso do casal, para os dois celulares concordarem. */
fun hoje(s: Sessao.Juntos): LocalDate = LocalDate.now(ZoneId.of(s.fuso))

/** O [hoje] das telas: vira sozinho à meia-noite, e na volta de quem deixou o app aberto de um dia para o outro. */
@Composable
fun lembrarHoje(s: Sessao.Juntos, relogio: () -> ZonedDateTime = { ZonedDateTime.now(ZoneId.of(s.fuso)) }): LocalDate {
    val ciclo = LocalLifecycleOwner.current.lifecycle
    val dia by produceState(relogio().toLocalDate(), ciclo, s.fuso) {
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val agora = relogio()
                value = agora.toLocalDate()
                val amanha = agora.toLocalDate().plusDays(1).atStartOfDay(agora.zone)
                delay(Duration.between(agora, amanha).toMillis() + 1)
            }
        }
    }
    return dia
}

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

/** Quando a pessoa só [trocou] o de hoje, o celular do outro não toca de novo. */
fun contarHumor(s: Sessao.Juntos, humor: Humor, trocou: Boolean) {
    val dia = hoje(s).toString()
    // As regras exigem a frase.
    val campos = mapOf("autor" to s.uid, "dia" to dia, "humor" to humor.id, "frase" to "", "em" to FieldValue.serverTimestamp())
    Nuvem.semEsperar(
        "contando humor",
        Nuvem.avisando("avisarHumor", mapOf("dia" to dia, "trocou" to trocou)) {
            set(Nuvem.noCasal(s, "humores").document("${dia}_${s.uid}"), campos)
        },
    )
}
