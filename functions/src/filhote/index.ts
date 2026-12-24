import { getFirestore } from 'firebase-admin/firestore';
import { onDocumentUpdated } from 'firebase-functions/v2/firestore';
import { avisar } from '../comum/avisos.js';
import { chamavel, idDe, invalido } from '../comum/chamada.js';
import { ACOES, ITENS, TRUQUES, type Acao, type Filhote, type Lugar } from './contrato.js';
import * as filhote from './filhote.js';
import { acertarWidget } from './retrato.js';
import * as tesouro from './tesouro.js';

function itemDo(id: unknown, tipo?: 'comida' | 'cenario') {
  const item = ITENS.find((i) => i.id === id);
  if (!item || (tipo && item.tipo !== tipo)) throw invalido('item desconhecido');
  return item;
}

function cuidado(acao: unknown, item: unknown): filhote.Cuidado {
  // O tesouro tem a função dele: por aqui daria experiência sem fim.
  if (typeof acao !== 'string' || acao === 'tesouro' || !Object.hasOwn(ACOES, acao)) throw invalido('ação desconhecida');
  if (acao === 'comer') return { acao, comida: itemDo(item, 'comida') };
  if (acao === 'truque') {
    const truque = TRUQUES.find((t) => t.id === item);
    if (!truque) throw invalido('truque desconhecido');
    return { acao, truque };
  }
  return { acao: acao as Exclude<Acao, 'comer' | 'truque' | 'tesouro'> };
}

export const cuidar = chamavel((eu, dados) => {
  const id = idDe(dados, 'id');
  const pedido = cuidado(dados.acao, dados.item);
  return filhote.cuidar(getFirestore(), eu, pedido, avisar, Date.now(), id);
});

export const acharTesouro = chamavel((eu, dados) => {
  const id = idDe(dados, 'id');
  return tesouro.acharTesouro(getFirestore(), eu, avisar, id);
});

export const comprar = chamavel((eu, dados) => {
  const id = idDe(dados, 'id');
  const item = itemDo(dados.item);
  return filhote.comprar(getFirestore(), eu, item, id);
});

export const vestir = chamavel((eu, dados) => {
  const lugar = dados.lugar;
  if (lugar !== 'cabeca' && lugar !== 'rosto' && lugar !== 'pescoco') throw invalido('lugar desconhecido');
  const item = dados.item == null ? null : itemDo(dados.item);
  return filhote.vestir(getFirestore(), eu, lugar satisfies Lugar, item);
});

export const morarEm = chamavel((eu, dados) => {
  const { id } = itemDo(dados.cenario, 'cenario');
  return filhote.morarEm(getFirestore(), eu, id);
});

export const batizar = chamavel((eu, dados) => {
  if (typeof dados.nome !== 'string') throw invalido('nome em texto');
  return filhote.batizar(getFirestore(), eu, dados.nome);
});

export const aoMudarFilhote = onDocumentUpdated('casais/{casalId}/filhote/{id}', async (evento) => {
  const { before, after } = evento.data!;
  await acertarWidget(after.ref, before.data() as Filhote, after.data() as Filhote, avisar);
});
