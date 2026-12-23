package com.victormenegate.ninho.nuvem

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import com.victormenegate.ninho.BuildConfig
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Traco
import com.victormenegate.ninho.desenho.lerTracos
import com.victormenegate.ninho.desenho.paraTexto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

sealed interface Sessao {
    data object Carregando : Sessao
    data object Fora : Sessao
    data class SemCasal(val uid: String) : Sessao
    data class Juntos(val uid: String, val casalId: String, val outroUid: String, val outroNome: String) : Sessao
}

data class DesenhoGuardado(val id: String, val autor: String, val em: Long, val desenho: Desenho)

class FalhaDeConvite(val motivo: String) : Exception(motivo)

object Nuvem {
    private const val TAG = "Nuvem"

    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()
    private val funcoes get() = FirebaseFunctions.getInstance("southamerica-east1")

    val uid: String? get() = auth.currentUser?.uid

    fun iniciar(contexto: Context) {
        if (!BuildConfig.EMULADOR) return
        FirebaseApp.initializeApp(
            contexto,
            FirebaseOptions.Builder()
                .setProjectId("demo-ninho")
                .setApplicationId("1:1:android:1")
                .setApiKey("demo")
                .build(),
        )
        // Vale no aparelho e no emulador, com `adb reverse` nas três portas.
        auth.useEmulator("localhost", 9099)
        db.useEmulator("localhost", 8080)
        funcoes.useEmulator("localhost", 5001)
    }

    // ---- entrada ----

