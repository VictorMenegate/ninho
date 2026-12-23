import type { CallableRequest } from 'firebase-functions/v2/https';
import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import type { Aviso } from '../src/comum/avisos.js';
import * as chamaveis from '../src/recados/index.js';
import { mandarRecado, verRecado } from '../src/recados/recados.js';
import { ana, banco, beto, caio } from './banco.js';

const { db, limpar, fechar, casal } = banco('recados');
beforeEach(limpar);
afterAll(fechar);

const recados = () => db.collection('casais/c/recados').get();

describe('recados', () => {
  it('guarda o recado, avisa o outro e só quem recebeu marca como visto', async () => {
    await casal();
    let aviso: Aviso | undefined;
    await mandarRecado(db, ana, 'Volta logo', async (casalId, autor, montar) => {
      expect([casalId, autor]).toEqual(['c', 'ana']);
      aviso = montar('Ana');
    });
    expect(aviso).toEqual({ tipo: 'recado', titulo: 'Ana mandou um recado', tela: 'casa' });

    const [r] = (await recados()).docs;
    expect(r!.data()).toMatchObject({ autor: 'ana', texto: 'Volta logo', visto: false });
    expect(r!.get('em').toMillis()).toBeGreaterThan(0);

    await expect(verRecado(db, ana, r!.id)).rejects.toThrow('nao-tem');
    await expect(verRecado(db, beto, 'outro')).rejects.toThrow('nao-tem');
    await expect(verRecado(db, caio, r!.id)).rejects.toThrow('sem-casal');
    await verRecado(db, beto, r!.id);
    await verRecado(db, beto, r!.id);
    expect((await r!.ref.get()).get('visto')).toBe(true);
  });

  it('não vira erro quando o push falha', async () => {
    await casal();
    await mandarRecado(db, ana, 'Oi', async () => Promise.reject(new Error('sem rede')));
    expect((await recados()).size).toBe(1);
  });

  it('recusa entrada malformada', async () => {
    const casos: [keyof typeof chamaveis, unknown][] = [
      ['mandarRecado', {}],
      ['mandarRecado', { texto: '   ' }],
      ['mandarRecado', { texto: 'a'.repeat(141) }],
      ['mandarRecado', { texto: 5 }],
      ['verRecado', { recado: 'a/b' }],
      ['verRecado', {}],
    ];
    for (const [nome, data] of casos) {
      const req = { data, auth: { uid: 'ana', token: { name: 'Ana' } } } as unknown as CallableRequest;
      await expect(chamaveis[nome].run(req)).rejects.toMatchObject({ code: 'invalid-argument' });
    }
  });
});
