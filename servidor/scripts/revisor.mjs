// O casal de mentira que a Play Store usa para revisar o app, já junto e com o que ver.
//   node scripts/revisor.mjs            cria, ou refaz do zero, e mostra o e-mail e a senha
//   node scripts/revisor.mjs apagar
// Para o banco de verdade, CHAVE=conta.json na frente, com o servidor no ar. Sem ela, os emuladores.
// A entrada por e-mail e senha precisa estar ligada no Firebase. No app, ela abre segurando o “Ninho” da primeira tela.
import { randomBytes } from 'node:crypto';
import { FieldValue } from 'firebase-admin/firestore';
import { diaEm, FUSO_PADRAO } from '../src/comum/dias.ts';
import { auth, db } from './banco.mjs';
import { coracao } from './parceiro/desenhar.mjs';

const REVISOR = { uid: 'revisor-da-loja', email: 'revisor@example.com', displayName: 'Ana' };
const PAR = { uid: 'par-do-revisor', displayName: 'Beto' };

/** O mesmo caminho do app: a chamada entra na fila, e a resposta vem no mesmo documento. */
async function chamar({ uid }, funcao, dados = {}) {
  const chamada = await db.collection('chamadas').add({ de: uid, funcao, dados, em: FieldValue.serverTimestamp() });
  return new Promise((pronto, falhou) => {
    const prazo = setTimeout(() => falhou(new Error(`${funcao}: sem resposta. O servidor está no ar?`)), 15_000);
    const parar = chamada.onSnapshot((d) => {
      const { resposta, erro } = d.data() ?? {};
      if (!resposta && !erro) return;
      clearTimeout(prazo);
      parar();
      if (erro) falhou(new Error(`${funcao}: ${erro}`));
      else pronto(resposta);
    }, falhou);
  });
}

async function apagar() {
  for (const pessoa of [REVISOR, PAR]) {
    if (await auth.getUser(pessoa.uid).catch(() => null)) await chamar(pessoa, 'apagarConta');
  }
}

async function criar() {
  const password = randomBytes(9).toString('base64url');
  await auth.createUser({ ...REVISOR, password, emailVerified: true });
  await auth.createUser(PAR);
  const { codigo } = await chamar(REVISOR, 'criarConvite');
  const { casalId } = await chamar(PAR, 'aceitarConvite', { codigo, fuso: FUSO_PADRAO });

  // Ossinhos para comprar e um nível em que quase tudo já abriu: quem revisa não tem meses para jogar.
  const casal = db.doc(`casais/${casalId}`);
  await casal.update({ ossinhos: { [REVISOR.uid]: 150, [PAR.uid]: 150 } });
  await casal.collection('filhote').doc('atual').update({ nivel: 20, xp: 800, pontos: 0 });

  const em = FieldValue.serverTimestamp();
  const dia = diaEm(FUSO_PADRAO, Date.now());
  const por = (colecao, dados) => casal.collection(colecao).add({ ...dados, em });
  await Promise.all([
    chamar(PAR, 'mandarRecado', { id: 'recado', texto: 'Cheguei bem. Saudade!' }),
    chamar(PAR, 'criarPedido', { id: 'pedido', tamanho: 'medio', titulo: 'Buscar o bolo', repete: null }),
    casal.collection('desenhos').add({ autor: PAR.uid, papel: 0xfffff1d2 | 0, tracos: coracao(0), criadoEm: em }),
    casal.collection('humores').doc(`${dia}_${PAR.uid}`).set({ autor: PAR.uid, dia, humor: 'apaixonado', frase: '', em }),
    por('datas', { titulo: 'Namoro', dia: '2024-06-12', todoAno: true, icone: 'coracao', autor: PAR.uid }),
    por('afazeres', { texto: 'Ver o pôr do sol', feito: false, dia: null, autor: PAR.uid, feitoPor: null, tipo: 'passeio' }),
    por('afazeres', { texto: 'Fazer pizza', feito: false, dia: null, autor: REVISOR.uid, feitoPor: null, tipo: 'comer' }),
    por('mercado', { texto: 'Café', pegoPor: null, autor: PAR.uid }),
    por('vales', { titulo: 'Massagem', preco: 20, de: PAR.uid }),
  ]);
  console.log(`e-mail  ${REVISOR.email}\nsenha   ${password}`);
}

await apagar();
if (process.argv[2] === 'apagar') console.log('apagado');
else await criar();
process.exit(0);
