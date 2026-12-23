import { initializeApp } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';
import { getMessaging } from 'firebase-admin/messaging';
import { setGlobalOptions } from 'firebase-functions/v2';
import { onDocumentCreated } from 'firebase-functions/v2/firestore';
import { HttpsError, onCall, type CallableRequest } from 'firebase-functions/v2/https';
import { avisarOutro } from './avisos.js';
import * as convites from './convites.js';

initializeApp();
setGlobalOptions({ region: 'southamerica-east1', maxInstances: 5 });

function quemChama(req: CallableRequest): convites.Pessoa {
  if (!req.auth) throw new HttpsError('unauthenticated', 'entre primeiro');
  const nome = String(req.auth.token.name ?? '').trim().split(/\s+/)[0] || 'Amor';
  return { uid: req.auth.uid, nome: nome.slice(0, 40) };
}

async function comMotivo<T>(acao: Promise<T>): Promise<T> {
  try {
    return await acao;
  } catch (e) {
    if (e instanceof convites.ErroDeConvite) {
      throw new HttpsError('failed-precondition', e.motivo, { motivo: e.motivo });
    }
    throw e;
  }
}

export const criarConvite = onCall((req) => comMotivo(convites.criarConvite(getFirestore(), quemChama(req))));

export const aceitarConvite = onCall((req) => {
  const codigo = String(req.data?.codigo ?? '');
  if (!/^\d{6}$/.test(codigo)) throw new HttpsError('invalid-argument', 'código de 6 dígitos');
  return comMotivo(convites.aceitarConvite(getFirestore(), quemChama(req), codigo));
});

export const aoDesenhar = onDocumentCreated('casais/{casalId}/desenhos/{desenhoId}', async (evento) => {
  const autor = evento.data?.get('autor') as string | undefined;
  if (!autor) return;
  await avisarOutro(
    getFirestore(),
    (m) => getMessaging().sendEachForMulticast(m),
    evento.params.casalId,
    autor,
    { tipo: 'desenho', desenhoId: evento.params.desenhoId },
  );
});
