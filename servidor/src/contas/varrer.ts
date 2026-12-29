import { FieldValue, Timestamp, type Firestore } from 'firebase-admin/firestore';
import { JANELA_ERROS_MS } from '../convites/convites.ts';
import { GUARDADO_MS } from './contas.ts';

/** O tempo de olhar uma denúncia e de ela servir para a próxima. */
export const DENUNCIA_MS = 180 * 24 * 60 * 60_000;

/** Apaga o que passou da hora. O que a pessoa leu na política de privacidade é o que está aqui. */
export async function varrer(db: Firestore, agora = Date.now()) {
  const ate = (ms: number) => Timestamp.fromMillis(agora - ms);
  const vencidos = (colecao: string, campo: string, limite: Timestamp | number) =>
    db.collection(colecao).where(campo, '<=', limite).get();

  const ninhos = await vencidos('casais', 'fim', ate(GUARDADO_MS));
  for (const ninho of ninhos.docs) {
    for (const uid of ninho.get('membros') as string[]) {
      const pessoa = await db.doc(`usuarios/${uid}`).get();
      if (pessoa.get('antes.casal') === ninho.id) await pessoa.ref.update({ antes: FieldValue.delete() });
    }
  }
  const resto = await Promise.all([
    vencidos('convites', 'expira', ate(0)),
    vencidos('tentativas', 'desde', agora - JANELA_ERROS_MS),
    vencidos('denuncias', 'em', ate(DENUNCIA_MS)),
  ]);
  for (const { ref } of [ninhos, ...resto].flatMap((q) => q.docs)) await db.recursiveDelete(ref);
}
