import { getFirestore } from 'firebase-admin/firestore';
import { HttpsError } from 'firebase-functions/v2/https';
import { avisar } from '../comum/avisos.js';
import { chamavel } from '../comum/chamada.js';
import * as pedidos from './pedidos.js';

const invalido = (oque: string) => new HttpsError('invalid-argument', oque);

function idDe(dados: Record<string, unknown>, campo: string): string {
  const id = dados[campo];
  if (typeof id !== 'string' || !/^[A-Za-z0-9_-]{1,128}$/.test(id)) throw invalido(campo);
  return id;
}

export const criarPedido = chamavel((eu, dados) => {
  const titulo = typeof dados.titulo === 'string' ? dados.titulo.trim() : '';
  if (!titulo || titulo.length > 60) throw invalido('pedido de 1 a 60 letras');
  const { tamanho } = dados;
  if (typeof tamanho !== 'string' || !Object.hasOwn(pedidos.TAMANHOS, tamanho)) throw invalido('tamanho');
  return pedidos.criarPedido(getFirestore(), eu, titulo, tamanho as pedidos.Tamanho, avisar);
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
  return pedidos.apagarPedido(getFirestore(), eu, id);
});

export const comprarVale = chamavel((eu, dados) => {
  const id = idDe(dados, 'vale');
  return pedidos.comprarVale(getFirestore(), eu, id, avisar);
});

export const usarVale = chamavel((eu, dados) => {
  const id = idDe(dados, 'guardado');
  return pedidos.usarVale(getFirestore(), eu, id, avisar);
});
