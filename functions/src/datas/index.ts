import { onDocumentWritten } from 'firebase-functions/v2/firestore';
import { avisar } from '../comum/avisos.js';

/** A próxima data está no widget dos dois. O documento só diz quem criou; editada ou apagada, vai para os dois. */
export const aoMudarData = onDocumentWritten('casais/{casalId}/datas/{id}', async (evento) => {
  const { before, after } = evento.data!;
  await avisar(evento.params.casalId, before.exists ? null : after.get('autor'), () => ({ tipo: 'retrato' }));
});
