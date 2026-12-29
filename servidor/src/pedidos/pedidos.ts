import {
  FieldValue,
  Timestamp,
  type DocumentReference,
  type DocumentSnapshot,
  type Firestore,
  type Transaction,
} from 'firebase-admin/firestore';
import type { Aviso } from '../comum/avisos.ts';
import { meuCasal, type Pessoa } from '../comum/chamada.ts';
import { diaEm, fusoValido, somarDias } from '../comum/dias.ts';
import { ErroDeRegra } from '../comum/erros.ts';
import { mexerOssinhos } from '../comum/ossinhos.ts';
import contrato from '../contrato/filhote.json' with { type: 'json' };
import type { Avisar } from '../filhote/filhote.ts';

export const TAMANHOS = contrato.pedidos;
export type Tamanho = keyof typeof TAMANHOS;

/** De quantos em quantos dias o pedido volta, e como isso aparece no aviso. */
export const REPETICOES = { dia: { passo: 1, nome: 'todo dia' }, semana: { passo: 7, nome: 'toda semana' } };
export type Repete = keyof typeof REPETICOES;

export type Motivo = 'nao-tem' | 'nao-e-seu' | 'ja-foi' | 'ja-tem' | 'ainda-nao';

type Casal = Awaited<ReturnType<typeof meuCasal>>;
type Recado =
  | { tipo: 'pedido' | 'vale'; titulo: (deNome: string) => string; texto: string }
  | { tipo: 'retrato' };

const erro = (motivo: Motivo) => new ErroDeRegra<Motivo>(motivo);

/** Faz o passo numa transação e só depois avisa o outro, com o que o passo devolveu; `null` não avisa. */
async function passo(
  db: Firestore,
  eu: Pessoa,
  id: string,
  avisar: Avisar,
  fazer: (casal: Casal, tx: Transaction) => Promise<Recado | null>,
) {
  const { casalId, recado } = await db.runTransaction(async (tx) => {
    const casal = await meuCasal(db, tx, eu.uid);
    return { casalId: casal.ref.id, recado: await fazer(casal, tx) };
  });
  if (!recado) return;
  // O passo já está gravado: um erro aqui faria a pessoa repetir o que deu certo.
  await avisar(casalId, eu.uid, (nome): Aviso => {
    if (recado.tipo === 'retrato') return recado;
    return { tipo: recado.tipo, id, titulo: recado.titulo(nome), texto: recado.texto, tela: 'pedidos' };
  }).catch((e) => console.warn('aviso', recado.tipo, e));
}

async function ler(tx: Transaction, ref: DocumentReference) {
  const doc = await tx.get(ref);
  if (!doc.exists) throw erro('nao-tem');
  return doc;
}

/** O dia do casal, que é o que vale para os dois celulares. */
const diaDo = (casal: DocumentSnapshot, em: number) => diaEm(fusoValido(casal.get('fuso')), em);

interface NovoPedido {
  de: string;
  para: string;
  titulo: string;
  ossinhos: number;
  repete: Repete | null;
  /** Se repete, o dia a partir do qual dá para fazer. */
  valeDe: string | null;
}

const abrir = (tx: Transaction, onde: DocumentReference, pedido: NovoPedido) =>
  tx.create(onde, { ...pedido, estado: 'aberto', em: FieldValue.serverTimestamp(), feitoEm: null, confirmadoEm: null });

/**
 * Paga quem fez e, se o pedido se repete, abre o próximo na mesma transação: nem dois pagamentos, nem dois próximos.
 * Ele cai no primeiro dia da repetição depois do dia [feitoEm]: quem se atrasou não deve os que passaram.
 */
function pagar(tx: Transaction, casal: DocumentSnapshot, pedido: DocumentSnapshot, feitoEm: number) {
  const { de, para, titulo, ossinhos, repete, valeDe } = pedido.data() as NovoPedido;
  mexerOssinhos(tx, casal, para, ossinhos);
  if (!repete || !valeDe) return;
  const feito = diaDo(casal, feitoEm);
  let dia = valeDe;
  do dia = somarDias(dia, REPETICOES[repete].passo);
  while (dia <= feito);
  abrir(tx, pedido.ref.parent.doc(), { de, para, titulo, ossinhos, repete, valeDe: dia });
}

/** O [id] é sorteado pelo aparelho, uma vez por rascunho: repetir a chamada que ficou sem resposta não pede de novo. */
export const criarPedido = (
  db: Firestore,
  eu: Pessoa,
  id: string,
  titulo: string,
  tamanho: Tamanho,
  avisar: Avisar,
  repete: Repete | null = null,
  agora = Date.now(),
) =>
  passo(db, eu, id, avisar, async ({ ref, doc, outro }, tx) => {
    const novo = ref.collection('pedidos').doc(id);
    const jaFoi = await tx.get(novo);
    if (jaFoi.exists) {
      if (jaFoi.get('de') !== eu.uid) throw erro('ja-foi');
      return null;
    }
    const valeDe = repete && diaDo(doc, agora);
    abrir(tx, novo, { de: eu.uid, para: outro, titulo, ossinhos: TAMANHOS[tamanho], repete, valeDe });
    const texto = repete ? `${titulo}, ${REPETICOES[repete].nome}` : titulo;
    return { tipo: 'pedido', titulo: (nome) => `${nome} pediu uma coisa`, texto };
  });

