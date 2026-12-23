import type { Firestore } from 'firebase-admin/firestore';
import type { BatchResponse, FidMulticastMessage } from 'firebase-admin/messaging';

export type Enviar = (m: FidMulticastMessage) => Promise<BatchResponse>;

const APARELHO_MORTO = new Set([
  'messaging/installation-id-not-registered',
]);

/** Avisa a outra pessoa do casal e apaga os aparelhos que já não existem. */
export async function avisarOutro(
  db: Firestore,
  enviar: Enviar,
  casalId: string,
  autor: string,
  dados: Record<string, string>,
): Promise<number> {
  const casal = await db.doc(`casais/${casalId}`).get();
  const outro = (casal.get('membros') as string[] | undefined)?.find((m) => m !== autor);
  if (!outro) return 0;

  const aparelhos = await db.collection(`usuarios/${outro}/aparelhos`).get();
  if (aparelhos.empty) return 0;

  const r = await enviar({
    fids: aparelhos.docs.map((d) => d.id),
    data: { ...dados, casalId, para: outro, deNome: casal.get(`nomes.${autor}`) ?? '' },
    android: { priority: 'high', ttl: 24 * 60 * 60_000 },
  });

  await Promise.all(
    r.responses.map((x, i) =>
     x.error && APARELHO_MORTO.has(x.error.code) ? aparelhos.docs[i]!.ref.delete() : null,
    ),
  );
  return r.successCount;
}
