import { onDocumentCreated, onDocumentUpdated } from 'firebase-functions/v2/firestore';
import { avisar } from '../comum/avisos.js';
import { eDeHoje, montarAvisoDoHumor } from './aviso.js';

const HUMOR = 'casais/{casalId}/humores/{id}';

export const aoContarHumor = onDocumentCreated(HUMOR, async (evento) => {
  const d = evento.data?.data();
  if (!d) return;
  await avisar(evento.params.casalId, d.autor, (nome, fuso) =>
    eDeHoje(d.dia, fuso) ? montarAvisoDoHumor(nome, d.humor, d.frase) : null,
  );
});

// Trocar de humor no mesmo dia não toca de novo: só o widget do outro se acerta.
export const aoTrocarHumor = onDocumentUpdated(HUMOR, async (evento) => {
  const antes = evento.data?.before.data();
  const depois = evento.data?.after.data();
  if (!depois || antes?.humor === depois.humor) return;
  await avisar(evento.params.casalId, depois.autor, (_, fuso) => (eDeHoje(depois.dia, fuso) ? { tipo: 'retrato' } : null));
});
