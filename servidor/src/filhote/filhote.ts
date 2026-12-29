import { EventEmitter } from 'node:events';
import type { DocumentReference, DocumentSnapshot, Firestore, Transaction } from 'firebase-admin/firestore';
import type { Aviso } from '../comum/avisos.ts';
import { meuCasal, type Pessoa } from '../comum/chamada.ts';
import { diaAnterior, diaEm, fusoValido } from '../comum/dias.ts';
import { ErroDeRegra } from '../comum/erros.ts';
import { mexerOssinhos } from '../comum/ossinhos.ts';
import {
  ACOES,
  BARRIGA_CHEIA,
  HORAS_ATE_ZERO,
  PECAS,
  TREINOS_POR_DIA,
  TRUQUES,
  type Acao,
  type Filhote,
  type Item,
  type Lugar,
  type Necessidade,
} from './contrato.ts';
import { acertarNivel, crescer } from './nivel.ts';

export type Motivo =
  | 'muito-cedo'
  | 'sem-comida'
  | 'cheio'
  | 'nivel-baixo'
  | 'ja-tem'
  | 'nao-tem'
  | 'lugar-errado'
  | 'nome-invalido'
  | 'ja-achou';
export type Truque = (typeof TRUQUES)[number];
export type Avisar = (casalId: string, autor: string, montar: (deNome: string) => Aviso) => Promise<unknown>;

/** O que o cuidado pede além da ação: a comida para comer, o truque para treinar. */
export type Cuidado =
  | { acao: 'comer'; comida: Item }
  | { acao: 'truque'; truque: Truque }
  | { acao: Exclude<Acao, 'comer' | 'truque' | 'tesouro'> };

type Casal = Awaited<ReturnType<typeof meuCasal>>;

/** A mesma conta de `Filhote.quanto` no app, sem arredondar o que é guardado. */
export function caiuAte(n: Necessidade, m: { valor: number; em: number }, agora: number) {
  const horas = Math.max(0, agora - m.em) / 3_600_000;
  return Math.min(100, Math.max(0, m.valor - (horas * 100) / HORAS_ATE_ZERO[n]));
}

const FEITOS_GUARDADOS = 12;

/** Sai quando a mudança já está gravada, com ele antes e depois. */
export const filhotes = new EventEmitter<{ mudou: [DocumentReference, Filhote, Filhote] }>();

/**
 * Abre o filhote do casal numa transação e grava o que `mudar` deixou nele.
 * Com um `id` já atendido não muda nada: devolve o que respondeu da primeira vez.
 */
export async function comFilhote<T>(
  db: Firestore,
  uid: string,
  mudar: (f: Filhote, casal: Casal, tx: Transaction) => T,
  id?: string,
): Promise<T> {
  let mudou: [DocumentReference, Filhote, Filhote] | undefined;
  const resposta = await db.runTransaction(async (tx) => {
    mudou = undefined;
    const casal = await meuCasal(db, tx, uid);
    const ref = casal.ref.collection('filhote').doc('atual');
    const f = (await tx.get(ref)).data() as Filhote;
    const feito = id && f.feitos?.find((p) => p.id === id);
    if (feito) return feito.resposta as T;
    acertarNivel(f);
    const antes = structuredClone(f);
    const r = mudar(f, casal, tx);
    f.mexeu = uid;
    if (id) f.feitos = [...(f.feitos ?? []), { id, resposta: r ?? null }].slice(-FEITOS_GUARDADOS);
    tx.set(ref, f);
    mudou = [ref, antes, f];
    return r;
  });
  if (mudou) filhotes.emit('mudou', ...mudou);
  return resposta;
}

const diaDo = ({ doc }: Casal, agora: number) => diaEm(fusoValido(doc.get('fuso')), agora);

/** Anota no dia e diz se ainda rende. Cada um tem as suas vezes, e no dia seguinte elas voltam. */
export function aindaRende(f: Filhote, casal: Casal, uid: string, oque: string, porDia: number, agora: number) {
  const dia = diaDo(casal, agora);
  if (f.hoje?.dia !== dia) f.hoje = { dia, feitos: {} };
  const meus = (f.hoje.feitos[uid] ??= {});
  const vezes = meus[oque] ?? 0;
  if (vezes >= porDia) return false;
  meus[oque] = vezes + 1;
  return true;
}

