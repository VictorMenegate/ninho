import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import {
  aceitarConvite, criarConvite, exigirVaga, primeiroNome, trocarCores, JANELA_ERROS_MS, MAX_ERROS, VALIDADE_MS,
} from '../src/convites/convites.ts';
import { ana, banco, beto, caio } from './banco.ts';

const { db, limpar, fechar } = banco('convites');
beforeEach(limpar);
afterAll(fechar);

it('usa o primeiro nome da conta do Google', () => {
  expect(primeiroNome('  Ana Clara Souza ')).toBe('Ana');
  expect(primeiroNome('a'.repeat(50))).toHaveLength(40);
  expect([primeiroNome(undefined), primeiroNome(' ')]).toEqual(['Amor', 'Amor']);
});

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

  it('com o Ninho cheio, só volta quem ainda tem o ninho guardado', async () => {
    await expect(exigirVaga(db, caio, 1)).resolves.toBeUndefined();
    const { codigo } = await criarConvite(db, ana);
    const { casalId } = await aceitarConvite(db, beto, codigo);
    await expect(exigirVaga(db, caio, 2)).resolves.toBeUndefined();
    await expect(exigirVaga(db, caio, 1)).rejects.toThrow('lotado');
    await db.doc('usuarios/ana').set({ antes: { casal: casalId } });
    await expect(exigirVaga(db, ana, 1)).resolves.toBeUndefined();
  });

  it('vale um dia, e o app conta a partir da chegada', async () => {
    expect(await criarConvite(db, ana, Date.now(), () => '111111')).toEqual({ codigo: '111111', valeMs: 24 * 60 * 60_000 });
  });

  it('pedir de novo devolve o código que o par já recebeu, com o prazo renovado', async () => {
    const t0 = 1_000_000_000_000;
    const codigos = ['111111', '222222'];
    const gerar = () => codigos.shift()!;
    await criarConvite(db, ana, t0, gerar);
    expect((await criarConvite(db, ana, t0 + VALIDADE_MS - 1, gerar)).codigo).toBe('111111');
    await aceitarConvite(db, beto, '111111', undefined, t0 + VALIDADE_MS + 1);
  });

  it('código novo, depois de vencido, some com o anterior', async () => {
    const t0 = 1_000_000_000_000;
    const codigos = ['111111', '222222'];
    const gerar = () => codigos.shift()!;
    await criarConvite(db, ana, t0, gerar);
    expect((await criarConvite(db, ana, t0 + VALIDADE_MS, gerar)).codigo).toBe('222222');
    expect((await db.collection('convites').get()).docs.map((d) => d.id)).toEqual(['222222']);
  });

  it('código vencido que outra pessoa pegou não é renovado nem apagado', async () => {
    const t0 = 1_000_000_000_000;
    await criarConvite(db, ana, t0, () => '111111');
    await criarConvite(db, beto, t0 + VALIDADE_MS, () => '111111');
    expect((await criarConvite(db, ana, t0 + VALIDADE_MS, () => '222222')).codigo).toBe('222222');
    expect((await db.doc('convites/111111').get()).get('dono')).toBe('beto');
  });

  it('quem aceita não apaga o código vencido que outra pessoa pegou', async () => {
    const t0 = 1_000_000_000_000;
    await criarConvite(db, beto, t0, () => '111111');
    const depois = t0 + VALIDADE_MS;
    await criarConvite(db, caio, depois, () => '111111');
    await criarConvite(db, ana, depois, () => '222222');
    await aceitarConvite(db, beto, '222222', undefined, depois);
    expect((await db.doc('convites/111111').get()).get('dono')).toBe('caio');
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
    await aceitarConvite(db, beto, codigo, undefined, t0 + JANELA_ERROS_MS);
  });

  it('troca as cores dos dois de uma vez', async () => {
    const { codigo } = await criarConvite(db, ana);
    const { casalId } = await aceitarConvite(db, beto, codigo);
    const cores = async () => (await db.doc(`casais/${casalId}`).get()).get('cores');
    await trocarCores(db, beto, 'azul');
    expect(await cores()).toEqual({ ana: 'roxo', beto: 'azul' });
    // Repetir a chamada que ficou sem resposta não pode voltar atrás.
    await trocarCores(db, beto, 'azul');
    expect(await cores()).toEqual({ ana: 'roxo', beto: 'azul' });
    await expect(trocarCores(db, caio, 'azul')).rejects.toThrow('sem-casal');
  });
});
