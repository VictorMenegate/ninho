import type { CallableRequest } from 'firebase-functions/v2/https';
import { afterEach, describe, expect, it } from 'vitest';
import { chamavel, daLista } from '../src/comum/chamada.js';

const ana = { email: 'Ana@example.com', email_verified: true };

describe('quem pode usar o servidor', () => {
  afterEach(() => void delete process.env.PESSOAS);

  const chamar = (token: object) => chamavel(async (eu) => eu.nome).run({ auth: { uid: 'x', token }, data: {} } as CallableRequest);

  it('sem lista, qualquer conta', () => {
    expect(daLista(undefined, {})).toBe(true);
    expect(daLista(' ', ana)).toBe(true);
  });

  it('com lista, só quem está nela e com o e-mail conferido', () => {
    const lista = 'ana@example.com, beto@example.com';
    expect(daLista(lista, ana)).toBe(true);
    expect(daLista(lista, { ...ana, email_verified: false })).toBe(false);
    expect(daLista(lista, { email: 'caio@example.com', email_verified: true })).toBe(false);
    expect(daLista(lista, {})).toBe(false);
  });

  it('quem está fora recebe o motivo, e não chega à regra', async () => {
    process.env.PESSOAS = 'beto@example.com';
    await expect(chamar({ ...ana, name: 'Ana' })).rejects.toMatchObject({ details: { motivo: 'fora-da-lista' } });
    process.env.PESSOAS = 'ana@example.com';
    expect(await chamar({ ...ana, name: 'Ana Souza' })).toBe('Ana');
  });
});
