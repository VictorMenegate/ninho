import type { FidMulticastMessage } from 'firebase-admin/messaging';
import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import { avisarOutro, type Enviar } from '../src/comum/avisos.js';
import { banco } from './banco.js';

const { db, limpar, fechar, casal } = banco('avisos');
beforeEach(limpar);
afterAll(fechar);

let enviadas: FidMulticastMessage[] = [];
const enviar: Enviar = async (m) => {
  enviadas.push(m);
  const responses = m.fids.map((t) =>
    t === 'morto'
      ? { success: false, error: { code: 'messaging/installation-id-not-registered' } }
      : { success: true },
  );
  const successCount = responses.filter((r) => r.success).length;
  return { responses, successCount, failureCount: responses.length - successCount } as any;
};

async function comAparelhos() {
  enviadas = [];
  await casal();
  await db.doc('usuarios/ana/aparelhos/da-ana').set({ em: 1 });
  await db.doc('usuarios/beto/aparelhos/vivo').set({ em: 1 });
  await db.doc('usuarios/beto/aparelhos/morto').set({ em: 1 });
}

describe('avisos', () => {
  it('manda só para o outro e apaga aparelho morto', async () => {
    await comAparelhos();
    const n = await avisarOutro(db, enviar, 'c', 'ana', (nome) => ({ tipo: 'pedido', id: 'p', titulo: `${nome} pediu`, texto: 'Bolo', tela: 'pedidos' }));

    expect(n).toBe(1);
    expect(enviadas).toHaveLength(1);
    const [m] = enviadas;
    expect([...m!.fids].sort()).toEqual(['morto', 'vivo']);
    expect(m!.data).toEqual({ tipo: 'pedido', id: 'p', titulo: 'Ana pediu', texto: 'Bolo', tela: 'pedidos', casalId: 'c', para: 'beto', deNome: 'Ana' });
    expect(m!.android).toEqual({ priority: 'high', ttl: 24 * 3_600_000 });
    const restantes = await db.collection('usuarios/beto/aparelhos').get();
    expect(restantes.docs.map((d) => d.id)).toEqual(['vivo']);
  });

  it('o calado não acorda o celular nem empilha, e sem autor vai para os dois', async () => {
    await comAparelhos();
    expect(await avisarOutro(db, enviar, 'c', null, () => ({ tipo: 'retrato' }))).toBe(2);
    expect(enviadas.map((m) => m.data!.para).sort()).toEqual(['ana', 'beto']);
    for (const m of enviadas) {
      expect(m.data).toEqual({ tipo: 'retrato', casalId: 'c', para: m.data!.para, deNome: '' });
      expect(m.android).toMatchObject({ priority: 'normal', collapseKey: 'retrato' });
    }
  });

  it('o humor vence quando o dia vira para o casal', async () => {
    await comAparelhos();
    const onzeDaNoite = Date.parse('2026-12-24T02:00:00Z');
    await avisarOutro(db, enviar, 'c', 'ana', () => ({ tipo: 'humor', titulo: 'x', tela: 'humor' }), onzeDaNoite);
    expect(enviadas[0]!.android).toEqual({ priority: 'high', ttl: 3_600_000 });
  });

  it('sem o que dizer não manda nada', async () => {
    await comAparelhos();
    expect(await avisarOutro(db, enviar, 'c', 'ana', () => null)).toBe(0);
    expect(enviadas).toEqual([]);
  });
});