    suspend fun entrar(tela: Activity) {
        val webId = tela.resources.getIdentifier("default_web_client_id", "string", tela.packageName)
        check(webId != 0) { "google-services.json sem cliente web" }
        val pedido = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(tela.getString(webId)).build())
            .build()
        val resposta = CredentialManager.create(tela).getCredential(tela, pedido)
        val google = GoogleIdTokenCredential.createFrom(resposta.credential.data)
        auth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await()
    }

    /** Só existe com os emuladores: eles aceitam uma identidade do Google sem assinatura. */
    suspend fun entrarDeTeste(nome: String) {
        check(BuildConfig.EMULADOR)
        val id = nome.lowercase()
        val token = """{"sub":"$id","email":"$id@example.com","email_verified":true,"name":"$nome"}"""
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }

    suspend fun sair(contexto: Context) {
        // Sem isto o aparelho continuaria recebendo os desenhos da conta que saiu.
        tentar("esquecendo aparelho") {
            withTimeout(5_000) {
                val instalacao = FirebaseInstallations.getInstance().id.await()
                db.document("usuarios/$uid/aparelhos/$instalacao").delete().await()
            }
        }
        auth.signOut()
        tentar("limpando credencial") {
            CredentialManager.create(contexto).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private suspend fun tentar(oque: String, acao: suspend () -> Unit) = try {
        acao()
    } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        Log.w(TAG, oque, e)
        Unit
    }

    // ---- quem somos ----

    @OptIn(ExperimentalCoroutinesApi::class)
    fun sessao(): Flow<Sessao> = usuario().flatMapLatest { uid ->
        if (uid == null) flowOf(Sessao.Fora) else documento("usuarios/$uid").map { it.getString("casalId") }
            .distinctUntilChanged()
            .flatMapLatest { casalId ->
                if (casalId == null) flowOf(Sessao.SemCasal(uid))
                else documento("casais/$casalId").map { juntos(uid, it) ?: Sessao.Carregando }
            }
    }.distinctUntilChanged()

    private fun usuario(): Flow<String?> = callbackFlow {
        val ouvinte = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(ouvinte)
        awaitClose { auth.removeAuthStateListener(ouvinte) }
    }.distinctUntilChanged()

    private fun documento(caminho: String): Flow<DocumentSnapshot> = callbackFlow {
        val ouvinte = db.document(caminho).addSnapshotListener { d, erro ->
            if (erro != null) Log.w(TAG, "ouvindo $caminho", erro)
            // Vazio vindo do cache só quer dizer que ainda não chegou do servidor.
            if (d != null && (d.exists() || !d.metadata.isFromCache)) trySend(d)
        }
        awaitClose { ouvinte.remove() }
    }

    @Suppress("UNCHECKED_CAST")
    private fun juntos(uid: String, casal: DocumentSnapshot): Sessao.Juntos? {
        val outro = (casal.get("membros") as? List<String>)?.firstOrNull { it != uid } ?: return null
        val nome = (casal.get("nomes") as? Map<String, String>)?.get(outro) ?: return null
        return Sessao.Juntos(uid, casal.id, outro, nome)
    }

    /** Leitura única, para quando o app acorda em segundo plano. */
    suspend fun sessaoAgora(): Sessao.Juntos? {
        val eu = uid ?: return null
        val casalId = db.document("usuarios/$eu").get().await().getString("casalId") ?: return null
        return juntos(eu, db.document("casais/$casalId").get().await())
    }

    // ---- convite ----

    data class Convite(val codigo: String, val expiraEm: Long)

    suspend fun criarConvite(): Convite {
        val r = chamar("criarConvite", null)
        return Convite(r["codigo"] as String, (r["expiraEm"] as Number).toLong())
    }

    suspend fun aceitarConvite(codigo: String) {
        chamar("aceitarConvite", mapOf("codigo" to codigo))
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun chamar(nome: String, dados: Any?): Map<String, Any?> = try {
        funcoes.getHttpsCallable(nome).call(dados).await().data as Map<String, Any?>
    } catch (e: FirebaseFunctionsException) {
        val motivo = (e.details as? Map<String, Any?>)?.get("motivo") as? String
        throw if (motivo != null) FalhaDeConvite(motivo) else e
    }

    // ---- desenhos ----

    private fun desenhos(casalId: String) = db.collection("casais/$casalId/desenhos")

    /** Sem internet, o Firestore guarda e manda quando voltar; por isso não se espera o servidor. */
    fun enviar(s: Sessao.Juntos, desenho: Desenho) {
        desenhos(s.casalId).add(
            mapOf(
                "autor" to s.uid,
                "papel" to desenho.papel,
                "tracos" to desenho.tracos.paraTexto(),
                "criadoEm" to FieldValue.serverTimestamp(),
            ),
        ).addOnFailureListener { Log.w(TAG, "enviando desenho", it) }
    }

    fun recentes(casalId: String): Flow<List<DesenhoGuardado>> = callbackFlow {
        val ouvinte = desenhos(casalId).orderBy("criadoEm", Query.Direction.DESCENDING).limit(30)
            .addSnapshotListener { q, erro ->
                if (erro != null) Log.w(TAG, "ouvindo desenhos", erro)
                if (q != null) trySend(q.documents.mapNotNull(::ler))
            }
        awaitClose { ouvinte.remove() }
    }

    suspend fun ultimoDoOutro(s: Sessao.Juntos): DesenhoGuardado? =
        desenhos(s.casalId).whereEqualTo("autor", s.outroUid)
            .orderBy("criadoEm", Query.Direction.DESCENDING).limit(1)
            .get(Source.SERVER).await().documents.firstOrNull()?.let(::ler)

    private fun ler(d: DocumentSnapshot): DesenhoGuardado? {
        val tracos: List<Traco> = lerTracos(d.getString("tracos") ?: return null)
        val em = d.getTimestamp("criadoEm", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return DesenhoGuardado(
            d.id,
            d.getString("autor") ?: return null,
            em.toDate().time,
            Desenho(d.getLong("papel")?.toInt() ?: -1, tracos),
        )
    }

    // ---- aparelho ----

    /** O id vai para o servidor por [registrarAparelho], quando o Firebase chama de volta. */
    suspend fun pedirRegistro() {
        FirebaseMessaging.getInstance().register().await()
    }

    suspend fun registrarAparelho(instalacao: String) {
        val eu = uid ?: return
        db.document("usuarios/$eu/aparelhos/$instalacao").set(mapOf("em" to FieldValue.serverTimestamp())).await()
    }
}
