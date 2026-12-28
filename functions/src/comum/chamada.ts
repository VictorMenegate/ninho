import type { DocumentReference, DocumentSnapshot, Firestore, Transaction } from 'firebase-admin/firestore';
import { HttpsError, onCall, type CallableRequest } from 'firebase-functions/v2/https';
import { ErroDeRegra } from './erros.js';

export interface Pessoa {
  uid: string;
  nome: string;
}

/** O app é baixado por qualquer um; o servidor é só de quem está em `PESSOAS`, no `functions/.env`. Sem a lista, vale todo mundo. */
export function daLista(lista: string | undefined, conta: { email?: string; email_verified?: boolean }): boolean {
  const pessoas = (lista ?? '').toLowerCase().split(/[\s,;]+/).filter(Boolean);
  return !pessoas.length || (conta.email_verified === true && pessoas.includes((conta.email ?? '').toLowerCase()));
}

function quemChama(req: CallableRequest): Pessoa {
  if (!req.auth) throw new HttpsError('unauthenticated', 'entre primeiro');
  if (!daLista(process.env.PESSOAS, req.auth.token)) throw new ErroDeRegra('fora-da-lista');
  const nome = String(req.auth.token.name ?? '').trim().split(/\s+/)[0] || 'Amor';
  return { uid: req.auth.uid, nome: nome.slice(0, 40) };
}

/** Função chamável com quem chamou já conferido e `ErroDeRegra` traduzido para o aparelho. */
export function chamavel<T>(acao: (eu: Pessoa, dados: Record<string, unknown>) => Promise<T>) {
  return onCall(async (req) => {
    try {
      return await acao(quemChama(req), (req.data ?? {}) as Record<string, unknown>);
    } catch (e) {
      if (e instanceof ErroDeRegra) throw new HttpsError('failed-precondition', e.motivo, { motivo: e.motivo });
      throw e;
    }
  });
}

export const invalido = (oque: string) => new HttpsError('invalid-argument', oque);

/** Um id de documento vindo do aparelho. */
export function idDe(dados: Record<string, unknown>, campo: string): string {
  const id = dados[campo];
  if (typeof id !== 'string' || !/^[A-Za-z0-9_-]{1,128}$/.test(id)) throw invalido(campo);
  return id;
}

/** Lê o casal de quem chamou dentro da transação. Todas as leituras vêm antes de qualquer escrita. */
export async function meuCasal(
  db: Firestore,
  tx: Transaction,
  uid: string,
): Promise<{ ref: DocumentReference; doc: DocumentSnapshot; outro: string }> {
  const casalId = (await tx.get(db.doc(`usuarios/${uid}`))).get('casalId') as string | undefined;
  if (!casalId) throw new ErroDeRegra('sem-casal');
  const doc = await tx.get(db.doc(`casais/${casalId}`));
  const outro = (doc.get('membros') as string[] | undefined)?.find((m) => m !== uid);
  if (!outro) throw new ErroDeRegra('sem-casal');
  return { ref: doc.ref, doc, outro };
}
