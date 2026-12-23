import { getFirestore } from 'firebase-admin/firestore';
import { HttpsError } from 'firebase-functions/v2/https';
import { chamavel } from '../comum/chamada.js';
import * as convites from './convites.js';

export const criarConvite = chamavel((eu) => convites.criarConvite(getFirestore(), eu));

export const aceitarConvite = chamavel((eu, dados) => {
  const codigo = String(dados.codigo ?? '');
  if (!/^\d{6}$/.test(codigo)) throw new HttpsError('invalid-argument', 'código de 6 dígitos');
  return convites.aceitarConvite(getFirestore(), eu, codigo, dados.fuso);
});

export const trocarCores = chamavel((eu, { minha }) => {
  if (minha !== 'azul' && minha !== 'roxo') throw new HttpsError('invalid-argument', 'cor');
  return convites.trocarCores(getFirestore(), eu, minha);
});
