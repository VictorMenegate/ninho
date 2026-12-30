package com.victormenegate.ninho.nuvem

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.TransactionOptions
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import com.victormenegate.ninho.BuildConfig
import com.victormenegate.ninho.MainActivity
import com.victormenegate.ninho.aviso.Recebido
import com.victormenegate.ninho.desenho.BRANCO
import com.victormenegate.ninho.desenho.Desenho
import com.victormenegate.ninho.desenho.Rascunho
import com.victormenegate.ninho.desenho.lerTracos
import com.victormenegate.ninho.desenho.paraTexto
import com.victormenegate.ninho.tela.Paleta
import com.victormenegate.ninho.tela.Ultimos
import java.time.LocalDate
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

data class DesenhoGuardado(val id: String, val autor: String, val em: Long, val desenho: Desenho)

object Nuvem {
    private const val TAG = "Nuvem"

    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()

    val uid: String? get() = auth.currentUser?.uid

    /** A última vez em que o app saiu da frente ou leu algo com ele atrás. */
    @Volatile private var usadaEm = 0L

    fun foiParaTras() {
        usadaEm = SystemClock.elapsedRealtime()
    }

    /**
     * Antes de ler, com o app ainda atrás. Ali a conexão morre calada fácil, e quem volta veria a tela parada até o
     * Firestore notar: a que ficou 30 s sem uso se refaz, o que custa menos de meio segundo.
     */
    fun acordar() {
        if (MainActivity.naFrente) return
        val agora = SystemClock.elapsedRealtime()
        if (usadaEm > 0 && agora - usadaEm > 30_000) largarConexoes("sem uso há ${(agora - usadaEm) / 1_000} s")
        usadaEm = agora
    }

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
        // Vale no aparelho e no emulador, com `adb reverse` nas duas portas.
        auth.useEmulator("localhost", 9099)
        db.useEmulator("localhost", 8080)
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

    /** Para a revisão da loja: ninguém cria conta assim, só entra em uma que já existe. */
    suspend fun entrarComSenha(email: String, senha: String) {
        auth.signInWithEmailAndPassword(email, senha).await()
    }

    /** Só existe com os emuladores: eles aceitam uma identidade do Google sem assinatura. */
    suspend fun entrarDeTeste(nome: String) {
        check(BuildConfig.EMULADOR)
        val id = nome.lowercase()
        val token = """{"sub":"$id","email":"$id@example.com","email_verified":true,"name":"$nome"}"""
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }

    val saindo = MutableStateFlow(false)