/** O que todo cuidado faz: o tempo que passou, o efeito, a experiência, quem foi e o dia cuidado. */
export function registrar(
  f: Filhote,
  casal: Casal,
  tx: Transaction,
  uid: string,
  acao: Acao,
  { efeito, xp }: { efeito: Item['efeito']; xp: number },
  agora: number,
) {
  for (const n of Object.keys(HORAS_ATE_ZERO) as Necessidade[]) {
    const valor = caiuAte(n, f.necessidades[n], agora) + (efeito?.[n] ?? 0);
    f.necessidades[n] = { valor: Math.min(100, Math.max(0, valor)), em: agora };
  }

  f.ultimas[acao] = agora;
  f.ultimo = { uid, acao, em: agora };

  contarDia(tx, casal.doc, diaDo(casal, agora));
  return { casalId: casal.ref.id, nome: f.nome, xp, ...crescer(f, casal, tx, xp) };
}

/** Um dia cuidado a mais, no máximo um por dia do casal. O total só sobe. */
function contarDia(tx: Transaction, casal: DocumentSnapshot, hoje: string) {
  const seguidos = casal.get('sequencia') as { dias: number; ultimoDia: string | null; recorde?: number };
  if (seguidos.ultimoDia === hoje) return;
  // Casal de antes desta conta começa com a maior sequência que já fez.
  const recorde = seguidos.recorde ?? seguidos.dias;
  const total = ((casal.get('cuidados.total') as number | undefined) ?? recorde) + 1;
  // O app de antes ainda lê a sequência: parada, ele chamaria à noite quem já cuidou.
  const dias = seguidos.ultimoDia === diaAnterior(hoje) ? seguidos.dias + 1 : 1;
  tx.update(casal.ref, {
    cuidados: { total, ultimoDia: hoje },
    sequencia: { dias, ultimoDia: hoje, recorde: Math.max(recorde, dias) },
  });
}

type Feito = { casalId: string; nome: string; nivel: number; subiu: boolean; premio: number; aprendeu?: Truque | null };

/** Conta para o outro que ele subiu de nível ou aprendeu um truque. */
export async function contar(r: Feito, uid: string, avisar: Avisar) {
  if (!r.subiu && !r.aprendeu) return;
  const titulo = r.aprendeu ? `${r.nome} aprendeu um truque` : `${r.nome} subiu de nível`;
  const texto = [r.aprendeu?.nome, r.subiu ? `Nível ${r.nivel}: ${r.premio} ossinhos para cada` : null].filter(Boolean).join('. ');
  // O cuidado já está gravado: push que falha não pode virar erro na tela.
  await avisar(r.casalId, uid, () => ({ tipo: 'filhote', titulo, texto, tela: 'casa' })).catch((e) =>
    console.warn('aviso do filhote', e),
  );
}

export async function cuidar(
  db: Firestore,
  eu: Pessoa,
  pedido: Cuidado,
  avisar: Avisar,
  agora = Date.now(),
  id?: string,
) {
  const regra = ACOES[pedido.acao];
  let repetido = true;
  const mudar = (f: Filhote, casal: Casal, tx: Transaction) => {
    repetido = false;
    const ultima = f.ultimas[pedido.acao];
    // Truque novo não espera; só repetir o que ele já sabe.
    const treinando = pedido.acao === 'truque' && (f.truques[pedido.truque.id] ?? 0) < pedido.truque.vezes;
    if (!treinando && ultima !== undefined && agora < ultima + regra.esperaMin * 60_000) throw new ErroDeRegra<Motivo>('muito-cedo');
    if (pedido.acao === 'truque' && f.nivel < pedido.truque.nivel) throw new ErroDeRegra<Motivo>('nivel-baixo');

    let efeito: Item['efeito'] = regra.efeito;
    let aprendeu: Truque | null = null;
    if (pedido.acao === 'comer') {
      const { id, preco } = pedido.comida;
      // Sem isto a ração, que não acaba nem tem espera, daria experiência sem fim.
      if (caiuAte('barriga', f.necessidades.barriga, agora) >= BARRIGA_CHEIA) throw new ErroDeRegra<Motivo>('cheio');
      // Comida de graça (a ração) não passa pela mochila e não acaba.
      if (preco > 0) {
        const tem = f.mochila[id] ?? 0;
        if (tem < 1) throw new ErroDeRegra<Motivo>('sem-comida');
        if (tem === 1) delete f.mochila[id];
        else f.mochila[id] = tem - 1;
      }
      efeito = pedido.comida.efeito;
    }

    // Depois das vezes do dia ele brinca igual e fica feliz igual, só não rende.
    const rende = treinando
      ? aindaRende(f, casal, eu.uid, 'treino', TREINOS_POR_DIA, agora)
      : aindaRende(f, casal, eu.uid, pedido.acao, regra.porDia, agora);
    if (pedido.acao === 'truque' && (rende || !treinando)) {
      const { truque } = pedido;
      const vezes = (f.truques[truque.id] ?? 0) + 1;
      f.truques[truque.id] = vezes;
      if (vezes === truque.vezes) aprendeu = truque;
    }
    const ossinhos = rende ? regra.ossinhos : 0;
    if (ossinhos) mexerOssinhos(tx, casal.doc, eu.uid, ossinhos);
    return { ...registrar(f, casal, tx, eu.uid, pedido.acao, { efeito, xp: rende ? regra.xp : 0 }, agora), ossinhos, aprendeu };
  };
  const r = await comFilhote(db, eu.uid, mudar, id);

  if (!repetido) await contar(r, eu.uid, avisar);
  const { xp, ossinhos, subiu, nivel, premio, ganhou } = r;
  return { xp, ossinhos, subiu, aprendeu: r.aprendeu !== null, nivel, premio, ganhou };
}

