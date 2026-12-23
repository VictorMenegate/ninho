import { FieldValue, type Firestore } from 'firebase-admin/firestore';
import { meuCasal, type Pessoa } from '../comum/chamada.js';
import { ErroDeRegra } from '../comum/erros.js';
import type { Avisar } from '../filhote/filhote.js';

export async function mandarRecado(db: Firestore, eu: Pessoa, texto: string, avisar: Avisar) {
  const casalId = await db.runTransaction(async (tx) => {
    const { ref } = await meuCasal(db, tx, eu.uid);
    tx.create(ref.collection('recados').doc(), {
      autor: eu.uid,
      texto,
      em: FieldValue.serverTimestamp(),
      visto: false,
    });
    return ref.id;
  });
  // O recado já está gravado: um erro aqui faria a pessoa mandar de novo, em dobro.
  await avisar(casalId, eu.uid, (nome) => ({ tipo: 'recado', titulo: `${nome} mandou um recado`, tela: 'casa' })).catch(
    (e) => console.warn('aviso do recado', e),
  );
}

export async function verRecado(db: Firestore, eu: Pessoa, id: string) {
  await db.runTransaction(async (tx) => {
    const { ref } = await meuCasal(db, tx, eu.uid);
    const recado = await tx.get(ref.collection('recados').doc(id));
    // O próprio recado conta como inexistente: só quem recebeu marca.
    if (!recado.exists || recado.get('autor') === eu.uid) throw new ErroDeRegra('nao-tem');
    tx.update(recado.ref, { visto: true });
  });
}
