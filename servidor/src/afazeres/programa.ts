import type { Firestore } from 'firebase-admin/firestore';
import { meuCasal, type Pessoa } from '../comum/chamada.ts';
import { diaEm, fusoValido } from '../comum/dias.ts';
import { mexerOssinhos } from '../comum/ossinhos.ts';
import contrato from '../contrato/filhote.json' with { type: 'json' };
import type { Avisar } from '../filhote/filhote.ts';

/**
 * Um programa feito rende ossinhos para os dois, uma vez por dia do casal. O dia pago fica no casal: é ele que faz a
 * notícia repetida, os dois marcando juntos e o plano desmarcado e marcado de novo pagarem uma vez só.
 */
export async function programaFeito(db: Firestore, eu: Pessoa, plano: string, avisar: Avisar, agora = Date.now()) {
  const pago = await db.runTransaction(async (tx) => {
    const { ref, doc, outro } = await meuCasal(db, tx, eu.uid);
    const dia = diaEm(fusoValido(doc.get('fuso')), agora);
    if (doc.get('ultimoPrograma') === dia) return null;
    const afazer = await tx.get(ref.collection('afazeres').doc(plano));
    // A notícia pode chegar depois de a pessoa ter desmarcado ou apagado.
    if (afazer.get('feito') !== true) return null;
    for (const quem of [eu.uid, outro]) mexerOssinhos(tx, doc, quem, contrato.programa);
    tx.update(ref, { ultimoPrograma: dia });
    return { casalId: ref.id, texto: afazer.get('texto') as string };
  });
  if (!pago) return;
  await avisar(pago.casalId, eu.uid, () => ({
    tipo: 'programa', titulo: 'Vocês ganharam ossinhos', texto: `${pago.texto}: ${contrato.programa} para cada`, tela: 'nosso',
  }));
}
