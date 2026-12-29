import { getFirestore } from 'firebase-admin/firestore';
import { avisar } from '../comum/avisos.ts';
import { casalDe, noticia } from '../comum/chamada.ts';

/** A próxima data está no widget do outro. */
export const avisarData = noticia(async (eu) => {
  const casal = await casalDe(getFirestore(), eu);
  await avisar(casal.id, eu.uid, () => ({ tipo: 'retrato' }));
});
