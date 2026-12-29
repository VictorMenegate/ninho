import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import { programaFeito as chamavel } from '../src/afazeres/index.ts';
import { programaFeito } from '../src/afazeres/programa.ts';
import type { Aviso } from '../src/comum/avisos.ts';
import { Invalido } from '../src/comum/erros.ts';
import type { Avisar } from '../src/filhote/filhote.ts';
import { ana, banco, beto, caio } from './banco.ts';

const { db, limpar, fechar, casal } = banco('programa');
beforeEach(limpar);
afterAll(fechar);

let avisos: [string, Aviso | null][] = [];
const avisar: Avisar = async (_casal, autor, montar) => {
  avisos.push([autor, montar('Ana')]);
};
beforeEach(() => {
  avisos = [];
});

const plano = (id: string, campos: Record<string, unknown> = {}) =>
  db.doc(`casais/c/afazeres/${id}`).set({ texto: 'Ver filme', feito: true, feitoPor: 'ana', autor: 'beto', ...campos });
const lerCasal = async () => (await db.doc('casais/c').get()).data()!;
const tarde = Date.parse('2026-12-29T18:00:00Z');
const DIA = 24 * 60 * 60_000;

describe('programa a dois', () => {
  it('rende ossinhos para os dois e avisa quem não marcou', async () => {
    await casal({ ossinhos: { ana: 3 } });
    await plano('filme');
    await programaFeito(db, ana, 'filme', avisar, tarde);
    expect(await lerCasal()).toMatchObject({ ossinhos: { ana: 13, beto: 10 }, ultimoPrograma: '2026-12-29' });
    expect(avisos).toEqual([
      ['ana', { tipo: 'programa', tela: 'nosso', titulo: 'Vocês ganharam ossinhos', texto: 'Ver filme: 10 para cada' }],
    ]);
  });

  it('paga uma vez por dia, seja qual for o plano e quem marcar', async () => {
    await casal();
    await plano('filme');
    await plano('pizza', { texto: 'Pedir pizza', feitoPor: 'beto' });
    await programaFeito(db, ana, 'filme', avisar, tarde);
    await programaFeito(db, ana, 'filme', avisar, tarde);
    await programaFeito(db, beto, 'pizza', avisar, tarde);
    expect((await lerCasal()).ossinhos).toEqual({ ana: 10, beto: 10 });
    expect(avisos).toHaveLength(1);

    await programaFeito(db, beto, 'pizza', avisar, tarde + DIA);
    expect((await lerCasal()).ossinhos).toEqual({ ana: 20, beto: 20 });
  });

  it('os dois marcando ao mesmo tempo recebem uma vez', async () => {
    await casal();
    await plano('filme');
    await plano('pizza');
    await Promise.all([programaFeito(db, ana, 'filme', avisar, tarde), programaFeito(db, beto, 'pizza', avisar, tarde)]);
    expect((await lerCasal()).ossinhos).toEqual({ ana: 10, beto: 10 });
    expect(avisos).toHaveLength(1);
  });

  it('o dia vira na meia-noite do casal, e não na do servidor', async () => {
    await casal();
    await plano('filme');
    await programaFeito(db, ana, 'filme', avisar, Date.parse('2026-12-29T14:00:00Z'));
    // Dia 30 para o servidor, 23h do dia 29 para o casal.
    await programaFeito(db, ana, 'filme', avisar, Date.parse('2026-12-30T02:00:00Z'));
    expect((await lerCasal()).ossinhos).toEqual({ ana: 10, beto: 10 });
    await programaFeito(db, ana, 'filme', avisar, Date.parse('2026-12-30T03:00:00Z'));
    expect((await lerCasal()).ossinhos).toEqual({ ana: 20, beto: 20 });
  });

  it('desmarcado ou apagado antes de a notícia chegar não paga', async () => {
    await casal();
    await plano('filme', { feito: false, feitoPor: null });
    await programaFeito(db, ana, 'filme', avisar, tarde);
    await programaFeito(db, ana, 'sumiu', avisar, tarde);
    expect((await lerCasal()).ossinhos).toEqual({ ana: 0, beto: 0 });
    expect((await lerCasal()).ultimoPrograma).toBeUndefined();
    expect(avisos).toEqual([]);
  });

  it('quem não é do casal não paga nada por ele', async () => {
    await casal();
    await plano('filme');
    await expect(programaFeito(db, caio, 'filme', avisar, tarde)).rejects.toThrow('sem-casal');
    expect((await lerCasal()).ossinhos).toEqual({ ana: 0, beto: 0 });
  });

  it('id que o app nunca manda não chega ao banco', () => {
    for (const id of [undefined, 7, '', '../c', 'a/b']) expect(() => chamavel.acao(ana, { plano: id })).toThrow(Invalido);
  });
});
