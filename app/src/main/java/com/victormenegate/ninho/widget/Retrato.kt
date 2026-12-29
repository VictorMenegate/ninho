package com.victormenegate.ninho.widget

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.glance.appwidget.updateAll
import com.google.firebase.firestore.Source
import com.victormenegate.ninho.aviso.Recebido
import com.victormenegate.ninho.aviso.prenderPedidos
import com.victormenegate.ninho.datas.Data
import com.victormenegate.ninho.datas.lerData
import com.victormenegate.ninho.filhote.Filhote
import com.victormenegate.ninho.filhote.Lugar
import com.victormenegate.ninho.filhote.Necessidade
import com.victormenegate.ninho.filhote.Tesouro
import com.victormenegate.ninho.humor.Humor
import com.victormenegate.ninho.humor.hoje
import com.victormenegate.ninho.nuvem.Nuvem
import com.victormenegate.ninho.pedidos.Espera
import com.victormenegate.ninho.pedidos.oQueEsperaAgora
import com.victormenegate.ninho.tela.Paleta
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

/**
 * O que os widgets mostram, guardado no aparelho. Nada calculado fica aqui: o quanto ele caiu e
 * quantos dias faltam saem na hora de desenhar.
 */
data class Retrato(
    val outroNome: String,
    val minhaCor: Paleta,
    val corDoOutro: Paleta,
    val fuso: String,
    val filhote: Filhote,
    val humor: Humor? = null,
    val humorDia: LocalDate? = null,
    val datas: List<Data> = emptyList(),
    /** Pedidos e vales que esperam por mim: é deles que sai a notificação presa. */
    val esperando: List<Espera> = emptyList(),
) {
    fun hojeEm(agora: Long): LocalDate = java.time.Instant.ofEpochMilli(agora).atZone(ZoneId.of(fuso)).toLocalDate()

    /** O humor do outro, só enquanto for o de hoje. */
    fun humorDeHoje(agora: Long): Humor? = humor.takeIf { humorDia == hojeEm(agora) }

    companion object {
        private val trava = Mutex()

        /** Uma sessão do Glance já aberta só redesenha quando este número muda. */
        val versao = MutableStateFlow(0)

        private fun notas(c: Context) = c.getSharedPreferences("retrato", Context.MODE_PRIVATE)

        fun ler(c: Context): Retrato? {
            val texto = notas(c).getString("retrato", null) ?: return null
            return try {
                deTexto(texto)
            } catch (e: Exception) {
                Log.w("Retrato", "lendo a cópia", e)
                null
            }
        }

        /** [aindaVale] é olhado dentro da trava: quem saiu da conta no meio da leitura não é regravado. */
        suspend fun guardar(c: Context, retrato: Retrato?, aindaVale: () -> Boolean = { true }) = trava.withLock {
            if (!aindaVale()) return@withLock
            notas(c).edit(commit = true) {
                if (retrato == null) clear() else putString("retrato", retrato.paraTexto())
            }
            versao.value++
        }

        /** Com o app aberto a lista chega ao vivo, antes da próxima releitura. Nenhum widget a mostra. */
        suspend fun esperam(c: Context, esperando: List<Espera>) = trava.withLock {
            val atual = ler(c) ?: return@withLock
            if (atual.esperando != esperando) notas(c).edit(commit = true) {
                putString("retrato", atual.copy(esperando = esperando).paraTexto())
            }
        }

        suspend fun esquecer(c: Context) {
            guardar(c, null)
            redesenhar(c)
        }

        private fun Retrato.paraTexto(): String = JSONObject()
            .put("outroNome", outroNome)
            .put("minhaCor", minhaCor.id)
            .put("corDoOutro", corDoOutro.id)
            .put("fuso", fuso)
            .put("nome", filhote.nome)
            .put("cenario", filhote.cenario)
            .put("mora", filhote.mora)
            .put("pecas", JSONArray(filhote.lar.pecas))
            .put("vestindo", JSONObject(filhote.vestindo.mapKeys { it.key.id }))
            .put(
                "necessidades",
                JSONObject(filhote.necessidades.map { (n, m) -> n.id to JSONObject().put("valor", m.valor).put("em", m.em) }.toMap()),
            )
            .put("tesouroDia", filhote.tesouro?.dia)
            .put("humor", humor?.id)
            .put("humorDia", humorDia?.toString())
            .put(
                "datas",
                JSONArray(
                    datas.map {
                        JSONObject().put("id", it.id).put("titulo", it.titulo).put("dia", it.dia.toString())
                            .put("todoAno", it.todoAno).put("icone", it.icone)
                    },
                ),
            )
            .put("esperando", JSONArray(esperando.map { JSONObject().put("id", it.id).put("tipo", it.tipo.name).put("titulo", it.titulo) }))
            .toString()

        private fun deTexto(texto: String): Retrato {
            val o = JSONObject(texto)
            val vestindo = o.getJSONObject("vestindo")
            val necessidades = o.getJSONObject("necessidades")
            val datas = o.getJSONArray("datas")
            return Retrato(
                outroNome = o.getString("outroNome"),
                minhaCor = Paleta.de(o.getString("minhaCor")),
                corDoOutro = Paleta.de(o.getString("corDoOutro")),
                fuso = o.getString("fuso"),
                filhote = Filhote(
                    nome = o.getString("nome"),
                    nasceu = 0,
                    xp = 0,
                    necessidades = Necessidade.entries.filter { necessidades.has(it.id) }.associateWith {
                        val m = necessidades.getJSONObject(it.id)
                        Filhote.Medida(m.getDouble("valor"), m.getLong("em"))
                    },
                    vestindo = Lugar.entries.filter { vestindo.has(it.id) }.associateWith { vestindo.getString(it.id) },
                    cenario = o.getString("cenario"),
                    mora = o.optString("mora").ifEmpty { null },
                    pecas = o.optJSONArray("pecas")?.let { p -> List(p.length(), p::getString) }.orEmpty().toSet(),
                    tesouro = o.optString("tesouroDia").takeIf { it.isNotEmpty() }?.let { Tesouro(it, "", 0, null) },
                ),
                humor = Humor.de(o.optString("humor")),
                humorDia = o.optString("humorDia").takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
                datas = List(datas.length()) {
                    val d = datas.getJSONObject(it)
                    Data(d.getString("id"), d.getString("titulo"), LocalDate.parse(d.getString("dia")), d.getBoolean("todoAno"), d.getString("icone"), "")
                },
                // A cópia gravada pela versão anterior do app não tem a lista.
                esperando = o.optJSONArray("esperando")?.let { lista ->
                    List(lista.length()) {
                        val e = lista.getJSONObject(it)
                        Espera(e.getString("id"), Espera.Tipo.valueOf(e.getString("tipo")), e.getString("titulo"))
                    }
                }.orEmpty(),
            )
        }
    }
}

