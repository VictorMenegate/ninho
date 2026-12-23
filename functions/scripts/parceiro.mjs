// Faz o papel da outra pessoa nos emuladores, para testar com um celular só.
//   node scripts/parceiro.mjs aceitar 123456
//   node scripts/parceiro.mjs desenhar [semente]
import { deleteApp, initializeApp } from 'firebase/app';
import { connectAuthEmulator, getAuth, GoogleAuthProvider, signInWithCredential } from 'firebase/auth';
import { addDoc, collection, connectFirestoreEmulator, doc, getDoc, getFirestore, serverTimestamp } from 'firebase/firestore';
import { connectFunctionsEmulator, getFunctions, httpsCallable } from 'firebase/functions';

const [acao, valor = '1'] = process.argv.slice(2);
const app = initializeApp({ projectId: 'demo-ninho', apiKey: 'demo' });
const auth = getAuth(app);
connectAuthEmulator(auth, 'http://localhost:9099', { disableWarnings: true });
const db = getFirestore(app);
connectFirestoreEmulator(db, 'localhost', 8080);
const funcoes = getFunctions(app, 'southamerica-east1');
connectFunctionsEmulator(funcoes, 'localhost', 5001);

const beto = JSON.stringify({ sub: 'beto', email: 'beto@example.com', email_verified: true, name: 'Beto' });
const { user } = await signInWithCredential(auth, GoogleAuthProvider.credential(beto));

function coracao(semente) {
  const cores = ['ffe8655a', 'ff3f8fd2', 'ff8a5bb8', 'ff4f9d5b'];
  const pontos = [];
  for (let i = 0; i <= 60; i++) {
    const t = (i / 60) * 2 * Math.PI;
    const x = 16 * Math.sin(t) ** 3;
    const y = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
    pontos.push(Math.round(500 + x * 20), Math.round(470 - y * 20));
  }
  return `${cores[semente % cores.length]}|48|${pontos.join(' ')}`;
}

if (acao === 'aceitar') {
  console.log((await httpsCallable(funcoes, 'aceitarConvite')({ codigo: valor })).data);
} else if (acao === 'desenhar') {
  const casalId = (await getDoc(doc(db, 'usuarios', user.uid))).get('casalId');
  const d = await addDoc(collection(db, `casais/${casalId}/desenhos`), {
    autor: user.uid,
    papel: 0xfffff1d2 | 0,
    tracos: coracao(Number(valor)),
    criadoEm: serverTimestamp(),
  });
  console.log(d.id);
} else {
  console.error('use: aceitar <código> | desenhar [semente]');
  process.exitCode = 1;
}
await deleteApp(app);
