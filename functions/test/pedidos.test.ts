import { Filter } from 'firebase-admin/firestore';
import type { CallableRequest } from 'firebase-functions/v2/https';
import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import type { Aviso } from '../src/comum/avisos.js';
import type { Avisar } from '../src/filhote/filhote.js';
import * as chamaveis from '../src/pedidos/index.js';
import {
  apagarPedido,
  comprarVale,
  confirmarPedido,
  criarPedido,
  cumprirVale,
  fazerPedido,
  type Tamanho,
  usarVale,
} from '../src/pedidos/pedidos.js';
import { ana, banco, beto, caio } from './banco.js';

const { db, limpar, fechar, casal } = banco('pedidos');
beforeEach(limpar);
afterAll(fechar);

let avisos: [string, Aviso][] = [];
const avisar: Avisar = async (_casal, autor, montar) => {
  avisos.push([autor, montar(autor === 'ana' ? 'Ana' : 'Beto')]);
};
beforeEach(() => {
  avisos = [];
});

const colecao = async (nome: string) => (await db.collection(`casais/c/${nome}`).get()).docs;
const ossinhos = async () => (await db.doc('casais/c').get()).get('ossinhos');

describe('pedidos', () => {
  const pedir = async (tamanho: Tamanho = 'medio') => {
    await casal();
    await criarPedido(db, ana, 'p', 'Buscar o bolo', tamanho, avisar);
    return (await colecao('pedidos'))[0]!;
  };

  it('paga quem fez uma vez só, depois de confirmado', async () => {
    const p = await pedir();
    expect(p.data()).toMatchObject({
      de: 'ana',
      para: 'beto',
      titulo: 'Buscar o bolo',
      ossinhos: 10,
      estado: 'aberto',
      feitoEm: null,
      confirmadoEm: null,
    });

    await expect(confirmarPedido(db, ana, p.id, true, avisar)).rejects.toThrow('ja-foi');
    await expect(fazerPedido(db, ana, p.id, avisar)).rejects.toThrow('nao-e-seu');
    await expect(fazerPedido(db, caio, p.id, avisar)).rejects.toThrow('sem-casal');
    await fazerPedido(db, beto, p.id, avisar);
    await expect(fazerPedido(db, beto, p.id, avisar)).rejects.toThrow('ja-foi');
    await expect(confirmarPedido(db, beto, p.id, true, avisar)).rejects.toThrow('nao-e-seu');
    expect(await ossinhos()).toEqual({ ana: 0, beto: 0 });

    const duas = await Promise.allSettled([
      confirmarPedido(db, ana, p.id, true, avisar),
      confirmarPedido(db, ana, p.id, true, avisar),
    ]);
    expect(duas.map((r) => r.status).sort()).toEqual(['fulfilled', 'rejected']);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 10 });
    expect((await p.ref.get()).get('estado')).toBe('confirmado');
    expect((await p.ref.get()).get('confirmadoEm')).not.toBeNull();

    expect(avisos.map(([autor, a]) => [autor, 'titulo' in a && a.titulo])).toEqual([
      ['ana', 'Ana pediu uma coisa'],
      ['beto', 'Beto fez! Confira'],
      ['ana', 'Você ganhou 10 ossinhos'],
    ]);
  });

  it('o pequeno paga no “Fiz!”, uma vez só, e avisa quem pediu', async () => {
    const p = await pedir('pequeno');
    const duas = await Promise.allSettled([fazerPedido(db, beto, p.id, avisar), fazerPedido(db, beto, p.id, avisar)]);
    expect(duas.map((r) => r.status).sort()).toEqual(['fulfilled', 'rejected']);
    await expect(fazerPedido(db, beto, p.id, avisar)).rejects.toThrow('ja-foi');
    await expect(confirmarPedido(db, ana, p.id, true, avisar)).rejects.toThrow('ja-foi');
    expect(await ossinhos()).toEqual({ ana: 0, beto: 5 });
    const depois = await p.ref.get();
    expect(depois.get('estado')).toBe('confirmado');
    expect(depois.get('feitoEm')).not.toBeNull();
    expect(depois.get('confirmadoEm')).not.toBeNull();
    expect(avisos.slice(1)).toEqual([['beto', { tipo: 'pedido', id: p.id, titulo: 'Beto fez!', texto: 'Buscar o bolo', tela: 'pedidos' }]]);
  });

  it('o grande continua esperando quem pediu', async () => {
    const p = await pedir('grande');
    await fazerPedido(db, beto, p.id, avisar);
    expect((await p.ref.get()).get('estado')).toBe('feito');
    expect(await ossinhos()).toEqual({ ana: 0, beto: 0 });
  });

  it('o pequeno que já esperava confirmação segue pelo caminho de antes', async () => {
    const p = await pedir('pequeno');
    await p.ref.update({ estado: 'feito', feitoEm: new Date() });
    await expect(fazerPedido(db, beto, p.id, avisar)).rejects.toThrow('ja-foi');
    await confirmarPedido(db, ana, p.id, false, avisar);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 0 });
    // Voltou para o Beto, e daqui em diante vale a regra nova.
    await fazerPedido(db, beto, p.id, avisar);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 5 });

    await p.ref.update({ estado: 'feito' });
    await confirmarPedido(db, ana, p.id, true, avisar);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 10 });
  });

  it('a chamada repetida com o mesmo id não pede nem avisa de novo', async () => {
    const p = await pedir();
    await fazerPedido(db, beto, p.id, avisar);
    await criarPedido(db, ana, 'p', 'Buscar o bolo', 'medio', avisar);
    expect(await colecao('pedidos')).toHaveLength(1);
    expect((await p.ref.get()).get('estado')).toBe('feito');
    expect(avisos).toHaveLength(2);
    await expect(criarPedido(db, beto, 'p', 'Outro', 'medio', avisar)).rejects.toThrow('ja-foi');
  });

  it('devolve o pedido sem pagar', async () => {
    const p = await pedir();
    await fazerPedido(db, beto, p.id, avisar);
    await confirmarPedido(db, ana, p.id, false, avisar);
    const depois = await p.ref.get();
    expect(depois.get('estado')).toBe('aberto');
    expect(depois.get('feitoEm')).not.toBeNull();
    expect(await ossinhos()).toEqual({ ana: 0, beto: 0 });
    expect(avisos.at(-1)![1]).toEqual({ tipo: 'pedido', id: p.id, titulo: 'Ana disse: ainda não', texto: 'Buscar o bolo', tela: 'pedidos' });
  });

  it('só quem pediu apaga, e só enquanto está aberto', async () => {
    const p = await pedir();
    await expect(apagarPedido(db, beto, p.id, avisar)).rejects.toThrow('nao-e-seu');
    await fazerPedido(db, beto, p.id, avisar);
    await expect(apagarPedido(db, ana, p.id, avisar)).rejects.toThrow('ja-foi');
    await confirmarPedido(db, ana, p.id, false, avisar);
    await apagarPedido(db, ana, p.id, avisar);
    expect(await colecao('pedidos')).toHaveLength(0);
    // Beto não vê aviso nenhum, mas o pedido sai da notificação presa dele.
    expect(avisos.at(-1)).toEqual(['ana', { tipo: 'retrato' }]);
    await expect(apagarPedido(db, ana, p.id, avisar)).rejects.toThrow('nao-tem');
  });

  it('não vira erro quando o push falha', async () => {
    await casal();
    await criarPedido(db, ana, 'p', 'Oi', 'pequeno', async () => Promise.reject(new Error('sem rede')));
    expect(await colecao('pedidos')).toHaveLength(1);
  });
});

