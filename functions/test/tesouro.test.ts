import { afterAll, beforeEach, expect, it } from 'vitest';
import { ITENS, novoFilhote } from '../src/filhote/contrato.js';
import { acharTesouro, type Sorteio } from '../src/filhote/tesouro.js';
import { ana, banco, beto, caio } from './banco.js';

const { db, limpar, fechar, casal } = banco('tesouro');
beforeEach(limpar);
afterAll(fechar);

const T0 = Date.parse('2026-03-10T15:00:00Z');
const HORA = 3_600_000;
const avisos: string[] = [];
const avisar = async (_: string, autor: string) => avisos.push(autor);

async function preparar(filhote: Record<string, unknown> = {}, doCasal: Record<string, unknown> = {}) {
  avisos.length = 0;
  await casal(doCasal);
  await db.doc('casais/c/filhote/atual').set({ ...novoFilhote(T0), ...filhote });
}
const ler = async () => (await db.doc('casais/c/filhote/atual').get()).data()!;
const oCasal = async () => (await db.doc('casais/c').get()).data()!;

/** Devolve os números na ordem; repete o último. */
const saem = (...numeros: number[]): Sorteio => () => (numeros.length > 1 ? numeros.shift()! : numeros[0]!);

it('ossinhos vão para quem achou, e o filhote guarda o dia, quem e o quê', async () => {
  await preparar();
  const r = await acharTesouro(db, ana, avisar, 'a', T0, saem(0.59, 0.99));
  expect(r).toEqual({ xp: 10, subiu: false, ossinhos: 12, item: null });
  expect((await oCasal()).ossinhos).toEqual({ ana: 12, beto: 0 });

  const f = await ler();
  expect(f.tesouro).toEqual({ dia: '2026-03-10', quem: 'ana', ossinhos: 12, item: null });
  expect(f.xp).toBe(10);
  expect(f.necessidades.carinho.valor).toBe(65);
  expect(f.ultimo).toEqual({ uid: 'ana', acao: 'tesouro', em: T0 });
  expect((await oCasal()).sequencia).toEqual({ dias: 1, ultimoDia: '2026-03-10', recorde: 1 });
});

it('dá de 5 a 12 ossinhos', async () => {
  await preparar();
  expect((await acharTesouro(db, ana, avisar, 'a', T0, saem(0, 0))).ossinhos).toBe(5);
});

it('comida vai para a mochila, e nunca é a ração', async () => {
  await preparar({ mochila: { biscoito: 3 } });
  const pagas = ITENS.filter((i) => i.tipo === 'comida' && i.preco > 0).map((i) => i.id);
  for (const [dia, id] of pagas.entries()) {
    const r = await acharTesouro(db, ana, avisar, id, T0 + dia * 24 * HORA, saem(0.6, (dia + 0.5) / pagas.length));
    expect(r).toMatchObject({ ossinhos: 0, item: id });
  }
  expect((await ler()).mochila).toEqual({ biscoito: 4, cenoura: 1, melancia: 1, osso: 1, bolo: 1 });
  expect((await oCasal()).ossinhos.ana).toBe(0);
});

it('roupa é sempre uma que falta; com todas, vêm 20 ossinhos', async () => {
  const roupas = ITENS.filter((i) => i.tipo === 'roupa').map((i) => i.id);
  await preparar({ tem: ['sala', ...roupas.filter((r) => r !== 'coroa' && r !== 'flor')] });
  expect((await acharTesouro(db, ana, avisar, 'a', T0, saem(0.95, 0.99))).item).toBe('coroa');
  expect((await acharTesouro(db, ana, avisar, 'b', T0 + 24 * HORA, saem(0.99, 0.99))).item).toBe('flor');
  expect((await ler()).tem).toEqual(expect.arrayContaining(roupas));
  expect(await acharTesouro(db, beto, avisar, 'c', T0 + 48 * HORA, saem(0.99))).toMatchObject({ ossinhos: 20, item: null });
  expect((await oCasal()).ossinhos).toEqual({ ana: 0, beto: 20 });
});

it('um por dia para os dois, no fuso do casal', async () => {
  await preparar();
  await acharTesouro(db, ana, avisar, 'a', T0, saem(0));
  await expect(acharTesouro(db, beto, avisar, 'b', T0 + HORA, saem(0))).rejects.toThrow('ja-achou');
  // 02h UTC do dia 11 ainda é dia 10 em São Paulo.
  await expect(acharTesouro(db, ana, avisar, 'c', Date.parse('2026-03-11T02:00:00Z'), saem(0))).rejects.toThrow('ja-achou');
  await acharTesouro(db, beto, avisar, 'd', Date.parse('2026-03-11T04:00:00Z'), saem(0));
  expect(await ler()).toMatchObject({ xp: 20, tesouro: { dia: '2026-03-11', quem: 'beto' } });
  expect((await oCasal()).sequencia).toEqual({ dias: 2, ultimoDia: '2026-03-11', recorde: 2 });
});

it('os dois cavando juntos, um leva', async () => {
  await preparar();
  const r = await Promise.allSettled([
    acharTesouro(db, ana, avisar, 'a', T0, saem(0)),
    acharTesouro(db, beto, avisar, 'b', T0, saem(0)),
  ]);
  expect(r.filter((x) => x.status === 'fulfilled')).toHaveLength(1);
  const o = (await oCasal()).ossinhos;
  expect(o.ana + o.beto).toBe(5);
});

it('quem ficou sem resposta repete o id e recebe o mesmo prêmio, sem ganhar outro', async () => {
  await preparar({ xp: 35 });
  const primeira = await acharTesouro(db, ana, avisar, 'a', T0, saem(0.7, 0.99));
  expect(primeira).toEqual({ xp: 10, subiu: true, ossinhos: 0, item: 'bolo' });
  expect(await acharTesouro(db, ana, avisar, 'a', T0 + 1000, saem(0))).toEqual(primeira);
  expect((await ler()).mochila.bolo).toBe(1);
  expect(avisos).toEqual(['ana']);
});

it('só quem tem casal acha', async () => {
  await preparar();
  await expect(acharTesouro(db, caio, avisar, 'a', T0, saem(0))).rejects.toThrow('sem-casal');
});
