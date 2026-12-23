import { getFirestore } from 'firebase-admin/firestore';
import { HttpsError } from 'firebase-functions/v2/https';
import { avisar } from '../comum/avisos.js';
import { chamavel } from '../comum/chamada.js';
import * as recados from './recados.js';

export const mandarRecado = chamavel((eu, dados) => {
  const texto = typeof dados.texto === 'string' ? dados.texto.trim() : '';
  if (!texto || texto.length > 140) throw new HttpsError('invalid-argument', 'recado de 1 a 140 letras');
  return recados.mandarRecado(getFirestore(), eu, texto, avisar);
});

export const verRecado = chamavel((eu, dados) => {
  const id = dados.recado;
  if (typeof id !== 'string' || !/^[A-Za-z0-9_-]{1,128}$/.test(id)) throw new HttpsError('invalid-argument', 'recado');
  return recados.verRecado(getFirestore(), eu, id);
});
