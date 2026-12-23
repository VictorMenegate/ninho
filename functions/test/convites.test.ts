import { deleteApp, initializeApp } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';
import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import { avisarOutro } from '../src/avisos.js';
import { aceitarConvite, criarConvite, JANELA_ERROS_MS, MAX_ERROS, VALIDADE_MS } from '../src/convites.js';

const PROJETO = 'demo-ninho';
const app = initializeApp({ projectId: PROJETO });
const db = getFirestore(app);
const ana = { uid: 'ana', nome: 'Ana' };
const beto = { uid: 'beto', nome: 'Beto' };
const caio = { uid: 'caio', nome: 'Caio' };

beforeEach(async () => {
  const host = process.env.FIRESTORE_EMULATOR_HOST;
  await fetch(`http://${host}/emulator/v1/projects/${PROJETO}/databases/(default)/documents`, { method: 'DELETE' });
});
afterAll(() => deleteApp(app));

describe('convites', () => {
  it('liga duas pessoas e gasta o código', async () => {
    const { codigo } = await criarConvite(db, ana);
    expect(codigo).toMatch(/^\d{6}$/);
    const { casalId } = await aceitarConvite(db, beto, codigo);

    const casal = await db.doc(`casais/${casalId}`).get();
    expect(casal.get('membros')).toEqual(['ana', 'beto']);
    expect(casal.get('nomes')).toEqual({ ana: 'Ana', beto: 'Beto' });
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
    await expect(aceitarConvite(db, ana, codigo, t0)).rejects.toThrow('proprio-codigo');
    await expect(aceitarConvite(db, beto, codigo, t0 + VALIDADE_MS)).rejects.toThrow('codigo-invalido');
    await aceitarConvite(db, beto, codigo, t0 + VALIDADE_MS - 1);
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
      await expect(aceitarConvite(db, beto, '000000', t0)).rejects.toThrow('codigo-invalido');
    }
    const { codigo } = await criarConvite(db, ana, t0, () => '444444');
    await expect(aceitarConvite(db, beto, codigo, t0 + 1)).rejects.toThrow('muitas-tentativas');
    const depois = t0 + JANELA_ERROS_MS;
    await criarConvite(db, ana, depois, () => '555555');
    await aceitarConvite(db, beto, '555555', depois);
  });
});

describe('avisos', () => {
  it('manda só para o outro e apaga aparelho morto', async () => {
    await db.doc('casais/c').set({ membros: ['ana', 'beto'], nomes: { ana: 'Ana', beto: 'Beto' } });
    await db.doc('usuarios/ana/aparelhos/da-ana').set({ em: 1 });
    await db.doc('usuarios/beto/aparelhos/vivo').set({ em: 1 });
    await db.doc('usuarios/beto/aparelhos/morto').set({ em: 1 });

    let recebido: any;
    const n = await avisarOutro(db, async (m) => {
      recebido = m;
      return {
        successCount: 1,
        failureCount: 1,
        responses: m.fids.map((t) =>
          t === 'vivo'
            ? { success: true }
            : { success: false, error: { code: 'messaging/installation-id-not-registered' } },
        ),
      } as any;
    }, 'c', 'ana', { tipo: 'desenho' });

    expect(n).toBe(1);
    expect([...recebido.fids].sort()).toEqual(['morto', 'vivo']);
    expect(recebido.data).toEqual({ tipo: 'desenho', casalId: 'c', para: 'beto', deNome: 'Ana' });
    expect(recebido.android.priority).toBe('high');
    const restantes = await db.collection('usuarios/beto/aparelhos').get();
    expect(restantes.docs.map((d) => d.id)).toEqual(['vivo']);
  });
});