    suspend fun sair(contexto: Context) = ateOFim(saindo) {
        // Sem isto o aparelho continuaria recebendo os desenhos da conta que saiu.
        tentar("esquecendo aparelho") {
            withTimeout(5_000) {
                val instalacao = FirebaseInstallations.getInstance().id.await()
                db.document("usuarios/$uid/aparelhos/$instalacao").delete().await()
            }
        }
        uid?.let { Rascunho.arquivo(contexto, it).delete() }
        auth.signOut()
        esquecerPar(contexto)
        tentar("limpando credencial") {
            CredentialManager.create(contexto).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    /** Um deixa de ver e de mandar qualquer coisa ao outro. No servidor o ninho espera 30 dias; aqui não sobra nada dele. */
    suspend fun separar(contexto: Context) {
        chamar("separar")
        esquecerPar(contexto)
    }

    /** Nem o desenho no widget, nem o aviso na gaveta, nem o que as telas já tinham lido. */
    suspend fun esquecerPar(contexto: Context) {
        Recebido.esquecer(contexto)
        Ultimos.esquecer()
    }

    /** Some do servidor com a conta e com o ninho dos dois. Depois é [sair]. */
    suspend fun apagarConta() {
        chamar("apagarConta")
    }

    suspend fun denunciar(motivo: String, texto: String) {
        chamar("denunciar", mapOf("motivo" to motivo, "texto" to texto))
    }

    /** Roda inteira mesmo que a tela que pediu suma no meio; [rodando] é para o app cobrir tudo enquanto isso. */
    internal suspend fun ateOFim(rodando: MutableStateFlow<Boolean>, acao: suspend () -> Unit) = withContext(NonCancellable) {
        rodando.value = true
        try {
            acao()
        } finally {
            rodando.value = false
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
    @Suppress("UNCHECKED_CAST")
    fun sessao(): Flow<Sessao> = usuario().flatMapLatest { uid ->
        if (uid == null) flowOf(Sessao.Fora) else documento("usuarios/$uid")
            .map { it.getString("casalId") to Antes.de(it.get("antes") as? Map<String, Any?>) }
            .distinctUntilChanged()
            .flatMapLatest { (casalId, antes) ->
                if (casalId == null) flowOf(Sessao.SemCasal(uid, antes))
                // O par saiu: o ninho se fecha na hora, e a notícia disso no documento da pessoa pode vir bem depois.
                else enquantoAberto("casais/$casalId").map { if (it == null) Sessao.SemCasal(uid) else juntos(uid, it) ?: Sessao.Carregando }
            }
    }.distinctUntilChanged()

    private fun usuario(): Flow<String?> = callbackFlow {
        val ouvinte = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(ouvinte)
        awaitClose { auth.removeAuthStateListener(ouvinte) }
    }.distinctUntilChanged()

    fun documento(caminho: String): Flow<DocumentSnapshot> = enquantoAberto(caminho).filterNotNull()

    /** Termina em `null` quando as regras deixam de dar acesso ao documento. */
    private fun enquantoAberto(caminho: String): Flow<DocumentSnapshot?> = callbackFlow {
        val ouvinte = db.document(caminho).addSnapshotListener { d, erro ->
            if (erro != null) Log.w(TAG, "ouvindo $caminho", erro)
            if (erro?.fechado == true) trySend(null)
            // Vazio vindo do cache só quer dizer que ainda não chegou do servidor.
            if (d != null && (d.exists() || !d.metadata.isFromCache)) trySend(d)
        }
        awaitClose { ouvinte.remove() }
    }

    private val FirebaseFirestoreException.fechado get() = code == FirebaseFirestoreException.Code.PERMISSION_DENIED

    fun lista(consulta: Query): Flow<List<DocumentSnapshot>> = callbackFlow {
        val ouvinte = consulta.addSnapshotListener { q, erro ->
            if (erro != null) Log.w(TAG, "ouvindo lista", erro)
            if (q != null) trySend(q.documents)
        }
        awaitClose { ouvinte.remove() }
    }

    /** Coleção dentro do casal: `noCasal(s, "datas")`. */
    fun noCasal(s: Sessao.Juntos, colecao: String): CollectionReference = db.collection("casais/${s.casalId}/$colecao")

    /**
     * Escrita direta, sem esperar o servidor: sem internet o Firestore guarda e manda depois,
     * e a tela já mostra o valor novo.
     */
    fun semEsperar(oque: String, escrita: Task<*>) {
        escrita.addOnFailureListener { Log.w(TAG, oque, it) }
    }

    /**
     * Escrita direta que o outro precisa ver na hora: a [noticia] entra na fila do servidor no mesmo lote.
     * Ou vão as duas ou nenhuma, e sem internet as duas esperam juntas.
     */
    fun avisando(noticia: String, dados: Map<String, Any?> = emptyMap(), escrever: WriteBatch.() -> Unit): Task<Void> =
        db.runBatch { lote ->
            lote.escrever()
            lote.set(fila.document(), naFila(noticia, dados))
        }

    @Suppress("UNCHECKED_CAST")
    private fun juntos(uid: String, casal: DocumentSnapshot): Sessao.Juntos? {
        val outro = (casal.get("membros") as? List<String>)?.firstOrNull { it != uid } ?: return null
        val nomes = casal.get("nomes") as? Map<String, String> ?: return null
        val cores = casal.get("cores") as? Map<String, String> ?: emptyMap()
        val ossinhos = casal.get("ossinhos") as? Map<String, Number> ?: emptyMap()
        return Sessao.Juntos(
            uid = uid,
            casalId = casal.id,
            meuNome = nomes[uid] ?: return null,
            outroUid = outro,
            outroNome = nomes[outro] ?: return null,
            minhaCor = Paleta.de(cores[uid]),
            corDoOutro = Paleta.de(cores[outro]),
            ossinhos = ossinhos[uid]?.toInt() ?: 0,
            ossinhosDoOutro = ossinhos[outro]?.toInt() ?: 0,
            cuidados = DiasCuidados.de(casal.get("cuidados") as? Map<String, Any?>, casal.get("sequencia") as? Map<String, Any?>),
            ultimoPrograma = casal.getString("ultimoPrograma")?.let(LocalDate::parse),
            fuso = casal.getString("fuso") ?: "America/Sao_Paulo",
        )
    }

    /** Leitura única, para quando o app acorda em segundo plano. */
    suspend fun sessaoAgora(): Sessao.Juntos? {
        val eu = uid ?: return null
        acordar()
        val casalId = db.document("usuarios/$eu").get().await().getString("casalId") ?: return null
        return try {
            juntos(eu, db.document("casais/$casalId").get().await())
        } catch (e: FirebaseFirestoreException) {
            if (e.fechado) null else throw e
        }
    }

    // ---- convite ----

    /** [venceEm] é no relógio que conta desde que o celular ligou: a hora do sistema pode estar errada. */
    data class Convite(val codigo: String, val venceEm: Long) {
        companion object {
            fun de(r: Map<String, Any?>) = Convite(r["codigo"] as String, SystemClock.elapsedRealtime() + (r["valeMs"] as Number).toLong())
        }
    }

    suspend fun criarConvite(): Convite = Convite.de(chamar("criarConvite"))

    suspend fun aceitarConvite(codigo: String) {
        chamar("aceitarConvite", mapOf("codigo" to codigo, "fuso" to TimeZone.getDefault().id))
    }

    /** Diz a cor que quer, e não "troque": repetir um pedido que ficou sem resposta não pode desfazer a troca. */
    suspend fun trocarCores(minha: Paleta) {
        chamar("trocarCores", mapOf("minha" to minha.id))
    }

    // ---- servidor ----

    private val fila get() = db.collection("chamadas")

    private fun naFila(funcao: String, dados: Map<String, Any?>) =
        mapOf("de" to uid, "funcao" to funcao, "dados" to dados, "em" to FieldValue.serverTimestamp())

    /**
     * Deixa a chamada na fila e espera até 20 s pela resposta, que vem no mesmo documento.
     * Quando a regra do app não deixa, sai [FalhaDeRegra] com o motivo.
     */
    suspend fun chamar(nome: String, dados: Map<String, Any?> = emptyMap()): Map<String, Any?> = withTimeoutOrNull(20_000) {
        val chamada = fila.document()
        // O normal é 1 s. Uma vez só: em rede lenta, mas viva, recomeçar sempre não deixaria chegar nunca.
        val vigia = launch(Dispatchers.IO) {
            delay(4_000)
            largarConexoes("$nome sem resposta")
        }
        try {
            deixar(chamada, naFila(nome, dados))
            documento(chamada.path).mapNotNull { respostaDe(it.data.orEmpty()) }.first()
        } finally {
            vigia.cancel()
        }
    } ?: throw SemResposta("passou do tempo")

    private suspend fun deixar(chamada: DocumentReference, campos: Map<String, Any?>) {
        try {
            // Transação porque ela falha sem internet. Um `set` ficaria guardado e chegaria depois de a pessoa ter desistido.
            db.runTransaction(DUAS_VEZES) { it.set(chamada, campos); null }.await()
        } catch (e: FirebaseFirestoreException) {
            // As regras só deixam criar: negar a segunda vez quer dizer que a primeira chegou, e a confirmação se perdeu.
            if (!e.fechado) throw e
        }
    }

    private val DUAS_VEZES = TransactionOptions.Builder().setMaxAttempts(2).build()

    // ---- desenhos ----

    /** A tarefa só termina quando o servidor recebe; sem internet, o Firestore guarda e manda depois. */
    fun enviar(s: Sessao.Juntos, desenho: Desenho): Task<*> {
        val novo = noCasal(s, "desenhos").document()
        val campos = mapOf(
            "autor" to s.uid,
            "papel" to desenho.papel,
            "tracos" to desenho.tracos.paraTexto(),
            "criadoEm" to FieldValue.serverTimestamp(),
        )
        return avisando("avisarDesenho", mapOf("desenho" to novo.id)) { set(novo, campos) }.also { semEsperar("enviando desenho", it) }
    }

    fun recentes(s: Sessao.Juntos, quantos: Long = 30): Flow<List<DesenhoGuardado>> = flow {
        // Os traços de um desenho não mudam: ler de novo os 30 a cada aviso do banco travaria a tela.
        var lidos = emptyMap<String, DesenhoGuardado>()
        lista(noCasal(s, "desenhos").orderBy("criadoEm", Query.Direction.DESCENDING).limit(quantos)).collect { docs ->
            val agora = docs.mapNotNull { d -> ler(d, lidos[d.id]?.desenho) }
            lidos = agora.associateBy { it.id }
            emit(agora)
        }
    }.flowOn(Dispatchers.Default)

    private fun doOutro(s: Sessao.Juntos) = noCasal(s, "desenhos").whereEqualTo("autor", s.outroUid)
        .orderBy("criadoEm", Query.Direction.DESCENDING).limit(1)

    fun desenhoDoOutro(s: Sessao.Juntos): Flow<DesenhoGuardado?> =
        lista(doOutro(s)).map { it.firstOrNull()?.let(::ler) }.flowOn(Dispatchers.Default)

    suspend fun ultimoDoOutro(s: Sessao.Juntos): DesenhoGuardado? =
        doOutro(s).get(Source.SERVER).await().documents.firstOrNull()?.let(::ler)

    private fun ler(d: DocumentSnapshot, jaLido: Desenho? = null): DesenhoGuardado? {
        val em = d.getTimestamp("criadoEm", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        return DesenhoGuardado(
            d.id,
            d.getString("autor") ?: return null,
            em.toDate().time,
            jaLido ?: Desenho(d.getLong("papel")?.toInt() ?: BRANCO, lerTracos(d.getString("tracos") ?: return null)),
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
