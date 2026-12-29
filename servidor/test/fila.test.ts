import { FieldValue, Timestamp, type DocumentReference } from 'firebase-admin/firestore';
import { afterAll, afterEach, beforeEach, expect, it, vi } from 'vitest';
import { chamavel, noticia } from '../src/comum/chamada.ts';
import { ErroDeRegra } from '../src/comum/erros.ts';
import { atender, parada } from '../src/fila.ts';
import { banco } from './banco.ts';

const { db, limpar, fechar } = banco('fila');
let parar = () => {};
let feitas: string[] = [];

const funcoes = {
  somar: chamavel(async (eu, { a, b }) => ({ quem: eu.uid, total: Number(a) + Number(b) })),
  calar: chamavel(async () => undefined),
  negar: chamavel(async () => { throw new ErroDeRegra('muito-cedo'); }),
  // Como as que conferem a entrada antes de abrir o banco: falha antes de devolver a promessa.
  quebrar: chamavel(() => { throw new Error('segredo'); }),
  fazer: chamavel(async (_, { oque }) => void feitas.push(String(oque))),
  contar: noticia(async (_, { oque }) => void feitas.push(String(oque))),
};
const ligar = () => { parar = atender(db, funcoes, (e) => { throw e; }, 200); };

beforeEach(async () => {
  feitas = [];
  await limpar();
});
afterEach(() => {
  parar();
  vi.restoreAllMocks();
});
afterAll(fechar);

const atras = (ms: number) => Timestamp.fromMillis(Date.now() - ms);
async function deixar(funcao: string, dados = {}, extra = {}) {
  const ref = db.collection('chamadas').doc();
  await ref.set({ de: 'ana', funcao, dados, em: FieldValue.serverTimestamp(), ...extra });
  return ref;
}
const sumir = (ref: DocumentReference) => vi.waitFor(async () => expect((await ref.get()).exists).toBe(false), 5_000);

/** O que o app faz: deixa a chamada e fica de olho nela. */
async function chamar(funcao: string, dados = {}) {
  const ref = await deixar(funcao, dados);
  const volta = await new Promise((pronto) => {
    const chega = ref.onSnapshot((d) => {
      if (d.get('resposta') === undefined && d.get('erro') === undefined) return;
      chega();
      pronto({ resposta: d.get('resposta'), erro: d.get('erro') });
    });
  });
  await sumir(ref);
  return volta;
}

it('responde no mesmo documento, sabendo de quem é, e apaga depois de lida', async () => {
  ligar();
  expect(await chamar('somar', { a: 2, b: 3 })).toEqual({ resposta: { quem: 'ana', total: 5 } });
  expect(await chamar('calar')).toEqual({ resposta: {} });
});

it('o motivo da regra volta; o de um defeito fica no servidor', async () => {
  const visto = vi.spyOn(console, 'error').mockReturnValue();
  ligar();
  expect(await chamar('negar')).toEqual({ erro: 'muito-cedo' });
  expect(visto).not.toHaveBeenCalled();
  expect(await chamar('quebrar')).toEqual({ erro: 'servidor' });
  expect(await chamar('toString')).toEqual({ erro: 'servidor' });
  expect(visto).toHaveBeenCalledTimes(2);
});

it('ao voltar, faz o que ainda serve e larga o que ninguém mais espera', async () => {
  const deixadas = await Promise.all([
    deixar('fazer', { oque: 'de agora' }),
    deixar('fazer', { oque: 'de quem já desistiu' }, { em: atras(16_000) }),
    deixar('fazer', { oque: 'já respondida' }, { resposta: {} }),
    deixar('contar', { oque: 'notícia atrasada' }, { em: atras(3_600_000) }),
  ]);
  ligar();
  await Promise.all(deixadas.map(sumir));
  expect(feitas.sort()).toEqual(['de agora', 'notícia atrasada']);
});

it('coisa velha na fila diz que a escuta parou', async () => {
  expect(await parada(db)).toBe(false);
  await deixar('fazer', {}, { em: atras(2 * 60_000) });
  expect(await parada(db)).toBe(false);
  await deixar('fazer', {}, { em: atras(4 * 60_000) });
  expect(await parada(db)).toBe(true);
});
