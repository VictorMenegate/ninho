import { onDocumentCreated } from 'firebase-functions/v2/firestore';
import { avisar } from '../comum/avisos.js';

export const aoDesenhar = onDocumentCreated('casais/{casalId}/desenhos/{desenhoId}', async (evento) => {
  const autor = evento.data?.get('autor') as string | undefined;
  if (!autor) return;
  await avisar(evento.params.casalId, autor, () => ({ tipo: 'desenho', desenhoId: evento.params.desenhoId }));
});
