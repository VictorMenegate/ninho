import { getFirestore } from 'firebase-admin/firestore';
import { avisar } from '../comum/avisos.ts';
import { idDe, noticia } from '../comum/chamada.ts';
import * as programa from './programa.ts';

/** O app marca o plano direto no banco, até sem internet. Isto chega junto, e quem paga é o servidor. */
export const programaFeito = noticia((eu, dados) => {
  const id = idDe(dados, 'plano');
  return programa.programaFeito(getFirestore(), eu, id, avisar);
});
