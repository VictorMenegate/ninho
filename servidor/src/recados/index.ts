import { getFirestore } from 'firebase-admin/firestore';
import { avisar } from '../comum/avisos.ts';
import { chamavel, idDe, invalido } from '../comum/chamada.ts';
import { fotoDe } from './foto.ts';
import * as recados from './recados.ts';

export const mandarRecado = chamavel((eu, dados) => {
  const id = idDe(dados, 'id');
  const texto = typeof dados.texto === 'string' ? dados.texto.trim() : '';
  const foto = fotoDe(dados.foto);
  if ((!texto && !foto) || texto.length > 140) throw invalido('recado de 1 a 140 letras');
  return recados.mandarRecado(getFirestore(), eu, id, texto, avisar, foto);
});

export const verRecado = chamavel((eu, dados) => {
  const id = idDe(dados, 'recado');
  return recados.verRecado(getFirestore(), eu, id);
});
