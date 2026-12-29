import { FieldValue, type Firestore } from 'firebase-admin/firestore';
import { meuCasal, type Pessoa } from '../comum/chamada.ts';
import { ErroDeRegra } from '../comum/erros.ts';
import type { Avisar } from '../filhote/filhote.ts';
import type { Foto } from './foto.ts';

/** Sorteado pelo aparelho, uma vez por bilhete: repetir a chamada que ficou sem resposta não manda em dobro. */
export async function mandarRecado(
  db: Firestore,
  eu: Pessoa,
  id: string,
  texto: string,
  avisar: Avisar,
  foto: Foto | null = null,
) {
  const casalId = await db.runTransaction(async (tx) => {
    const { ref } = await meuCasal(db, tx, eu.uid);
    const novo = ref.collection('recados').doc(id);
    const jaFoi = await tx.get(novo);
    if (jaFoi.exists) {
      if (jaFoi.get('autor') !== eu.uid) throw new ErroDeRegra('ja-foi');
      return null;
    }
    tx.create(novo, {
      autor: eu.uid,
      texto,
      em: FieldValue.serverTimestamp(),
      visto: false,
      ...(foto && { foto }),
    });
    return ref.id;
  });
  if (!casalId) return;
  // O recado já está gravado: um erro aqui faria a pessoa mandar de novo, em dobro.
  await avisar(casalId, eu.uid, (nome) => ({
    tipo: 'recado',
    titulo: `${nome} mandou ${foto ? 'uma foto' : 'um recado'}`,
    tela: 'casa',
  })).catch((e) => console.warn('aviso do recado', e));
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
