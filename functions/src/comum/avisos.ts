import { getFirestore, type Firestore } from 'firebase-admin/firestore';
import { getMessaging, type AndroidConfig, type BatchResponse, type FidMulticastMessage } from 'firebase-admin/messaging';
import { ateMeiaNoite, fusoValido } from './dias.js';

export type Enviar = (m: FidMulticastMessage) => Promise<BatchResponse>;

/**
 * `tela` é o id de uma `Rota` do app. O aparelho mostra `titulo` e `texto` como vierem.
 * O `retrato` não aparece para ninguém: o app só relê o casal e acerta os widgets e a notificação presa.
 */
export type Aviso =
  | { tipo: 'desenho'; desenhoId: string }
  | { tipo: 'retrato' }
  | { tipo: 'humor' | 'recado' | 'filhote'; titulo: string; texto?: string; tela: Tela }
  /** Com o `id` o aparelho sabe se a notificação presa já conta isto. */
  | { tipo: 'pedido' | 'vale'; id: string; titulo: string; texto: string; tela: Tela };

export type Tela = 'casa' | 'humor' | 'pedidos' | 'loja' | 'nosso';

/** `null` não avisa. O fuso é o do casal, para saber que dia é para os dois. */
type Montar = (deNome: string, fuso: string) => Aviso | null;

const HORA = 60 * 60_000;

/** O calado não acorda o celular: espera a vez, só o último fica na fila, e passada uma hora o app já releu sozinho. */
function entrega(aviso: Aviso, fuso: string, agora: number): AndroidConfig {
  if (aviso.tipo === 'retrato') return { priority: 'normal', ttl: HORA, collapseKey: 'retrato' };
  // Celular que ficou desligado não recebe de manhã o humor de ontem.
  return { priority: 'high', ttl: aviso.tipo === 'humor' ? ateMeiaNoite(fuso, agora) : 24 * HORA };
}

/** Avisa a outra pessoa do casal, ou os dois quando não se sabe quem mexeu, e apaga os aparelhos que já não existem. */
export async function avisarOutro(
  db: Firestore,
  enviar: Enviar,
  casalId: string,
  autor: string | null,
  montar: Montar,
  agora = Date.now(),
): Promise<number> {
  const casal = await db.doc(`casais/${casalId}`).get();
  const deNome = (casal.get('nomes') as Record<string, string> | undefined)?.[autor ?? ''] ?? '';
  const fuso = fusoValido(casal.get('fuso'));
  const aviso = montar(deNome, fuso);
  if (!aviso) return 0;

  const paraQuem = ((casal.get('membros') as string[] | undefined) ?? []).filter((m) => m !== autor);
  const enviados = await Promise.all(
    paraQuem.map((para) =>
      mandar(db, enviar, para, { data: { ...aviso, casalId, para, deNome }, android: entrega(aviso, fuso, agora) }),
    ),
  );
  return enviados.reduce((a, b) => a + b, 0);
}

async function mandar(db: Firestore, enviar: Enviar, para: string, mensagem: Omit<FidMulticastMessage, 'fids'>) {
  const aparelhos = await db.collection(`usuarios/${para}/aparelhos`).get();
  if (aparelhos.empty) return 0;
  const r = await enviar({ fids: aparelhos.docs.map((d) => d.id), ...mensagem });

  await Promise.all(
    r.responses.map((x, i) =>
      x.error?.code === 'messaging/installation-id-not-registered' ? aparelhos.docs[i]!.ref.delete() : null,
    ),
  );
  return r.successCount;
}

/** O mesmo, com o banco e o FCM de verdade: é o que as Functions chamam. */
export const avisar = (casalId: string, autor: string | null, montar: Montar) =>
  avisarOutro(getFirestore(), (m) => getMessaging().sendEachForMulticast(m), casalId, autor, montar);
