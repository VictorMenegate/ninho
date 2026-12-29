import { cert, initializeApp } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';
import { avisar } from './comum/avisos.ts';
import { varrer } from './contas/varrer.ts';
import { atender, parada } from './fila.ts';
import { filhotes } from './filhote/filhote.ts';
import { acertarWidget } from './filhote/retrato.ts';
import * as funcoes from './funcoes.ts';

// O JSON da conta de serviço, em base64. Sem ele, os emuladores: `npm run emuladores` diz onde eles estão.
const chave = process.env.CHAVE_DO_FIREBASE;
initializeApp(chave ? { credential: cert(JSON.parse(Buffer.from(chave, 'base64').toString())) } : { projectId: 'demo-ninho' });
const db = getFirestore();

/** Quem reinicia é o contêiner, e recomeçar do zero conserta qualquer queda: a fila está no banco. */
function cair(e: unknown): never {
  console.error('recomeçando', e);
  process.exit(1);
}

// Sem acesso ao banco, cai aqui, antes de dizer que atende.
await parada(db);
atender(db, { ...funcoes }, cair);
filhotes.on('mudou', (ref, antes, depois) => {
  acertarWidget(ref, antes, depois, avisar).catch((e) => console.warn('widget do filhote', e));
});
setInterval(() => parada(db).then((sim) => sim && cair('fila parada'), cair), 5 * 60_000);
const faxina = () => void varrer(db).catch((e) => console.warn('faxina', e));
faxina();
setInterval(faxina, 6 * 60 * 60_000);
process.once('SIGTERM', () => process.exit(0));
console.log('atendendo');
