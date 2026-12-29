import { setTimeout as esperar } from 'node:timers/promises';
import { Timestamp, type Firestore, type QueryDocumentSnapshot } from 'firebase-admin/firestore';
import type { Funcao } from './comum/chamada.ts';
import { ErroDeRegra } from './comum/erros.ts';

/** O app espera isto e desiste. Chamada mais velha não se faz: quem pediu já viu o erro e pode ter pedido de novo. */
const VALE_MS = 15_000;
/** O tempo de o aparelho ler a resposta antes de ela ser apagada. */
const LEITURA_MS = 60_000;
const SOBRA_MS = 3 * LEITURA_MS;

const fila = (db: Firestore) => db.collection('chamadas');

/**
 * O app deixa a chamada num documento e lê a resposta no mesmo lugar, então este processo só faz conexões de saída:
 * não tem porta, endereço nem certificado. O que chegou com ele parado é a primeira coisa que ele recebe ao voltar.
 */
export function atender(db: Firestore, funcoes: Record<string, Funcao>, aoCair: (e: Error) => void, leituraMs = LEITURA_MS) {
  return fila(db).onSnapshot((foto) => {
    for (const { type, doc } of foto.docChanges()) {
      if (type === 'added') void atenderUma(doc, funcoes, foto.readTime.toMillis(), leituraMs).catch((e) => console.error('fila', e));
    }
  }, aoCair);
}

async function atenderUma(doc: QueryDocumentSnapshot, funcoes: Record<string, Funcao>, agora: number, leituraMs: number) {
  const { de, funcao, dados, em, resposta, erro } = doc.data();
  const f = Object.hasOwn(funcoes, funcao) ? funcoes[funcao] : undefined;
  const espera = f?.espera ?? true;
  const passou = resposta !== undefined || erro !== undefined || (espera && agora - em.toMillis() > VALE_MS);
  if (!passou) {
    const volta = await responder(f, funcao, de, dados);
    if (espera) {
      await doc.ref.update(volta);
      await esperar(leituraMs);
    }
  }
  await doc.ref.delete();
}

async function responder(f: Funcao | undefined, funcao: string, de: string, dados: Record<string, unknown>) {
  try {
    if (!f) throw new Error('função desconhecida');
    return { resposta: (await f.acao({ uid: de }, dados)) ?? {} };
  } catch (e) {
    if (e instanceof ErroDeRegra) return { erro: e.motivo };
    console.error(funcao, e);
    return { erro: 'servidor' };
  }
}

/** Nada fica na fila tanto tempo. Se ficou, a escuta parou sem avisar. */
export async function parada(db: Firestore, agora = Date.now()) {
  return !(await fila(db).where('em', '<', Timestamp.fromMillis(agora - SOBRA_MS)).limit(1).get()).empty;
}
