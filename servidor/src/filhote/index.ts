import { getFirestore } from 'firebase-admin/firestore';
import { avisar } from '../comum/avisos.ts';
import { chamavel, idDe, invalido } from '../comum/chamada.ts';
import { ACOES, ITENS, LUGARES, PECAS, TRUQUES, type Acao, type Lugar } from './contrato.ts';
import * as filhote from './filhote.ts';
import * as ninho from './ninho.ts';
import * as tesouro from './tesouro.ts';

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

/** Num `cenario` da loja ou num `lugar` do ninho. */
export const morarEm = chamavel((eu, dados) => {
  if (dados.lugar === undefined) {
    const cenario = itemDo(dados.cenario, 'cenario');
    return filhote.morarEm(getFirestore(), eu, cenario.id);
  }
  const lugar = LUGARES.find((l) => l.id === dados.lugar);
  if (!lugar) throw invalido('lugar do ninho');
  return filhote.morarNoNinho(getFirestore(), eu, lugar.id);
});

export const juntar = chamavel((eu, dados) => {
  const id = idDe(dados, 'id');
  const { quanto } = dados;
  const peca = PECAS.find((p) => p.id === dados.peca);
  if (!peca) throw invalido('peça desconhecida');
  if (typeof quanto !== 'number' || !Number.isInteger(quanto) || quanto < 1) throw invalido('quantos ossinhos');
  return ninho.juntar(getFirestore(), eu, peca, quanto, avisar, id);
});

export const batizar = chamavel((eu, dados) => {
  if (typeof dados.nome !== 'string') throw invalido('nome em texto');
  return filhote.batizar(getFirestore(), eu, dados.nome);
});
