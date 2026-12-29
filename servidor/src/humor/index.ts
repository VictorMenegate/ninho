import { getFirestore } from 'firebase-admin/firestore';
import { avisar } from '../comum/avisos.ts';
import { casalDe, idDe, noticia } from '../comum/chamada.ts';
import { eDeHoje, montarAvisoDoHumor } from './aviso.ts';

/** Trocar de humor no mesmo dia não toca de novo: só o widget do outro se acerta. */
export const avisarHumor = noticia(async (eu, dados) => {
  const dia = idDe(dados, 'dia');
  const casal = await casalDe(getFirestore(), eu);
  const humor = await casal.collection('humores').doc(`${dia}_${eu.uid}`).get();
  await avisar(casal.id, eu.uid, (nome, fuso) => {
    if (!eDeHoje(dia, fuso)) return null;
    return dados.trocou === true ? { tipo: 'retrato' } : montarAvisoDoHumor(nome, humor.get('humor'), humor.get('frase'));
  });
});
