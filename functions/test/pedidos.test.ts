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
  pararRepeticao,
  type Repete,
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

describe('pedido que se repete', () => {
  // 28/12/2026 é uma segunda. As horas são as do casal, três atrás das do servidor.
  const em = (dia: string, hora = '12:00') => Date.parse(`${dia}T${hora}:00-03:00`);
  const segunda = em('2026-12-28');
  const pedir = async (tamanho: Tamanho, repete: Repete, agora = segunda) => {
    await casal();
    await criarPedido(db, ana, 'p', 'Molhar as plantas', tamanho, avisar, repete, agora);
  };
  const lista = async () => (await colecao('pedidos')).sort((a, b) => (a.get('valeDe') < b.get('valeDe') ? -1 : 1));
  const abertos = async () => (await lista()).filter((p) => p.get('estado') === 'aberto');
  const dias = async () => (await lista()).map((p) => [p.get('estado'), p.get('valeDe')]);

  it('feito, o de todo dia volta amanhã para os mesmos dois, e antes disso ninguém o faz', async () => {
    await pedir('pequeno', 'dia');
    expect(await dias()).toEqual([['aberto', '2026-12-28']]);
    expect(avisos.at(-1)![1]).toMatchObject({ titulo: 'Ana pediu uma coisa', texto: 'Molhar as plantas, todo dia' });

    await fazerPedido(db, beto, 'p', avisar, segunda);
    expect(await dias()).toEqual([['confirmado', '2026-12-28'], ['aberto', '2026-12-29']]);
    const [amanha] = await abertos();
    expect(amanha!.data()).toMatchObject({
      de: 'ana',
      para: 'beto',
      titulo: 'Molhar as plantas',
      ossinhos: 5,
      repete: 'dia',
      feitoEm: null,
      confirmadoEm: null,
    });

    await expect(fazerPedido(db, beto, amanha!.id, avisar, em('2026-12-28', '23:59'))).rejects.toThrow('ainda-nao');
    expect(await ossinhos()).toEqual({ ana: 0, beto: 5 });
    await fazerPedido(db, beto, amanha!.id, avisar, em('2026-12-29', '00:00'));
    expect(await ossinhos()).toEqual({ ana: 0, beto: 10 });
    expect((await dias()).at(-1)).toEqual(['aberto', '2026-12-30']);
  });

  it('o dia é o do casal, e não o do servidor', async () => {
    // Já é dia 29 em Londres.
    const deNoite = em('2026-12-28', '22:30');
    await pedir('pequeno', 'dia', deNoite);
    await fazerPedido(db, beto, 'p', avisar, deNoite);
    expect(await dias()).toEqual([['confirmado', '2026-12-28'], ['aberto', '2026-12-29']]);
  });

  it('quem se atrasou não deve os dias que passaram', async () => {
    await pedir('pequeno', 'dia');
    await fazerPedido(db, beto, 'p', avisar, em('2026-12-31'));
    expect(await dias()).toEqual([['confirmado', '2026-12-28'], ['aberto', '2027-01-01']]);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 5 });
  });

  it('o de toda semana continua no mesmo dia da semana', async () => {
    await pedir('pequeno', 'semana');
    expect(avisos.at(-1)![1]).toMatchObject({ texto: 'Molhar as plantas, toda semana' });
    await fazerPedido(db, beto, 'p', avisar, segunda);
    expect((await dias()).at(-1)).toEqual(['aberto', '2027-01-04']);
    // Na quarta, a próxima segunda. Duas segundas depois, a que ainda vem.
    await fazerPedido(db, beto, (await abertos())[0]!.id, avisar, em('2027-01-06'));
    expect((await dias()).at(-1)).toEqual(['aberto', '2027-01-11']);
    await fazerPedido(db, beto, (await abertos())[0]!.id, avisar, em('2027-01-25'));
    expect((await dias()).at(-1)).toEqual(['aberto', '2027-02-01']);
  });

  it('o que alguém confere só volta depois de conferido, contando do dia em que foi feito', async () => {
    await pedir('medio', 'dia');
    await fazerPedido(db, beto, 'p', avisar, segunda);
    await confirmarPedido(db, ana, 'p', false, avisar);
    expect(await dias()).toEqual([['aberto', '2026-12-28']]);
    await fazerPedido(db, beto, 'p', avisar, em('2026-12-29'));
    expect(await colecao('pedidos')).toHaveLength(1);

    // Conferido dias depois, o de amanhã já pode ser feito.
    await confirmarPedido(db, ana, 'p', true, avisar);
    expect(await dias()).toEqual([['confirmado', '2026-12-28'], ['aberto', '2026-12-30']]);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 10 });
  });

  it('a chamada dupla não paga nem cria dois', async () => {
    await pedir('pequeno', 'dia');
    const fez = await Promise.allSettled([1, 2].map(() => fazerPedido(db, beto, 'p', avisar, segunda)));
    expect(fez.map((r) => r.status).sort()).toEqual(['fulfilled', 'rejected']);
    expect(await dias()).toEqual([['confirmado', '2026-12-28'], ['aberto', '2026-12-29']]);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 5 });

    await criarPedido(db, ana, 'g', 'Lavar o carro', 'grande', avisar, 'semana', segunda);
    await fazerPedido(db, beto, 'g', avisar, segunda);
    const conferiu = await Promise.allSettled([1, 2].map(() => confirmarPedido(db, ana, 'g', true, avisar)));
    expect(conferiu.map((r) => r.status).sort()).toEqual(['fulfilled', 'rejected']);
    expect((await abertos()).map((p) => p.get('titulo')).sort()).toEqual(['Lavar o carro', 'Molhar as plantas']);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 25 });
  });

  it('qualquer um dos dois para: o de agora fica, sem próximo', async () => {
    await pedir('pequeno', 'dia');
    await expect(pararRepeticao(db, caio, 'p', avisar, segunda)).rejects.toThrow('sem-casal');
    await pararRepeticao(db, beto, 'p', avisar, segunda);
    expect(avisos.at(-1)).toEqual(['beto', { tipo: 'retrato' }]);
    await expect(pararRepeticao(db, ana, 'p', avisar, segunda)).rejects.toThrow('ja-foi');
    await fazerPedido(db, beto, 'p', avisar, segunda);
    expect(await dias()).toEqual([['confirmado', '2026-12-28']]);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 5 });
  });

  it('parado antes do dia, o próximo some; parado enquanto alguém confere, não vem outro', async () => {
    await pedir('medio', 'dia');
    await fazerPedido(db, beto, 'p', avisar, segunda);
    await pararRepeticao(db, ana, 'p', avisar, segunda);
    await confirmarPedido(db, ana, 'p', true, avisar);
    expect(await dias()).toEqual([['confirmado', '2026-12-28']]);

    await criarPedido(db, ana, 'q', 'Pão', 'pequeno', avisar, 'dia', segunda);
    await fazerPedido(db, beto, 'q', avisar, segunda);
    const [amanha] = await abertos();
    await expect(pararRepeticao(db, beto, 'q', avisar, segunda)).rejects.toThrow('ja-foi');
    await pararRepeticao(db, beto, amanha!.id, avisar, segunda);
    expect(await abertos()).toHaveLength(0);
    await expect(pararRepeticao(db, beto, amanha!.id, avisar, segunda)).rejects.toThrow('nao-tem');
  });

  it('desistir de um que se repete encerra os dois', async () => {
    await pedir('pequeno', 'dia');
    await apagarPedido(db, ana, 'p', avisar);
    expect(await colecao('pedidos')).toHaveLength(0);
  });

  it('o pedido de antes desta versão é feito e pago como sempre', async () => {
    await casal();
    await db.doc('casais/c/pedidos/velho').set({
      de: 'ana', para: 'beto', titulo: 'Bolo', ossinhos: 5, estado: 'aberto', em: new Date(), feitoEm: null, confirmadoEm: null,
    });
    await expect(pararRepeticao(db, beto, 'velho', avisar)).rejects.toThrow('ja-foi');
    await fazerPedido(db, beto, 'velho', avisar);
    expect(await colecao('pedidos')).toHaveLength(1);
    expect(await ossinhos()).toEqual({ ana: 0, beto: 5 });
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
      ['criarPedido', { id: 'p', titulo: 'Oi', tamanho: 'medio', repete: 'mes' }],
      ['criarPedido', { id: 'p', titulo: 'Oi', tamanho: 'medio', repete: 'toString' }],
      ['pararRepeticao', {}],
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
