import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment, type RulesTestEnvironment } from '@firebase/rules-unit-testing';
import { addDoc, collection, deleteDoc, doc, getDoc, getDocs, serverTimestamp, setDoc, updateDoc } from 'firebase/firestore';
import { afterAll, beforeAll, beforeEach, describe, it } from 'vitest';

let env: RulesTestEnvironment;
beforeAll(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-ninho-regras',
    firestore: { rules: readFileSync('../firestore.rules', 'utf8') },
  });
});
afterAll(() => env.cleanup());
beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (c) => {
    const db = c.firestore();
    await setDoc(doc(db, 'casais/c'), { membros: ['ana', 'beto'] });
    await setDoc(doc(db, 'usuarios/ana'), { nome: 'Ana', casalId: 'c' });
    await setDoc(doc(db, 'convites/123456'), { dono: 'ana' });
    await setDoc(doc(db, 'casais/c/desenhos/d'), { autor: 'ana', tracos: 'x' });
  });
});

const como = (uid: string) => env.authenticatedContext(uid).firestore();
const desenho = (autor: string, extra = {}) => ({ autor, papel: 0, tracos: 'abc', criadoEm: serverTimestamp(), ...extra });

describe('regras', () => {
  it('o casal lê e desenha', async () => {
    await assertSucceeds(getDoc(doc(como('beto'), 'casais/c')));
    await assertSucceeds(getDocs(collection(como('beto'), 'casais/c/desenhos')));
    await assertSucceeds(addDoc(collection(como('beto'), 'casais/c/desenhos'), desenho('beto')));
  });

  it('quem é de fora não vê nada', async () => {
    for (const db of [como('caio'), env.unauthenticatedContext().firestore()]) {
      await assertFails(getDoc(doc(db, 'casais/c')));
      await assertFails(getDocs(collection(db, 'casais/c/desenhos')));
      await assertFails(addDoc(collection(db, 'casais/c/desenhos'), desenho('caio')));
      await assertFails(getDoc(doc(db, 'usuarios/ana')));
    }
  });

  it('ninguém se coloca num casal nem lê convite', async () => {
    await assertFails(setDoc(doc(como('caio'), 'usuarios/caio'), { casalId: 'c' }));
    await assertFails(updateDoc(doc(como('ana'), 'casais/c'), { membros: ['ana', 'caio'] }));
    await assertFails(getDoc(doc(como('caio'), 'convites/123456')));
  });

  it('desenho não pode ter outro autor, campo a mais nem ser enorme', async () => {
    const lista = collection(como('beto'), 'casais/c/desenhos');
    await assertFails(addDoc(lista, desenho('ana')));
    await assertFails(addDoc(lista, desenho('beto', { extra: 1 })));
    await assertFails(addDoc(lista, desenho('beto', { tracos: 'x'.repeat(300_001) })));
    await assertFails(deleteDoc(doc(como('beto'), 'casais/c/desenhos/d')));
    await assertSucceeds(deleteDoc(doc(como('ana'), 'casais/c/desenhos/d')));
  });

  it('cada um cuida só dos próprios aparelhos', async () => {
    const dado = { em: serverTimestamp() };
    await assertSucceeds(setDoc(doc(como('ana'), 'usuarios/ana/aparelhos/x'), dado));
    await assertFails(setDoc(doc(como('beto'), 'usuarios/ana/aparelhos/x'), dado));
  });
});
