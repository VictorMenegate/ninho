// Faz o papel da outra pessoa nos emuladores, para testar com um celular só.
//   node scripts/parceiro.mjs aceitar 123456
//   node scripts/parceiro.mjs desenhar [semente]
// Cada ação é um arquivo em scripts/parceiro/.
import { existsSync, readdirSync } from 'node:fs';
import { deleteApp, initializeApp } from 'firebase/app';
import { connectAuthEmulator, getAuth, GoogleAuthProvider, signInWithCredential } from 'firebase/auth';
import { addDoc, collection, connectFirestoreEmulator, doc, getDoc, getFirestore, onSnapshot, serverTimestamp } from 'firebase/firestore';

const [acao = '', ...args] = process.argv.slice(2);
const pasta = new URL('./parceiro/', import.meta.url);
const arquivo = new URL(`${acao}.mjs`, pasta);
if (!/^[a-z-]+$/.test(acao) || !existsSync(arquivo)) {
  console.error('ações:', readdirSync(pasta).map((f) => f.replace('.mjs', '')).join(', '));
  process.exit(1);
}

const app = initializeApp({ projectId: 'demo-ninho', apiKey: 'demo' });
const auth = getAuth(app);
connectAuthEmulator(auth, 'http://localhost:9099', { disableWarnings: true });
const db = getFirestore(app);
connectFirestoreEmulator(db, 'localhost', 8080);

const beto = JSON.stringify({ sub: 'beto', email: 'beto@example.com', email_verified: true, name: 'Beto' });
const { user } = await signInWithCredential(auth, GoogleAuthProvider.credential(beto));
const eu = await getDoc(doc(db, 'usuarios', user.uid));
const casalId = eu.get('casalId');
const casal = casalId ? await getDoc(doc(db, 'casais', casalId)) : null;

/** Como o app: a chamada entra na fila, e a resposta vem no mesmo documento. */
async function chamar(funcao, dados) {
  const chamada = await addDoc(collection(db, 'chamadas'), { de: user.uid, funcao, dados, em: serverTimestamp() });
  return new Promise((pronto, falhou) => {
    const chega = onSnapshot(chamada, (d) => {
      const { resposta, erro } = d.data() ?? {};
      if (!resposta && !erro) return;
      chega();
      if (erro) falhou(new Error(erro));
      else pronto(resposta);
    });
  });
}

const { default: fazer } = await import(arquivo);
const resultado = await fazer({
  db,
  uid: user.uid,
  casalId,
  outro: casal?.get('membros').find((m) => m !== user.uid),
  chamar,
  args,
});
console.log(resultado);
await deleteApp(app);
