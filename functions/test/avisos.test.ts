import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import { avisarOutro } from '../src/comum/avisos.js';
import { banco } from './banco.js';

const { db, limpar, fechar, casal } = banco('avisos');
beforeEach(limpar);
afterAll(fechar);

describe('avisos', () => {
  it('manda só para o outro e apaga aparelho morto', async () => {
    await casal();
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
    }, 'c', 'ana', (nome) => ({ tipo: 'humor', titulo: `${nome} está feliz`, tela: 'humor' }));

    expect(n).toBe(1);
    expect([...recebido.fids].sort()).toEqual(['morto', 'vivo']);
    expect(recebido.data).toEqual({
      tipo: 'humor', titulo: 'Ana está feliz', tela: 'humor', casalId: 'c', para: 'beto', deNome: 'Ana',
    });
    expect(recebido.android.priority).toBe('high');
    const restantes = await db.collection('usuarios/beto/aparelhos').get();
    expect(restantes.docs.map((d) => d.id)).toEqual(['vivo']);
  });
});
