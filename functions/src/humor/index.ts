import { onDocumentCreated } from 'firebase-functions/v2/firestore';
import { avisar } from '../comum/avisos.js';
import { montarAvisoDoHumor } from './aviso.js';

// Só na criação: trocar de humor no mesmo dia não avisa de novo.
export const aoContarHumor = onDocumentCreated('casais/{casalId}/humores/{id}', async (evento) => {
  const autor = evento.data?.get('autor') as string | undefined;
  const humor = evento.data?.get('humor');
  const frase = evento.data?.get('frase');
  if (!autor || !montarAvisoDoHumor('', humor, frase)) return;
  await avisar(evento.params.casalId, autor, (nome) => montarAvisoDoHumor(nome, humor, frase)!);
});
