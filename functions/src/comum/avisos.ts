import { getFirestore, type Firestore } from 'firebase-admin/firestore';
import { getMessaging, type BatchResponse, type FidMulticastMessage } from 'firebase-admin/messaging';

export type Enviar = (m: FidMulticastMessage) => Promise<BatchResponse>;

/** `tela` é o id de uma `Rota` do app. O aparelho mostra `titulo` e `texto` como vierem. */
export type Aviso =
  | { tipo: 'desenho'; desenhoId: string }
  | { tipo: 'humor' | 'pedido' | 'vale' | 'recado' | 'filhote'; titulo: string; texto?: string; tela: Tela };

export type Tela = 'casa' | 'humor' | 'pedidos' | 'loja' | 'nosso';

/** Avisa a outra pessoa do casal e apaga os aparelhos que já não existem. */
export async function avisarOutro(
  db: Firestore,
  enviar: Enviar,
  casalId: string,
  autor: string,
  montar: (deNome: string) => Aviso,
): Promise<number> {
  const casal = await db.doc(`casais/${casalId}`).get();
  const outro = (casal.get('membros') as string[] | undefined)?.find((m) => m !== autor);
  if (!outro) return 0;

  const aparelhos = await db.collection(`usuarios/${outro}/aparelhos`).get();
  if (aparelhos.empty) return 0;

  const deNome = (casal.get('nomes') as Record<string, string> | undefined)?.[autor] ?? '';
  const r = await enviar({
    fids: aparelhos.docs.map((d) => d.id),
    data: { ...montar(deNome), casalId, para: outro, deNome },
    android: { priority: 'high', ttl: 24 * 60 * 60_000 },
  });

  await Promise.all(
    r.responses.map((x, i) =>
      x.error?.code === 'messaging/installation-id-not-registered' ? aparelhos.docs[i]!.ref.delete() : null,
    ),
  );
  return r.successCount;
}

/** O mesmo, com o banco e o FCM de verdade: é o que as Functions chamam. */
export const avisar = (casalId: string, autor: string, montar: (deNome: string) => Aviso) =>
  avisarOutro(getFirestore(), (m) => getMessaging().sendEachForMulticast(m), casalId, autor, montar);