private suspend fun redesenhar(c: Context) {
    WidgetDesenho().updateAll(c)
    WidgetFilhote().updateAll(c)
    WidgetNosso().updateAll(c)
}

/**
 * Lê o casal uma vez e redesenha os widgets. Sem casal, limpa. Devolve false quando a leitura falhou;
 * os widgets redesenham assim mesmo, com a cópia antiga, para o tempo passar neles.
 */
suspend fun atualizarRetrato(contexto: Context): Boolean {
    val deuCerto = try {
        val eu = Nuvem.uid
        val s = Nuvem.sessaoAgora()
        // O par se separou ou apagou a conta: o desenho e os avisos dele também saem deste celular.
        if (s == null && Retrato.ler(contexto) != null) {
            Recebido.esquecer(contexto)
            return true
        }
        val retrato = s?.let {
            val filhote = Nuvem.noCasal(s, "filhote").document("atual").get().await()
            // Sem alcançar o servidor, a leitura comum devolve vazio e sem erro, e o humor novo passaria por velho.
            val humor = Nuvem.noCasal(s, "humores").whereEqualTo("dia", hoje(s).toString()).get(Source.SERVER).await()
                .documents.firstOrNull { it.getString("autor") == s.outroUid }
            val datas = Nuvem.noCasal(s, "datas").get().await().documents.mapNotNull(::lerData)
            Retrato(
                s.outroNome, s.minhaCor, s.corDoOutro, s.fuso,
                Filhote.de(filhote.data.orEmpty()),
                Humor.de(humor?.getString("humor")),
                humor?.getString("dia")?.let(LocalDate::parse),
                datas,
                oQueEsperaAgora(s),
            )
        }
        Retrato.guardar(contexto, retrato) { Nuvem.uid == eu }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Retrato", "atualizando", e)
        Retrato.versao.value++
        false
    }
    redesenhar(contexto)
    prenderPedidos(contexto)
    return deuCerto
}