/** O pequeno paga aqui mesmo, com o valor de hoje ou o de quando foi pedido. Nos outros, quem pediu confere antes. */
export const fazerPedido = (db: Firestore, eu: Pessoa, id: string, avisar: Avisar, agora = Date.now()) =>
  passo(db, eu, id, avisar, async ({ ref, doc }, tx) => {
    const p = await ler(tx, ref.collection('pedidos').doc(id));
    if (p.get('para') !== eu.uid) throw erro('nao-e-seu');
    if (p.get('estado') !== 'aberto') throw erro('ja-foi');
    if (p.get('valeDe') > diaDo(doc, agora)) throw erro('ainda-nao');
    const texto = p.get('titulo') as string;
    const feitoEm = Timestamp.fromMillis(agora);
    if (p.get('ossinhos') < TAMANHOS.medio) {
      pagar(tx, doc, p, agora);
      tx.update(p.ref, { estado: 'confirmado', feitoEm, confirmadoEm: FieldValue.serverTimestamp() });
      return { tipo: 'pedido', titulo: (nome) => `${nome} fez!`, texto };
    }
    tx.update(p.ref, { estado: 'feito', feitoEm });
    return { tipo: 'pedido', titulo: (nome) => `${nome} fez! Confira`, texto };
  });

export const confirmarPedido = (db: Firestore, eu: Pessoa, id: string, ok: boolean, avisar: Avisar) =>
  passo(db, eu, id, avisar, async ({ ref, doc }, tx) => {
    const p = await ler(tx, ref.collection('pedidos').doc(id));
    if (p.get('de') !== eu.uid) throw erro('nao-e-seu');
    if (p.get('estado') !== 'feito') throw erro('ja-foi');
    const texto = p.get('titulo') as string;
    if (!ok) {
      // `feitoEm` fica: aberto com ele preenchido é um pedido que voltou.
      tx.update(p.ref, { estado: 'aberto' });
      return { tipo: 'pedido', titulo: (nome) => `${nome} disse: ainda não`, texto };
    }
    pagar(tx, doc, p, p.get('feitoEm').toMillis());
    tx.update(p.ref, { estado: 'confirmado', confirmadoEm: FieldValue.serverTimestamp() });
    return { tipo: 'pedido', titulo: () => `Você ganhou ${p.get('ossinhos')} ossinhos`, texto };
  });

/** Qualquer um dos dois para. O que já vale continua de pé, sem próximo; o que ainda ia valer some. */
export const pararRepeticao = (db: Firestore, eu: Pessoa, id: string, avisar: Avisar, agora = Date.now()) =>
  passo(db, eu, id, avisar, async ({ ref, doc }, tx) => {
    const p = await ler(tx, ref.collection('pedidos').doc(id));
    if (!p.get('repete') || p.get('estado') === 'confirmado') throw erro('ja-foi');
    if (p.get('valeDe') > diaDo(doc, agora)) tx.delete(p.ref);
    else tx.update(p.ref, { repete: null });
    return { tipo: 'retrato' };
  });

/** Só quem pediu desiste, e só enquanto o outro não disse que fez. O celular do outro se acerta calado. */
export const apagarPedido = (db: Firestore, eu: Pessoa, id: string, avisar: Avisar) =>
  passo(db, eu, id, avisar, async ({ ref }, tx) => {
    const p = await ler(tx, ref.collection('pedidos').doc(id));
    if (p.get('de') !== eu.uid) throw erro('nao-e-seu');
    if (p.get('estado') !== 'aberto') throw erro('ja-foi');
    tx.delete(p.ref);
    return { tipo: 'retrato' };
  });

export const comprarVale = (db: Firestore, eu: Pessoa, id: string, avisar: Avisar) =>
  passo(db, eu, id, avisar, async ({ ref, doc }, tx) => {
    const vale = await ler(tx, ref.collection('vales').doc(id));
    if (vale.get('de') === eu.uid) throw erro('nao-e-seu');
    // Um de cada por vez: é o que impede uma chamada repetida de cobrar de novo.
    const comprados = await tx.get(ref.collection('guardados').where('vale', '==', id));
    if (comprados.docs.some((g) => g.get('usadoEm') === null)) throw erro('ja-tem');

    const titulo = vale.get('titulo') as string;
    const preco = vale.get('preco') as number;
    mexerOssinhos(tx, doc, eu.uid, -preco);
    tx.create(ref.collection('guardados').doc(), {
      vale: id,
      titulo,
      preco,
      de: vale.get('de'),
      para: eu.uid,
      em: FieldValue.serverTimestamp(),
      usadoEm: null,
    });
    return { tipo: 'vale', titulo: (nome) => `${nome} pegou um vale seu`, texto: titulo };
  });

export const usarVale = (db: Firestore, eu: Pessoa, id: string, avisar: Avisar) =>
  passo(db, eu, id, avisar, async ({ ref }, tx) => {
    const g = await ler(tx, ref.collection('guardados').doc(id));
    if (g.get('para') !== eu.uid) throw erro('nao-e-seu');
    if (g.get('usadoEm') !== null) throw erro('ja-foi');
    // `cumpridoEm` só nasce aqui: vale usado sem este campo é de antes dele existir e já está cumprido.
    tx.update(g.ref, { usadoEm: FieldValue.serverTimestamp(), cumpridoEm: null });
    return { tipo: 'vale', titulo: (nome) => `${nome} quer usar um vale`, texto: g.get('titulo') };
  });

/** Quem ofereceu diz que fez o mimo. */
export const cumprirVale = (db: Firestore, eu: Pessoa, id: string, avisar: Avisar) =>
  passo(db, eu, id, avisar, async ({ ref }, tx) => {
    const g = await ler(tx, ref.collection('guardados').doc(id));
    if (g.get('de') !== eu.uid) throw erro('nao-e-seu');
    if (!g.get('usadoEm') || g.get('cumpridoEm') !== null) throw erro('ja-foi');
    tx.update(g.ref, { cumpridoEm: FieldValue.serverTimestamp() });
    return { tipo: 'vale', titulo: (nome) => `${nome} cumpriu um vale`, texto: g.get('titulo') };
  });
