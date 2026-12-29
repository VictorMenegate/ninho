import type { DocumentReference, DocumentSnapshot, Firestore, Transaction } from 'firebase-admin/firestore';
import { ErroDeRegra, Invalido } from './erros.ts';

/** Quem deixou a chamada na fila. As regras do banco já conferiram que é mesmo essa conta. */
export interface Pessoa {
  uid: string;
}

type Acao = (eu: Pessoa, dados: Record<string, unknown>) => Promise<unknown>;

/** O que o app pode pedir. Quando ninguém `espera`, é só uma notícia: atrasada, ainda serve. */
export interface Funcao {
  espera: boolean;
  acao: Acao;
}

export const chamavel = (acao: Acao): Funcao => ({ espera: true, acao });
export const noticia = (acao: Acao): Funcao => ({ espera: false, acao });

export const invalido = (oque: string) => new Invalido(oque);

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

/** O casal de quem escreveu direto no banco e agora manda a notícia. */
export async function casalDe(db: Firestore, { uid }: Pessoa): Promise<DocumentReference> {
  const casalId = (await db.doc(`usuarios/${uid}`).get()).get('casalId') as string | undefined;
  if (!casalId) throw new ErroDeRegra('sem-casal');
  return db.doc(`casais/${casalId}`);
}
