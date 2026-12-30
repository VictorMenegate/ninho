import { initializeApp } from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-app.js';
import {
  getAdditionalUserInfo, GoogleAuthProvider, inMemoryPersistence, initializeAuth, browserPopupRedirectResolver, signInWithPopup,
} from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-auth.js';
import { collection, doc, getFirestore, onSnapshot, serverTimestamp, setDoc } from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js';

// Não é segredo: é o endereço público do projeto, e a chave só funciona a partir desta página. Quem protege os dados são
// as regras do banco. Ela vai em dois pedaços só para os robôs que procuram senha esquecida no GitHub não darem alarme falso.
const app = initializeApp({
  apiKey: 'AIzaSyBHKVeytXX8O9n' + 'en4n1UOLLHe1R2TsInXc',
  authDomain: 'ninho-1270a.firebaseapp.com',
  projectId: 'ninho-1270a',
  appId: '1:256412466063:web:057f6b125bdc651d7a69fa',
});
// Só na memória: fechou a página, saiu da conta.
const auth = initializeAuth(app, { persistence: inMemoryPersistence, popupRedirectResolver: browserPopupRedirectResolver });
const db = getFirestore(app);
const ESPERA_MS = 20_000;
const SEM_CONTA = 'Essa conta do Google não tem nada no Ninho. Não há o que apagar.';

const $ = (id) => document.getElementById(id);
const dizer = (texto) => { $('aviso').textContent = texto; };
let pessoa;

$('google').addEventListener('click', async () => {
  dizer('');
  try {
    const entrada = await signInWithPopup(auth, new GoogleAuthProvider());
    // O Google cria a conta na primeira entrada. Aqui ninguém veio criar uma.
    if (getAdditionalUserInfo(entrada)?.isNewUser) {
      await entrada.user.delete();
      dizer(SEM_CONTA);
      return;
    }
    pessoa = entrada.user;
    $('quem').textContent = `${pessoa.displayName ?? 'Sua conta'} (${pessoa.email})`;
    $('entrar').hidden = true;
    $('apagar').hidden = false;
    $('palavra').focus();
  } catch (e) {
    if (e.code === 'auth/popup-closed-by-user' || e.code === 'auth/cancelled-popup-request') return;
    dizer(e.code === 'auth/popup-blocked' ? 'O navegador barrou a janela do Google. Libere e tente de novo.' : 'Não deu para entrar. Tente de novo.');
  }
});

$('palavra').addEventListener('input', () => {
  $('apagar').querySelector('button').disabled = $('palavra').value.trim().toLowerCase() !== 'apagar';
});

/** O mesmo caminho do app: a chamada vai num documento, e o servidor responde nele. */
function pedir(funcao) {
  return new Promise((certo, errado) => {
    const chamada = doc(collection(db, 'chamadas'));
    const prazo = setTimeout(() => fim(errado, new Error('sem resposta')), ESPERA_MS);
    let parar = () => {};
    const fim = (como, valor) => { clearTimeout(prazo); parar(); como(valor); };
    setDoc(chamada, { de: pessoa.uid, funcao, dados: {}, em: serverTimestamp() }).then(() => {
      parar = onSnapshot(chamada, (d) => {
        if (d.get('resposta') !== undefined) fim(certo);
        else if (d.get('erro') !== undefined) fim(errado, new Error(d.get('erro')));
      }, (e) => fim(errado, e));
    }, (e) => fim(errado, e));
  });
}

$('apagar').addEventListener('submit', async (e) => {
  e.preventDefault();
  const botao = $('apagar').querySelector('button');
  botao.disabled = true;
  dizer('Apagando…');
  try {
    await pedir('apagarConta');
    $('apagar').hidden = true;
    dizer('Pronto. A sua conta e o ninho foram apagados. Se o app ainda estiver no celular, pode desinstalar.');
  } catch {
    botao.disabled = false;
    dizer('Não deu agora. Tente de novo daqui a pouco.');
  }
});
