import { afterAll, beforeEach, expect, it } from 'vitest';
import type { Aviso } from '../src/comum/avisos.ts';
import { PECAS, novoFilhote, type Filhote } from '../src/filhote/contrato.ts';
import { morarEm, morarNoNinho } from '../src/filhote/filhote.ts';
import { juntar } from '../src/filhote/ninho.ts';
import { acertarWidget } from '../src/filhote/retrato.ts';
import { ana, banco, beto, caio } from './banco.ts';

const { db, limpar, fechar, casal } = banco('ninho');
beforeEach(limpar);
afterAll(fechar);

const T0 = Date.parse('2026-03-10T15:00:00Z');
const DIA = 24 * 3_600_000;
const peca = (id: string) => PECAS.find((p) => p.id === id)!;
const casinha = peca('casinha');

let avisos: [string, Aviso][] = [];
const avisar = async (_: string, autor: string, montar: (n: string) => Aviso) => {
  avisos.push([autor, montar(autor === 'ana' ? 'Ana' : 'Beto')]);
};
let chamadas = 0;
const por = (quem: typeof ana, qual: typeof casinha, quanto: number, agora = T0, id = `j${chamadas++}`) =>
  juntar(db, quem, qual, quanto, avisar, id, agora);

const ref = db.doc('casais/c/filhote/atual');
async function preparar(ossinhos: { ana: number; beto: number }, filhote: Partial<Filhote> = {}) {
  avisos = [];
  await casal({ ossinhos });
  await ref.set({ ...novoFilhote(T0), ...filhote });
}
const ler = async () => (await ref.get()).data() as Filhote;
const ossinhos = async () => (await db.doc('casais/c').get()).get('ossinhos');

it('os dois juntam, leva só o que falta, e a peça pronta fica e rende o que custou', async () => {
  await preparar({ ana: 8, beto: 30 });
  expect(await por(ana, casinha, 4)).toEqual({ pos: 4, pronta: false, xp: 0, subiu: false, nivel: 1, premio: 0, ganhou: [] });
  expect(await ler()).toMatchObject({ vaquinhas: { casinha: { ana: 4 } } });
  await por(ana, casinha, 1);
  expect(await por(beto, casinha, 20)).toMatchObject({ pos: 5, pronta: true, xp: 10 });

  expect(await ossinhos()).toEqual({ ana: 3, beto: 25 });
  expect(await ler()).toMatchObject({ pecas: ['casinha'], vaquinhas: { casinha: { ana: 5, beto: 5 } }, xp: 10, pontos: 10 });
  await expect(por(ana, casinha, 1)).rejects.toThrow('ja-tem');
});

it('os dois pondo juntos nunca pagam a mais', async () => {
  await preparar({ ana: 10, beto: 10 });
  const r = await Promise.all([por(ana, casinha, 7), por(beto, casinha, 7)]);
  expect(r.map((x) => x.pos).sort()).toEqual([3, 7]);
  expect(r.filter((x) => x.pronta)).toHaveLength(1);
  const o = await ossinhos();
  expect(o.ana + o.beto).toBe(10);
});

it('a chamada repetida com o mesmo id não leva de novo, e responde igual', async () => {
  await preparar({ ana: 10, beto: 0 });
  const primeira = await por(ana, casinha, 3, T0, 'a');
  expect(await por(ana, casinha, 3, T0 + 1, 'a')).toEqual(primeira);
  expect(await ossinhos()).toEqual({ ana: 7, beto: 0 });
  expect(avisos).toHaveLength(1);
});

it('sem ossinhos, sem o nível do lugar ou sem casal, nada muda', async () => {
  await preparar({ ana: 2, beto: 0 }, { nivel: 7 });
  await expect(por(ana, casinha, 3)).rejects.toThrow('sem-ossinhos');
  await expect(por(ana, peca('patinhos'), 1)).rejects.toThrow('nivel-baixo');
  await expect(por(caio, casinha, 1)).rejects.toThrow('sem-casal');
  expect(await ossinhos()).toEqual({ ana: 2, beto: 0 });
  await ref.update({ nivel: 8 });
  expect((await por(ana, peca('patinhos'), 1)).pos).toBe(1);
});

it('avisa o outro uma vez por dia de quem põe, e sempre que uma peça fica pronta', async () => {
  await preparar({ ana: 20, beto: 0 });
  await por(ana, casinha, 1);
  await por(ana, casinha, 2);
  await por(ana, casinha, 3, T0 + DIA);
  await por(ana, casinha, 4, T0 + DIA);
  const [um, dois, pronta] = avisos.map(([, a]) => a);
  expect(avisos).toHaveLength(3);
  expect(um).toEqual({ tipo: 'filhote', titulo: 'Ana pôs 1 ossinho', texto: 'Casinha: 1 de 10', tela: 'ninho' });
  expect(dois).toMatchObject({ titulo: 'Ana pôs 3 ossinhos', texto: 'Casinha: 6 de 10' });
  expect(pronta).toEqual({ tipo: 'filhote', titulo: 'O ninho cresceu', texto: 'Casinha. Venha ver!', tela: 'ninho' });
});

it('peça cara pode subir de nível, e aí os dois ganham', async () => {
  await preparar({ ana: 90, beto: 0 }, { nivel: 1, pontos: 30 });
  // 120 pontos: 40 do primeiro nível, 60 do segundo, e sobram 20.
  expect(await por(ana, peca('balanco'), 90)).toMatchObject({ pronta: true, subiu: true, nivel: 3, premio: 6 });
  expect(await ossinhos()).toEqual({ ana: 6, beto: 6 });
  expect(avisos.map(([, a]) => 'titulo' in a && a.titulo)).toEqual(['O ninho cresceu', 'Golden subiu de nível']);
});

it('push que falha não desfaz o que foi posto', async () => {
  await preparar({ ana: 10, beto: 0 });
  await juntar(db, ana, casinha, 10, async () => Promise.reject(new Error('sem rede')), 'a', T0);
  expect((await ler()).pecas).toEqual(['casinha']);
});

it('ele muda para um lugar do ninho que já tem peça, e o app de antes segue vendo o cenário da loja', async () => {
  await preparar({ ana: 0, beto: 0 }, { pecas: ['casinha'], tem: ['sala', 'praia'], cenario: 'praia' });
  await morarNoNinho(db, ana, 'jardim');
  expect(await ler()).toMatchObject({ mora: 'jardim', cenario: 'praia' });
  await expect(morarNoNinho(db, ana, 'lago')).rejects.toThrow('nao-tem');

  // Escolher uma casa da loja o tira do ninho.
  await morarEm(db, beto, 'sala');
  expect((await ler()).cenario).toBe('sala');
  expect(await ler()).not.toHaveProperty('mora');
});

it('o widget do outro ganha a peça nova só do lugar onde ele mora', async () => {
  await preparar({ ana: 50, beto: 0 }, { pecas: ['casinha'], mora: 'jardim', nivel: 8 });
  for (const [qual, quantos] of [['canteiro', 1], ['patinhos', 0]] as const) {
    await ref.update({ vaquinhas: { [qual]: { beto: peca(qual).preco - 1 } } });
    const antes = await ler();
    await por(ana, peca(qual), 1);
    avisos = [];
    await acertarWidget(ref, antes, await ler(), avisar, 0, T0);
    expect(avisos.filter(([, a]) => a.tipo === 'retrato'), qual).toHaveLength(quantos);
  }
});
