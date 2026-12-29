import { FieldValue, Timestamp, type DocumentSnapshot, type Firestore } from 'firebase-admin/firestore';
import { meuCasal, type Pessoa } from '../comum/chamada.ts';
import { ErroDeRegra } from '../comum/erros.ts';
import type { Avisar } from '../filhote/filhote.ts';

/** Quanto o ninho de quem se separou espera os dois mudarem de ideia. */
export const GUARDADO_MS = 30 * 24 * 60 * 60_000;

export type Motivo = 'ofensa' | 'sexual' | 'crianca' | 'outro';

/** O que fica escrito em `usuarios/{uid}.antes` para a tela de se conectar explicar onde o ninho foi parar. */
type Antes = { casal: string; ate: Timestamp } | { apagada: true };

/** O ninho [casal] ainda está guardado, e os dois que se juntam agora são os de antes. */
export const aindaGuardado = (casal: DocumentSnapshot | undefined, agora: number): casal is DocumentSnapshot =>
  !!casal?.exists && casal.get('fim').toMillis() + GUARDADO_MS > agora;

/** Só acerta os widgets de quem ficou. O resto a tela diz quando a pessoa abrir o app. */
const calado = (avisar: Avisar, casalId: string, autor: string) =>
  avisar(casalId, autor, () => ({ tipo: 'retrato' })).catch((e) => console.warn('aviso de quem saiu', e));

/** Daqui em diante um não vê nem manda nada ao outro: as regras do banco e as funções olham o `fim` e o `casalId`. */
export async function separar(db: Firestore, eu: Pessoa, avisar: Avisar, agora = Date.now()) {
  const casalId = await db.runTransaction(async (tx) => {
    // Repetir a chamada que ficou sem resposta encontra a pessoa já fora.
    if (!(await tx.get(db.doc(`usuarios/${eu.uid}`))).get('casalId')) return null;
    const { ref, outro } = await meuCasal(db, tx, eu.uid);
    const antes: Antes = { casal: ref.id, ate: Timestamp.fromMillis(agora + GUARDADO_MS) };
    tx.update(ref, { fim: Timestamp.fromMillis(agora) });
    for (const uid of [eu.uid, outro]) tx.update(db.doc(`usuarios/${uid}`), { casalId: FieldValue.delete(), antes });
    return ref.id;
  });
  if (casalId) await calado(avisar, casalId, eu.uid);
}

/**
 * Apaga do banco a pessoa e tudo o que é dela. O ninho era dos dois e vai junto; quem ficou volta para a tela de se
 * conectar. O `fim` no passado deixa a {@link varrer} terminar, se cair no meio.
 */
export async function apagarConta(db: Firestore, { uid }: Pessoa, avisar: Avisar) {
  const eu = db.doc(`usuarios/${uid}`);
  const { ninhos, atual } = await db.runTransaction(async (tx) => {
    const u = await tx.get(eu);
    const ninhos = (await tx.get(db.collection('casais').where('membros', 'array-contains', uid))).docs;
    const outros = await Promise.all(
      ninhos.map((n) => tx.get(db.doc(`usuarios/${(n.get('membros') as string[]).find((m) => m !== uid)}`))),
    );
    const codigo = u.get('convite') as string | undefined;
    const convite = codigo ? await tx.get(db.doc(`convites/${codigo}`)) : undefined;

    ninhos.forEach((ninho, i) => {
      const outro = outros[i]!;
      tx.update(ninho.ref, { fim: Timestamp.fromMillis(0) });
      const antes: Antes = { apagada: true };
      if (outro.get('casalId') === ninho.id) tx.update(outro.ref, { casalId: FieldValue.delete(), antes });
      else if (outro.get('antes.casal') === ninho.id) tx.update(outro.ref, { antes: FieldValue.delete() });
    });
    // Vencido, o código pode já ser de outra pessoa.
    if (convite?.get('dono') === uid) tx.delete(convite.ref);
    tx.delete(eu);
    return { ninhos: ninhos.map((n) => n.ref), atual: u.get('casalId') as string | undefined };
  });

  // Antes de o ninho sumir: é ele que diz quem é o outro.
  if (atual) await calado(avisar, atual, uid);
  for (const ref of [...ninhos, eu, db.doc(`tentativas/${uid}`)]) await db.recursiveDelete(ref);
}

/** Vale também depois de separados, enquanto o ninho está guardado: sair primeiro não livra ninguém. */
export async function denunciar(db: Firestore, eu: Pessoa, motivo: Motivo, texto: string) {
  await db.runTransaction(async (tx) => {
    const u = await tx.get(db.doc(`usuarios/${eu.uid}`));
    const casalId = (u.get('casalId') ?? u.get('antes.casal')) as string | undefined;
    const casal = casalId ? await tx.get(db.doc(`casais/${casalId}`)) : undefined;
    const outro = (casal?.get('membros') as string[] | undefined)?.find((m) => m !== eu.uid);
    if (!outro) throw new ErroDeRegra('sem-casal');
    tx.create(db.collection('denuncias').doc(), {
      de: eu.uid,
      contra: outro,
      casalId,
      motivo,
      texto,
      em: FieldValue.serverTimestamp(),
    });
  });
}
