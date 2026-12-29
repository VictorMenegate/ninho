import { getFirestore } from 'firebase-admin/firestore';
import { avisar } from '../comum/avisos.ts';
import { casalDe, idDe, noticia } from '../comum/chamada.ts';

export const avisarDesenho = noticia(async (eu, dados) => {
  const desenhoId = idDe(dados, 'desenho');
  const casal = await casalDe(getFirestore(), eu);
  await avisar(casal.id, eu.uid, () => ({ tipo: 'desenho', desenhoId }));
});