export async function comprar(db: Firestore, eu: Pessoa, item: Item, id?: string) {
  const mudar = (f: Filhote, { doc }: Casal, tx: Transaction) => {
    if (item.tipo === 'comida') {
      if (item.preco === 0) throw new ErroDeRegra<Motivo>('ja-tem');
      f.mochila[item.id] = (f.mochila[item.id] ?? 0) + 1;
    } else {
      if (f.tem.includes(item.id)) throw new ErroDeRegra<Motivo>('ja-tem');
      if (item.premio || f.nivel < (item.nivel ?? 1)) throw new ErroDeRegra<Motivo>('nivel-baixo');
      f.tem.push(item.id);
    }
    mexerOssinhos(tx, doc, eu.uid, -item.preco);
  };
  await comFilhote(db, eu.uid, mudar, id);
}

export async function vestir(db: Firestore, eu: Pessoa, lugar: Lugar, item: Item | null) {
  await comFilhote(db, eu.uid, (f) => {
    if (!item) {
      delete f.vestindo[lugar];
      return;
    }
    if (item.lugar !== lugar) throw new ErroDeRegra<Motivo>('lugar-errado');
    if (!f.tem.includes(item.id)) throw new ErroDeRegra<Motivo>('nao-tem');
    f.vestindo[lugar] = item.id;
  });
}

/** As peças prontas de um lugar do ninho, na ordem em que o contrato as conta. */
const pecasEm = (f: Filhote, lugar?: string) =>
  PECAS.filter((p) => p.lugar === lugar && f.pecas?.includes(p.id)).map((p) => p.id);

/** As do lugar onde ele mora. Num cenário da loja, nenhuma. */
export const pecasDaCasa = (f: Filhote) => pecasEm(f, f.mora);

export async function morarEm(db: Firestore, eu: Pessoa, cenario: string) {
  await comFilhote(db, eu.uid, (f) => {
    if (!f.tem.includes(cenario)) throw new ErroDeRegra<Motivo>('nao-tem');
    f.cenario = cenario;
    delete f.mora;
  });
}

/** Um lugar do ninho não se compra: basta já ter uma peça nele. */
export async function morarNoNinho(db: Firestore, eu: Pessoa, lugar: string) {
  await comFilhote(db, eu.uid, (f) => {
    if (!pecasEm(f, lugar).length) throw new ErroDeRegra<Motivo>('nao-tem');
    f.mora = lugar;
  });
}

export async function batizar(db: Firestore, eu: Pessoa, nome: string) {
  const limpo = nome.normalize('NFC').trim();
  if (!/^[\p{L}\p{M}\p{N} '’.-]{1,20}$/u.test(limpo) || !/\p{L}/u.test(limpo)) {
    throw new ErroDeRegra<Motivo>('nome-invalido');
  }
  await comFilhote(db, eu.uid, (f) => {
    f.nome = limpo;
  });
}
