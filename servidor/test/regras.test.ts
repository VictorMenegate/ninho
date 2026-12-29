import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment, type RulesTestEnvironment } from '@firebase/rules-unit-testing';
import {
  addDoc, collection, deleteDoc, doc, getDoc, getDocs, serverTimestamp, setDoc, updateDoc, writeBatch, type DocumentData,
} from 'firebase/firestore';
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest';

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
    for (const caminho of SO_DO_SERVIDOR) await setDoc(doc(db, caminho), { ossinhos: 5 });
  });
});

const SO_DO_SERVIDOR = ['filhote/atual', 'pedidos/x', 'guardados/x', 'recados/x'].map((c) => `casais/c/${c}`);

const como = (uid: string) => env.authenticatedContext(uid).firestore();
const desenho = (autor: string, extra = {}) => ({ autor, papel: 0, tracos: 'abc', criadoEm: serverTimestamp(), ...extra });
const chamada = (extra = {}) => ({ de: 'ana', funcao: 'cuidar', dados: { acao: 'carinho' }, em: serverTimestamp(), ...extra });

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

  it('separados, nem os dois entram mais no ninho', async () => {
    await env.withSecurityRulesDisabled(async (c) => {
      await updateDoc(doc(c.firestore(), 'casais/c'), { fim: serverTimestamp() });
      await setDoc(doc(c.firestore(), 'casais/c/mercado/x'), { texto: 'Leite', pegoPor: null, autor: 'ana', em: serverTimestamp() });
      await setDoc(doc(c.firestore(), 'denuncias/x'), { de: 'ana', contra: 'beto' });
    });
    for (const db of [como('ana'), como('beto')]) {
      await assertFails(getDoc(doc(db, 'casais/c')));
      await assertFails(getDocs(collection(db, 'casais/c/desenhos')));
      for (const caminho of [...SO_DO_SERVIDOR, 'casais/c/mercado/x', 'denuncias/x']) await assertFails(getDoc(doc(db, caminho)));
      await assertFails(deleteDoc(doc(db, 'casais/c/mercado/x')));
    }
    await assertFails(addDoc(collection(como('ana'), 'casais/c/desenhos'), desenho('ana')));
    await assertFails(deleteDoc(doc(como('ana'), 'casais/c/desenhos/d')));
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

  it('na fila, cada um só deixa e lê a própria chamada, e quem responde é o servidor', async () => {
    const minha = doc(como('ana'), 'chamadas/x');
    await assertSucceeds(setDoc(minha, chamada()));
    await assertSucceeds(getDoc(minha));
    await assertFails(getDoc(doc(como('beto'), 'chamadas/x')));
    await assertFails(getDocs(collection(como('ana'), 'chamadas')));
    await assertFails(updateDoc(minha, { resposta: {} }));
    await assertFails(deleteDoc(minha));
    for (const ruim of [{ de: 'beto' }, { resposta: {} }, { funcao: 1 }, { dados: 'x' }, { em: new Date(0) }]) {
      await assertFails(addDoc(collection(como('ana'), 'chamadas'), chamada(ruim)));
    }
    await assertFails(addDoc(collection(env.unauthenticatedContext().firestore(), 'chamadas'), chamada()));
  });

  it('o desenho e a notícia dele entram juntos ou não entram', async () => {
    const db = como('beto');
    const mandar = (de: string) => {
      const novo = doc(collection(db, 'casais/c/desenhos'));
      return writeBatch(db)
        .set(novo, desenho('beto'))
        .set(doc(collection(db, 'chamadas')), chamada({ de, funcao: 'avisarDesenho', dados: { desenho: novo.id } }))
        .commit();
    };
    await assertSucceeds(mandar('beto'));
    await assertFails(mandar('ana'));
    expect((await getDocs(collection(db, 'casais/c/desenhos'))).size).toBe(2);
  });

  it('cada um cuida só dos próprios aparelhos', async () => {
    const dado = { em: serverTimestamp() };
    await assertSucceeds(setDoc(doc(como('ana'), 'usuarios/ana/aparelhos/x'), dado));
    await assertFails(setDoc(doc(como('beto'), 'usuarios/ana/aparelhos/x'), dado));
  });

  it('filhote, pedidos, vales guardados e recados só mudam pelo servidor', async () => {
    const db = como('ana');
    for (const caminho of SO_DO_SERVIDOR) {
      const d = doc(db, caminho);
      await assertSucceeds(getDoc(d));
      await assertFails(getDoc(doc(como('caio'), caminho)));
      await assertFails(setDoc(d, { ossinhos: 99 }));
      await assertFails(updateDoc(d, { ossinhos: 99 }));
      await assertFails(deleteDoc(d));
      await assertFails(setDoc(doc(db, `${caminho}-novo`), { ossinhos: 99 }));
    }
    await assertFails(updateDoc(doc(db, 'casais/c'), { 'ossinhos.ana': 99 }));
  });

  // O que a Ana escreve direto, sem passar pelo servidor: um documento bom e o que cada regra segura.
  const escritas: Record<string, { bom: DocumentData; ruins: DocumentData[]; id?: string }> = {
    humores: {
      id: '2026-12-23_ana',
      bom: { autor: 'ana', dia: '2026-12-23', humor: 'feliz', frase: '', em: serverTimestamp() },
      ruins: [{ autor: 'beto' }, { extra: 1 }, { dia: '2026-12-24' }, { humor: 'sumido' }, { frase: 'x'.repeat(141) }, { em: new Date(0) }],
    },
    datas: {
      bom: { titulo: 'Natal', dia: '2026-12-25', todoAno: true, icone: 'presente', autor: 'ana', em: serverTimestamp() },
      ruins: [{ autor: 'beto' }, { extra: 1 }, { titulo: '' }, { titulo: 'x'.repeat(61) }, { dia: '25/12/2026' }, { todoAno: 'sim' }],
    },
    afazeres: {
      bom: { texto: 'Ver filme', feito: false, dia: null, autor: 'ana', feitoPor: null, em: serverTimestamp() },
      ruins: [{ autor: 'beto' }, { extra: 1 }, { texto: '' }, { texto: 'x'.repeat(121) }, { dia: 'amanhã' }, { feito: 1 }, { feitoPor: 'beto' }, { tipo: 'dormir' }, { tipo: null }],
    },
    mercado: {
      bom: { texto: 'Leite', pegoPor: null, autor: 'ana', em: serverTimestamp() },
      ruins: [{ autor: 'beto' }, { extra: 1 }, { texto: '' }, { texto: 'x'.repeat(61) }, { pegoPor: 'beto' }, { em: 'ontem' }],
    },
    vales: {
      bom: { titulo: 'Massagem', preco: 30, de: 'ana', em: serverTimestamp() },
      ruins: [{ de: 'beto' }, { extra: 1 }, { titulo: '' }, { preco: 0 }, { preco: 201 }, { preco: 1.5 }, { em: new Date(0) }],
    },
  };
  for (const [colecao, { bom, ruins, id = 'x' }] of Object.entries(escritas)) {
    it(`${colecao}: entra o que é válido, e só de quem escreveu`, async () => {
      const caminho = `casais/c/${colecao}/${id}`;
      for (const ruim of ruins) {
        await assertFails(setDoc(doc(como('ana'), caminho), { ...bom, ...ruim })).catch((e) => {
          throw new Error(`passou: ${JSON.stringify(ruim)}`, { cause: e });
        });
      }
      await assertFails(setDoc(doc(como('caio'), caminho), bom));
      await assertSucceeds(setDoc(doc(como('ana'), caminho), bom));
      await assertSucceeds(getDoc(doc(como('beto'), caminho)));
      await assertFails(getDoc(doc(como('caio'), caminho)));
    });
  }

  it('a data, o afazer e o mercado são dos dois, mas o autor não muda; o vale e o humor são de quem fez', async () => {
    for (const [colecao, { bom, id = 'x' }] of Object.entries(escritas)) {
      await assertSucceeds(setDoc(doc(como('ana'), `casais/c/${colecao}/${id}`), bom));
    }
    const beto = (caminho: string) => doc(como('beto'), `casais/c/${caminho}`);
    await assertSucceeds(updateDoc(beto('datas/x'), { titulo: 'Natal na vó' }));
    await assertFails(updateDoc(beto('datas/x'), { autor: 'beto' }));
    await assertSucceeds(updateDoc(beto('afazeres/x'), { feito: true, feitoPor: 'beto' }));
    await assertFails(updateDoc(beto('afazeres/x'), { autor: 'beto' }));
    await assertSucceeds(updateDoc(beto('afazeres/x'), { tipo: 'filme' }));
    // Marcado pelo Beto, a Ana ainda pode mudar o texto.
    await assertSucceeds(updateDoc(doc(como('ana'), 'casais/c/afazeres/x'), { texto: 'Ver dois filmes' }));
    await assertSucceeds(updateDoc(beto('mercado/x'), { pegoPor: 'beto' }));
    await assertFails(updateDoc(beto('mercado/x'), { autor: 'beto' }));
    await assertFails(updateDoc(beto('mercado/x'), { pegoPor: 'ana' }));
    await assertSucceeds(updateDoc(doc(como('ana'), 'casais/c/mercado/x'), { pegoPor: null }));
    await assertFails(updateDoc(beto('humores/2026-12-23_ana'), { frase: 'oi' }));
    await assertFails(updateDoc(doc(como('ana'), 'casais/c/vales/x'), { preco: 1 }));
    await assertFails(deleteDoc(beto('vales/x')));
    await assertSucceeds(deleteDoc(doc(como('ana'), 'casais/c/vales/x')));
    await assertSucceeds(deleteDoc(beto('datas/x')));
    await assertFails(deleteDoc(doc(como('caio'), 'casais/c/mercado/x')));
    await assertFails(getDocs(collection(como('caio'), 'casais/c/mercado')));
    await assertSucceeds(deleteDoc(beto('mercado/x')));
  });
});
