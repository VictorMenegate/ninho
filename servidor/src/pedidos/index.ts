import { getFirestore } from 'firebase-admin/firestore';
import { avisar } from '../comum/avisos.ts';
import { chamavel, idDe, invalido } from '../comum/chamada.ts';
import * as pedidos from './pedidos.ts';

export const criarPedido = chamavel((eu, dados) => {
  const id = idDe(dados, 'id');
  const titulo = typeof dados.titulo === 'string' ? dados.titulo.trim() : '';
  if (!titulo || titulo.length > 60) throw invalido('pedido de 1 a 60 letras');
  // O app de antes não manda `repete`.
  const { tamanho, repete = null } = dados;
  if (typeof tamanho !== 'string' || !Object.hasOwn(pedidos.TAMANHOS, tamanho)) throw invalido('tamanho');
  if (repete !== null && (typeof repete !== 'string' || !Object.hasOwn(pedidos.REPETICOES, repete))) throw invalido('repete');
  return pedidos.criarPedido(getFirestore(), eu, id, titulo, tamanho as pedidos.Tamanho, avisar, repete as pedidos.Repete | null);
});

// O id é conferido antes de abrir o banco: `getFirestore()` como primeiro argumento viria na frente.
export const fazerPedido = chamavel((eu, dados) => {
  const id = idDe(dados, 'pedido');
  return pedidos.fazerPedido(getFirestore(), eu, id, avisar);
});

export const confirmarPedido = chamavel((eu, dados) => {
  const id = idDe(dados, 'pedido');
  if (typeof dados.ok !== 'boolean') throw invalido('ok');
  return pedidos.confirmarPedido(getFirestore(), eu, id, dados.ok, avisar);
});

export const apagarPedido = chamavel((eu, dados) => {
  const id = idDe(dados, 'pedido');
  return pedidos.apagarPedido(getFirestore(), eu, id, avisar);
});

export const pararRepeticao = chamavel((eu, dados) => {
  const id = idDe(dados, 'pedido');
  return pedidos.pararRepeticao(getFirestore(), eu, id, avisar);
});

export const comprarVale = chamavel((eu, dados) => {
  const id = idDe(dados, 'vale');
  return pedidos.comprarVale(getFirestore(), eu, id, avisar);
});

export const usarVale = chamavel((eu, dados) => {
  const id = idDe(dados, 'guardado');
  return pedidos.usarVale(getFirestore(), eu, id, avisar);
});

export const cumprirVale = chamavel((eu, dados) => {
  const id = idDe(dados, 'guardado');
  return pedidos.cumprirVale(getFirestore(), eu, id, avisar);
});
