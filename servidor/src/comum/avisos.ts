import { getFirestore, type Firestore } from 'firebase-admin/firestore';
import { getMessaging, type AndroidConfig, type BatchResponse, type FidMulticastMessage } from 'firebase-admin/messaging';
import { ateMeiaNoite, FUSO_PADRAO, fusoValido } from './dias.ts';

export type Enviar = (m: FidMulticastMessage) => Promise<BatchResponse>;

/**
 * `tela` é o id de uma `Rota` do app. O aparelho mostra `titulo` e `texto` como vierem.
 * O `retrato` não aparece para ninguém: o app só relê o casal e acerta os widgets e a notificação presa.
 */
export type Aviso =
  | { tipo: 'desenho'; desenhoId: string }
  | { tipo: 'retrato' }
  | { tipo: 'humor' | 'recado' | 'filhote' | 'programa'; titulo: string; texto?: string; tela: Tela }
  /** Com o `id` o aparelho sabe se a notificação presa já conta isto. */
  | { tipo: 'pedido' | 'vale'; id: string; titulo: string; texto: string; tela: Tela }
  | { tipo: 'denuncia'; titulo: string; texto: string };

export type Tela = 'casa' | 'humor' | 'pedidos' | 'loja' | 'nosso' | 'ninho';

/** `null` não avisa. O fuso é o do casal, para saber que dia é para os dois. */
type Montar = (deNome: string, fuso: string) => Aviso | null;

const HORA = 60 * 60_000;

/** O calado não acorda o celular: espera a vez, só o último fica na fila, e passada uma hora o app já releu sozinho. */
function entrega(aviso: Aviso, fuso: string, agora: number): AndroidConfig {
  if (aviso.tipo === 'retrato') return { priority: 'normal', ttl: HORA, collapseKey: 'retrato' };
  // Celular que ficou desligado não recebe de manhã o humor de ontem.
  return { priority: 'high', ttl: aviso.tipo === 'humor' ? ateMeiaNoite(fuso, agora) : 24 * HORA };
}

/** Avisa a outra pessoa do casal e apaga os aparelhos que já não existem. */
export async function avisarOutro(
  db: Firestore,
  enviar: Enviar,
  casalId: string,
  autor: string,
  montar: Montar,
  agora = Date.now(),
): Promise<number> {
  const casal = await db.doc(`casais/${casalId}`).get();
  const deNome = (casal.get('nomes') as Record<string, string> | undefined)?.[autor] ?? '';
  const fuso = fusoValido(casal.get('fuso'));
  const aviso = montar(deNome, fuso);
  if (!aviso) return 0;

  const para = (casal.get('membros') as string[] | undefined)?.find((m) => m !== autor);
  if (!para) return 0;
  return mandar(db, enviar, para, { ...aviso, casalId, para, deNome }, entrega(aviso, fuso, agora));
}

async function mandar(db: Firestore, enviar: Enviar, para: string, data: Record<string, string>, android: AndroidConfig) {
  const aparelhos = await db.collection(`usuarios/${para}/aparelhos`).get();
  if (aparelhos.empty) return 0;
  const r = await enviar({ fids: aparelhos.docs.map((d) => d.id), data, android });

  await Promise.all(
    r.responses.map((x, i) =>
      x.error?.code === 'messaging/installation-id-not-registered' ? aparelhos.docs[i]!.ref.delete() : null,
    ),
  );
  return r.successCount;
}

const enviar: Enviar = (m) => getMessaging().sendEachForMulticast(m);

/** O mesmo, com o banco e o FCM de verdade. */
export const avisar = (casalId: string, autor: string, montar: Montar) =>
  avisarOutro(getFirestore(), enviar, casalId, autor, montar);

/** Para quem cuida do Ninho, que é um usuário como os outros. Sem `DONO` no ambiente, só o registro conta. */
export async function avisarDono(titulo: string, texto: string) {
  console.warn(titulo, texto);
  const para = process.env.DONO;
  if (!para) return;
  const aviso: Aviso = { tipo: 'denuncia', titulo, texto };
  await mandar(getFirestore(), enviar, para, { ...aviso, para }, entrega(aviso, FUSO_PADRAO, Date.now()));
}
