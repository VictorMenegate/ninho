import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import { aceitarConvite, criarConvite, trocarCores, JANELA_ERROS_MS, MAX_ERROS, VALIDADE_MS } from '../src/convites/convites.js';
import { ana, banco, beto, caio } from './banco.js';

const { db, limpar, fechar } = banco('convites');
beforeEach(limpar);
afterAll(fechar);

describe('convites', () => {
  it('liga duas pessoas e gasta o código', async () => {
    const { codigo } = await criarConvite(db, ana);
    expect(codigo).toMatch(/^\d{6}$/);
    const { casalId } = await aceitarConvite(db, beto, codigo);

    const casal = await db.doc(`casais/${casalId}`).get();
    expect(casal.get('membros')).toEqual(['ana', 'beto']);
    expect(casal.get('nomes')).toEqual({ ana: 'Ana', beto: 'Beto' });
    expect(casal.get('ossinhos')).toEqual({ ana: 0, beto: 0 });
    expect(casal.get('cores')).toEqual({ ana: 'azul', beto: 'roxo' });
    expect((await casal.ref.collection('filhote').doc('atual').get()).get('cenario')).toBe('sala');
    expect(casal.get('fuso')).toBe('America/Sao_Paulo');
    for (const uid of ['ana', 'beto']) {
      const u = await db.doc(`usuarios/${uid}`).get();
      expect(u.get('casalId')).toBe(casalId);
      expect(u.get('convite')).toBeUndefined();
    }
    await expect(aceitarConvite(db, caio, codigo)).rejects.toThrow('codigo-invalido');
  });

  it('só uma pessoa entra quando duas usam o código juntas', async () => {
    const { codigo } = await criarConvite(db, ana);
    const r = await Promise.allSettled([aceitarConvite(db, beto, codigo), aceitarConvite(db, caio, codigo)]);
    expect(r.filter((x) => x.status === 'fulfilled')).toHaveLength(1);
    expect((await db.collection('casais').get()).size).toBe(1);
  });

  it('recusa código vencido, próprio e de quem já tem casal', async () => {
    const t0 = 1_000_000_000_000;
    const { codigo } = await criarConvite(db, ana, t0);
    await expect(aceitarConvite(db, ana, codigo, undefined, t0)).rejects.toThrow('proprio-codigo');
    await expect(aceitarConvite(db, beto, codigo, undefined, t0 + VALIDADE_MS)).rejects.toThrow('codigo-invalido');
    await aceitarConvite(db, beto, codigo, undefined, t0 + VALIDADE_MS - 1);
    await expect(criarConvite(db, ana)).rejects.toThrow('ja-tem-casal');
  });

  it('código novo invalida o anterior', async () => {
    const codigos = ['111111', '222222'];
    const gerar = () => codigos.shift()!;
    await criarConvite(db, ana, Date.now(), gerar);
    await criarConvite(db, ana, Date.now(), gerar);
    await expect(aceitarConvite(db, beto, '111111')).rejects.toThrow('codigo-invalido');
    await aceitarConvite(db, beto, '222222');
  });

  it('não toma o código ativo de outra pessoa', async () => {
    const codigos = ['111111', '111111', '333333'];
    const gerar = () => codigos.shift()!;
    await criarConvite(db, ana, Date.now(), gerar);
    expect((await criarConvite(db, beto, Date.now(), gerar)).codigo).toBe('333333');
  });

  it('trava quem fica chutando e solta depois da janela', async () => {
    const t0 = 1_000_000_000_000;
    for (let i = 0; i < MAX_ERROS; i++) {
      await expect(aceitarConvite(db, beto, '000000', undefined, t0)).rejects.toThrow('codigo-invalido');
    }
    const { codigo } = await criarConvite(db, ana, t0, () => '444444');
    await expect(aceitarConvite(db, beto, codigo, undefined, t0 + 1)).rejects.toThrow('muitas-tentativas');
    const depois = t0 + JANELA_ERROS_MS;
    await criarConvite(db, ana, depois, () => '555555');
    await aceitarConvite(db, beto, '555555', undefined, depois);
  });

  it('troca as cores dos dois de uma vez', async () => {
    const { codigo } = await criarConvite(db, ana);
    const { casalId } = await aceitarConvite(db, beto, codigo);
    await trocarCores(db, beto);
    expect((await db.doc(`casais/${casalId}`).get()).get('cores')).toEqual({ ana: 'roxo', beto: 'azul' });
    await expect(trocarCores(db, caio)).rejects.toThrow('sem-casal');
  });

  it('pedir a mesma cor duas vezes não desfaz a troca', async () => {
    const { codigo } = await criarConvite(db, ana);
    const { casalId } = await aceitarConvite(db, beto, codigo);
    await trocarCores(db, beto, 'azul');
    await trocarCores(db, beto, 'azul');
    expect((await db.doc(`casais/${casalId}`).get()).get('cores')).toEqual({ ana: 'roxo', beto: 'azul' });
  });
});