describe('vales', () => {
  /** A consulta que o app faz para não perder um vale pendente atrás de cem mais novos. */
  const pendentes = async () => {
    const semFim = Filter.or(Filter.where('usadoEm', '==', null), Filter.where('cumpridoEm', '==', null));
    return (await db.collection('casais/c/guardados').where(semFim).get()).size;
  };
  const oferecer = async (tem: number) => {
    await casal({ ossinhos: { ana: tem, beto: 0 } });
    await db.doc('casais/c/vales/massagem').set({ titulo: 'Massagem', preco: 30, de: 'beto', em: new Date() });
  };

  it('cobra uma vez, guarda e deixa usar', async () => {
    await oferecer(70);
    await expect(comprarVale(db, beto, 'massagem', avisar)).rejects.toThrow('nao-e-seu');
    await expect(comprarVale(db, ana, 'outro', avisar)).rejects.toThrow('nao-tem');

    const duas = await Promise.allSettled([
      comprarVale(db, ana, 'massagem', avisar),
      comprarVale(db, ana, 'massagem', avisar),
    ]);
    expect(duas.map((r) => r.status).sort()).toEqual(['fulfilled', 'rejected']);
    expect(await ossinhos()).toEqual({ ana: 40, beto: 0 });
    const [g] = await colecao('guardados');
    expect(g!.data()).toMatchObject({ titulo: 'Massagem', preco: 30, de: 'beto', para: 'ana', usadoEm: null });

    await expect(usarVale(db, beto, g!.id, avisar)).rejects.toThrow('nao-e-seu');
    await usarVale(db, ana, g!.id, avisar);
    await expect(usarVale(db, ana, g!.id, avisar)).rejects.toThrow('ja-foi');
    expect((await g!.ref.get()).get('usadoEm')).not.toBeNull();
    expect(avisos.at(-1)).toEqual(['ana', { tipo: 'vale', id: g!.id, titulo: 'Ana quer usar um vale', texto: 'Massagem', tela: 'pedidos' }]);

    // Usado o primeiro, dá para comprar outro.
    await comprarVale(db, ana, 'massagem', avisar);
    expect(await ossinhos()).toEqual({ ana: 10, beto: 0 });
    expect(await colecao('guardados')).toHaveLength(2);
  });

  it('o vale usado espera quem ofereceu cumprir', async () => {
    await oferecer(30);
    await comprarVale(db, ana, 'massagem', avisar);
    const [g] = await colecao('guardados');
    await expect(cumprirVale(db, beto, g!.id, avisar)).rejects.toThrow('ja-foi');
    expect(await pendentes()).toBe(1);

    await usarVale(db, ana, g!.id, avisar);
    expect(await pendentes()).toBe(1);
    await expect(cumprirVale(db, ana, g!.id, avisar)).rejects.toThrow('nao-e-seu');
    await cumprirVale(db, beto, g!.id, avisar);
    await expect(cumprirVale(db, beto, g!.id, avisar)).rejects.toThrow('ja-foi');
    expect(await pendentes()).toBe(0);
    expect(avisos.at(-1)).toEqual(['beto', { tipo: 'vale', id: g!.id, titulo: 'Beto cumpriu um vale', texto: 'Massagem', tela: 'pedidos' }]);
  });

  it('vale usado antes de existir o cumprir não é cobrado', async () => {
    await casal();
    await db.doc('casais/c/guardados/velho').set({ vale: 'x', titulo: 'Filme', preco: 5, de: 'beto', para: 'ana', em: new Date(), usadoEm: new Date() });
    await expect(cumprirVale(db, beto, 'velho', avisar)).rejects.toThrow('ja-foi');
    expect(await pendentes()).toBe(0);
  });

  it('não vende sem ossinhos', async () => {
    await oferecer(29);
    await expect(comprarVale(db, ana, 'massagem', avisar)).rejects.toThrow('sem-ossinhos');
    expect(await ossinhos()).toEqual({ ana: 29, beto: 0 });
    expect(await colecao('guardados')).toHaveLength(0);
    expect(avisos).toEqual([]);
  });
});

describe('entrada', () => {
  it('recusa o que vem malformado', async () => {
    const casos: [keyof typeof chamaveis, unknown][] = [
      ['criarPedido', { titulo: 'Oi', tamanho: 'medio' }],
      ['criarPedido', { id: 'p', titulo: '  ', tamanho: 'medio' }],
      ['criarPedido', { id: 'p', titulo: 'a'.repeat(61), tamanho: 'medio' }],
      ['criarPedido', { id: 'p', titulo: 'Oi', tamanho: 'enorme' }],
      ['criarPedido', { id: 'p', titulo: 'Oi', tamanho: 'toString' }],
      ['fazerPedido', { pedido: 'a/b' }],
      ['confirmarPedido', { pedido: 'x' }],
      ['apagarPedido', {}],
      ['comprarVale', { vale: 1 }],
      ['usarVale', {}],
      ['cumprirVale', {}],
    ];
    for (const [nome, data] of casos) {
      const req = { data, auth: { uid: 'ana', token: { name: 'Ana' } } } as unknown as CallableRequest;
      await expect(chamaveis[nome].run(req), nome).rejects.toMatchObject({ code: 'invalid-argument' });
    }
  });
});
