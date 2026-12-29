import { FieldValue } from 'firebase-admin/firestore';
import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import type { Aviso } from '../src/comum/avisos.ts';
import { Invalido } from '../src/comum/erros.ts';
import { ITENS, TRUQUES, novoFilhote, type Filhote } from '../src/filhote/contrato.ts';
import { batizar, comprar, cuidar, filhotes, morarEm, vestir, type Cuidado } from '../src/filhote/filhote.ts';
import * as chamaveis from '../src/filhote/index.ts';
import { acertarWidget } from '../src/filhote/retrato.ts';
import { acharTesouro } from '../src/filhote/tesouro.ts';
import { ana, banco, beto, caio } from './banco.ts';

const { db, limpar, fechar, casal } = banco('filhote');
beforeEach(limpar);
afterAll(fechar);

const T0 = Date.parse('2026-03-10T15:00:00Z');
const MIN = 60_000;
const HORA = 60 * MIN;
const item = (id: string) => ITENS.find((i) => i.id === id)!;
const truque = (id: string) => TRUQUES.find((t) => t.id === id)!;
const carinho: Cuidado = { acao: 'carinho' };
const banho: Cuidado = { acao: 'banho' };

let avisos: { autor: string; aviso: Aviso }[] = [];
const avisar = async (_: string, autor: string, montar: (n: string) => Aviso) => {
  avisos.push({ autor, aviso: montar('Ana') });
};

async function preparar(filhote: Record<string, unknown> = {}, doCasal: Record<string, unknown> = {}) {
  avisos = [];
  await casal(doCasal);
  await db.doc('casais/c/filhote/atual').set({ ...novoFilhote(T0), ...filhote });
}
/** Como o servidor de antes gravava, sem o nível no documento. */
async function deAntes(xp: number) {
  const { nivel: _, pontos: __, ...f } = novoFilhote(T0);
  await preparar();
  await db.doc('casais/c/filhote/atual').set({ ...f, xp });
}
const ler = async () => (await db.doc('casais/c/filhote/atual').get()).data()!;
const oCasal = async () => (await db.doc('casais/c').get()).data()!;

describe('cuidar', () => {
  it('desconta o tempo de todas as necessidades e soma o efeito', async () => {
    await preparar();
    const r = await cuidar(db, ana, carinho, avisar, T0 + 6 * HORA);
    expect(r).toEqual({ xp: 2, ossinhos: 0, subiu: false, aprendeu: false, nivel: 1, premio: 0, ganhou: [] });

    const f = await ler();
    expect(f.necessidades.barriga.valor).toBeCloseTo(60 - 20);
    expect(f.necessidades.energia.valor).toBeCloseTo(90 - 15);
    expect(f.necessidades.carinho.valor).toBeCloseTo(55 - 100 / 6 + 12);
    expect(f.necessidades.banho.valor).toBeCloseTo(80 - 6.25);
    expect(f.necessidades.barriga.em).toBe(T0 + 6 * HORA);
    expect(f.ultimas).toEqual({ carinho: T0 + 6 * HORA });
    expect(f.ultimo).toEqual({ uid: 'ana', acao: 'carinho', em: T0 + 6 * HORA });
    expect(avisos).toEqual([]);
  });

  it('fica entre 0 e 100 e soma o efeito depois de parar no zero', async () => {
    await preparar();
    await cuidar(db, ana, banho, avisar, T0 + 500 * HORA);
    const { necessidades: n } = await ler();
    expect(n.banho.valor).toBe(100);
    expect(n.energia.valor).toBe(0);
    expect(n.barriga.valor).toBe(0);
  });

  it('não sobe a necessidade quando o relógio volta', async () => {
    await preparar();
    await cuidar(db, ana, carinho, avisar, T0 - HORA);
    expect((await ler()).necessidades.barriga.valor).toBe(60);
  });

  it('respeita a espera de cada ação, para os dois', async () => {
    await preparar();
    await cuidar(db, ana, banho, avisar, T0);
    await expect(cuidar(db, beto, banho, avisar, T0 + 60 * MIN - 1)).rejects.toThrow('muito-cedo');
    await cuidar(db, beto, carinho, avisar, T0 + 1);
    await cuidar(db, beto, banho, avisar, T0 + 60 * MIN);
    expect((await oCasal()).ossinhos).toEqual({ ana: 1, beto: 1 });
  });

  it('dois cuidados juntos pagam os ossinhos uma vez só', async () => {
    await preparar();
    const r = await Promise.allSettled([cuidar(db, ana, banho, avisar, T0), cuidar(db, beto, banho, avisar, T0)]);
    expect(r.filter((x) => x.status === 'fulfilled')).toHaveLength(1);
    const o = (await oCasal()).ossinhos;
    expect(o.ana + o.beto).toBe(1);
    expect((await ler()).xp).toBe(10);
  });

  it('cuidados diferentes ao mesmo tempo não se atropelam', async () => {
    await preparar();
    await Promise.all([cuidar(db, ana, banho, avisar, T0), cuidar(db, beto, { acao: 'bolinha' }, avisar, T0)]);
    expect((await ler()).xp).toBe(16);
    expect((await oCasal()).ossinhos).toEqual({ ana: 1, beto: 1 });
  });

  it('come da mochila até acabar, e a ração não acaba', async () => {
    await preparar({ mochila: { biscoito: 1 } });
    const biscoito: Cuidado = { acao: 'comer', comida: item('biscoito') };
    await cuidar(db, ana, biscoito, avisar, T0);
    let f = await ler();
    expect(f.necessidades.barriga.valor).toBe(75);
    expect(f.necessidades.carinho.valor).toBe(70);
    expect(f.mochila).toEqual({});
    await expect(cuidar(db, ana, biscoito, avisar, T0)).rejects.toThrow('sem-comida');

    await cuidar(db, ana, { acao: 'comer', comida: item('racao') }, avisar, T0);
    await cuidar(db, ana, { acao: 'comer', comida: item('racao') }, avisar, T0 + 3 * HORA);
    f = await ler();
    expect(f.necessidades.barriga.valor).toBe(100);
    expect(f.mochila).toEqual({});
  });

  it('de barriga cheia não come, não gasta a comida e não ganha experiência', async () => {
    await preparar({ mochila: { bolo: 1 }, necessidades: { ...novoFilhote(T0).necessidades, barriga: { valor: 95, em: T0 } } });
    for (const id of ['racao', 'bolo']) {
      await expect(cuidar(db, ana, { acao: 'comer', comida: item(id) }, avisar, T0)).rejects.toThrow('cheio');
    }
    expect(await ler()).toMatchObject({ xp: 0, mochila: { bolo: 1 } });
    await cuidar(db, ana, { acao: 'comer', comida: item('racao') }, avisar, T0 + MIN);
  });

  it('a última comida não é comida duas vezes', async () => {
    await preparar({ mochila: { bolo: 1 } });
    const bolo: Cuidado = { acao: 'comer', comida: item('bolo') };
    const r = await Promise.allSettled([cuidar(db, ana, bolo, avisar, T0), cuidar(db, beto, bolo, avisar, T0)]);
    expect(r.filter((x) => x.status === 'fulfilled')).toHaveLength(1);
  });

  it('só treina truque do nível, e avisa uma vez quando aprende', async () => {
    await preparar({ truques: { sentar: 4 } });
    await expect(cuidar(db, ana, { acao: 'truque', truque: truque('deitar') }, avisar, T0)).rejects.toThrow('nivel-baixo');

    const sentar: Cuidado = { acao: 'truque', truque: truque('sentar') };
    expect((await cuidar(db, ana, sentar, avisar, T0)).aprendeu).toBe(true);
    expect((await cuidar(db, ana, sentar, avisar, T0 + MIN)).aprendeu).toBe(false);
    expect((await ler()).truques).toEqual({ sentar: 6 });
    // O que ele já sabe se mostra quando quiserem, sem espera.
    expect((await cuidar(db, ana, sentar, avisar, T0 + MIN + 1)).aprendeu).toBe(false);
    await cuidar(db, ana, { acao: 'truque', truque: truque('pata') }, avisar, T0 + MIN + 1);
    await cuidar(db, ana, { acao: 'truque', truque: truque('pata') }, avisar, T0 + MIN + 2);
    expect(avisos).toEqual([
      { autor: 'ana', aviso: { tipo: 'filhote', titulo: 'Golden aprendeu um truque', texto: 'Senta', tela: 'casa' } },
    ]);
  });

  it('avisa quando sobe de nível, e o push que falha não desfaz nada', async () => {
    await preparar({ pontos: 39 });
    expect((await cuidar(db, ana, carinho, avisar, T0)).subiu).toBe(true);
    expect(avisos[0]!.aviso).toEqual({
      tipo: 'filhote', titulo: 'Golden subiu de nível', texto: 'Nível 2: 3 ossinhos para cada', tela: 'casa',
    });

    await db.doc('casais/c/filhote/atual').update({ pontos: 59 });
    const quebrado = async () => Promise.reject(new Error('sem rede'));
    expect((await cuidar(db, ana, carinho, quebrado, T0 + MIN)).subiu).toBe(true);
    expect(await ler()).toMatchObject({ nivel: 3, pontos: 1 });
  });

  describe('o que rende por dia', () => {
    const bolinha: Cuidado = { acao: 'bolinha' };
    const DIA = 24 * HORA;

    it('cada brincadeira uma vez para cada um; depois ele brinca igual, sem ossinho', async () => {
      await preparar();
      expect(await cuidar(db, ana, bolinha, avisar, T0)).toMatchObject({ xp: 6, ossinhos: 1 });
      expect(await cuidar(db, ana, bolinha, avisar, T0 + 1)).toMatchObject({ xp: 0, ossinhos: 0 });
      expect((await ler()).necessidades.carinho.valor).toBeCloseTo(55 + 28);
      expect(await cuidar(db, ana, { acao: 'cabo' }, avisar, T0 + 2)).toMatchObject({ xp: 6, ossinhos: 1 });
      expect(await cuidar(db, beto, bolinha, avisar, T0 + 3)).toMatchObject({ xp: 6, ossinhos: 1 });
      expect((await oCasal()).ossinhos).toEqual({ ana: 2, beto: 1 });
      expect((await ler()).hoje).toEqual({ dia: '2026-03-10', feitos: { ana: { bolinha: 1, cabo: 1 }, beto: { bolinha: 1 } } });

      // 02h UTC do dia 11 ainda é dia 10 em São Paulo.
      expect((await cuidar(db, ana, bolinha, avisar, Date.parse('2026-03-11T02:00:00Z'))).ossinhos).toBe(0);
      expect((await cuidar(db, ana, bolinha, avisar, Date.parse('2026-03-11T04:00:00Z'))).ossinhos).toBe(1);
      expect((await ler()).hoje).toEqual({ dia: '2026-03-11', feitos: { ana: { bolinha: 1 } } });
    });

    it('a mesma brincadeira duas vezes ao mesmo tempo paga uma', async () => {
      await preparar();
      const r = await Promise.all([cuidar(db, ana, bolinha, avisar, T0), cuidar(db, ana, bolinha, avisar, T0)]);
      expect(r.map((x) => x.ossinhos).sort()).toEqual([0, 1]);
      expect((await oCasal()).ossinhos).toEqual({ ana: 1, beto: 0 });
    });

    it('carinho rende cinco vezes e comida três', async () => {
      await preparar();
      const vezes = async (c: Cuidado, quantas: number, passo: number) => {
        let xp = 0;
        for (let i = 0; i < quantas; i++) xp += (await cuidar(db, ana, c, avisar, T0 + i * passo)).xp;
        return xp;
      };
      expect(await vezes(carinho, 7, MIN)).toBe(5 * 2);
      await preparar({ mochila: { cenoura: 5 }, necessidades: { ...novoFilhote(T0).necessidades, barriga: { valor: 0, em: T0 } } });
      expect(await vezes({ acao: 'comer', comida: item('cenoura') }, 4, 1)).toBe(3 * 3);
      // A comida que não rende experiência ainda mata a fome.
      expect((await ler()).necessidades.barriga.valor).toBeCloseTo(80);
    });

    it('cinco treinos de truque novo por dia; o sexto é só brincadeira', async () => {
      await preparar({ nivel: 6, truques: { sentar: 5 } });
      const pular: Cuidado = { acao: 'truque', truque: truque('pular') };
      for (let i = 0; i < 5; i++) expect((await cuidar(db, ana, pular, avisar, T0 + i)).xp).toBe(4);
      expect(await cuidar(db, ana, pular, avisar, T0 + 5)).toMatchObject({ xp: 0, aprendeu: false });
      expect((await ler()).truques.pular).toBe(5);
      // Mostrar o que ele já sabe conta à parte.
      expect((await cuidar(db, ana, { acao: 'truque', truque: truque('sentar') }, avisar, T0 + MIN + 5)).xp).toBe(4);
      for (let i = 0; i < 2; i++) await cuidar(db, beto, pular, avisar, T0 + MIN + 6 + i);
      expect((await cuidar(db, ana, pular, avisar, T0 + DIA)).aprendeu).toBe(true);
      expect((await ler()).truques.pular).toBe(8);
    });
  });

  describe('níveis', () => {
    it('quem já jogava fica no nível em que estava, com o mesmo tanto da barra', async () => {
      await deAntes(157);
      const r = await cuidar(db, ana, carinho, avisar, T0);
      // Do 4 ao 5 são 100: 37 de 40 viram 92.
      expect(r).toMatchObject({ nivel: 4, subiu: false });
      expect(await ler()).toMatchObject({ xp: 159, nivel: 4, pontos: 94 });
    });

    it('cada nível custa mais que o anterior e paga os dois', async () => {
      await preparar({ nivel: 3, pontos: 78 });
      expect(await cuidar(db, ana, carinho, avisar, T0)).toMatchObject({ nivel: 4, subiu: true, premio: 3, ganhou: [] });
      expect((await oCasal()).ossinhos).toEqual({ ana: 3, beto: 3 });
      await db.doc('casais/c/filhote/atual').update({ pontos: 98 });
      expect(await cuidar(db, beto, carinho, avisar, T0 + MIN)).toMatchObject({ nivel: 5, subiu: true, premio: 10 });
      expect((await oCasal()).ossinhos).toEqual({ ana: 13, beto: 13 });
      expect(await ler()).toMatchObject({ nivel: 5, pontos: 0 });
    });

    it('o que é só do nível chega sozinho, uma vez', async () => {
      await preparar({ nivel: 9, pontos: 199 });
      expect(await cuidar(db, ana, carinho, avisar, T0)).toMatchObject({ nivel: 10, ganhou: ['sininho'] });
      expect((await cuidar(db, ana, carinho, avisar, T0 + MIN)).ganhou).toEqual([]);
      expect((await ler()).tem).toEqual(['sala', 'sininho']);
      await vestir(db, ana, 'pescoco', item('sininho'));
    });
  });

  describe('dias cuidados', () => {
    const cuidarEm = async (quando: string, quem = ana) => {
      await cuidar(db, quem, carinho, avisar, Date.parse(quando));
      return (await oCasal()).cuidados;
    };

    it('um por dia do casal, seja quem for, e dia pulado não zera', async () => {
      await preparar();
      expect(await cuidarEm('2026-03-10T15:00:00Z')).toEqual({ total: 1, ultimoDia: '2026-03-10' });
      expect(await cuidarEm('2026-03-10T18:00:00Z', beto)).toEqual({ total: 1, ultimoDia: '2026-03-10' });
      // 02h UTC do dia 11 ainda é dia 10 em São Paulo.
      expect(await cuidarEm('2026-03-11T02:00:00Z')).toEqual({ total: 1, ultimoDia: '2026-03-10' });
      expect(await cuidarEm('2026-03-11T04:00:00Z')).toEqual({ total: 2, ultimoDia: '2026-03-11' });
      expect(await cuidarEm('2026-03-20T15:00:00Z')).toEqual({ total: 3, ultimoDia: '2026-03-20' });
    });

    it('os dois cuidando juntos contam um dia só', async () => {
      await preparar();
      await Promise.all([ana, beto].map((p) => cuidar(db, p, { acao: p === ana ? 'carinho' : 'banho' }, avisar, T0)));
      expect((await oCasal()).cuidados).toEqual({ total: 1, ultimoDia: '2026-03-10' });
    });

    it('quem já usava começa com o recorde, ou com os dias que tinha', async () => {
      for (const [sequencia, total] of [
        [{ dias: 2, ultimoDia: '2026-03-09', recorde: 9 }, 10],
        [{ dias: 7, ultimoDia: '2026-03-01' }, 8],
      ] as const) {
        await preparar();
        // `cuidados` não existe no casal de antes.
        await db.doc('casais/c').update({ cuidados: FieldValue.delete(), sequencia });
        expect(await cuidarEm('2026-03-10T15:00:00Z')).toEqual({ total, ultimoDia: '2026-03-10' });
      }
    });

    it('o app de antes continua lendo a sequência', async () => {
      await preparar({}, { sequencia: { dias: 2, ultimoDia: '2026-03-09', recorde: 5 } });
      await cuidarEm('2026-03-10T15:00:00Z');
      expect((await oCasal()).sequencia).toEqual({ dias: 3, ultimoDia: '2026-03-10', recorde: 5 });
      await cuidarEm('2026-03-14T15:00:00Z');
      expect((await oCasal()).sequencia).toEqual({ dias: 1, ultimoDia: '2026-03-14', recorde: 5 });
    });
  });

  it('só quem tem casal cuida', async () => {
    await preparar();
    await expect(cuidar(db, caio, carinho, avisar, T0)).rejects.toThrow('sem-casal');
  });
});

describe('loja e casa', () => {
  it('compra comida quantas vezes der e roupa uma vez', async () => {
    await preparar({}, { ossinhos: { ana: 20, beto: 0 } });
    await comprar(db, ana, item('biscoito'));
    await comprar(db, ana, item('flor'));
    await expect(comprar(db, ana, item('flor'))).rejects.toThrow('ja-tem');
    await expect(comprar(db, ana, item('sala'))).rejects.toThrow('ja-tem');
    await expect(comprar(db, ana, item('racao'))).rejects.toThrow('ja-tem');
    await expect(comprar(db, ana, item('coroa'))).rejects.toThrow('sem-ossinhos');
    await expect(comprar(db, beto, item('cenoura'))).rejects.toThrow('sem-ossinhos');

    const f = await ler();
    expect(f.mochila).toEqual({ biscoito: 4 });
    expect(f.tem).toEqual(['sala', 'flor']);
    expect((await oCasal()).ossinhos).toEqual({ ana: 7, beto: 0 });
  });

  it('roupa de nível espera o nível, e a exclusiva não se compra', async () => {
    await preparar({ nivel: 2 }, { ossinhos: { ana: 100, beto: 0 } });
    await expect(comprar(db, ana, item('bone'))).rejects.toThrow('nivel-baixo');
    await db.doc('casais/c/filhote/atual').update({ nivel: 50 });
    await comprar(db, ana, item('bone'));
    await expect(comprar(db, ana, item('coroa-real'))).rejects.toThrow('nivel-baixo');
    expect((await oCasal()).ossinhos.ana).toBe(72);
  });

  it('o mesmo id não compra nem dá de comer duas vezes, e responde igual', async () => {
    await preparar({ pontos: 39 }, { ossinhos: { ana: 20, beto: 0 } });
    await comprar(db, ana, item('biscoito'), 'c1');
    await comprar(db, ana, item('biscoito'), 'c1');
    expect((await ler()).mochila).toEqual({ biscoito: 4 });
    expect((await oCasal()).ossinhos.ana).toBe(17);
    await comprar(db, ana, item('biscoito'), 'c2');
    expect((await ler()).mochila).toEqual({ biscoito: 5 });

    const primeira = await cuidar(db, ana, carinho, avisar, T0, 'd1');
    expect(primeira.subiu).toBe(true);
    expect(await cuidar(db, ana, carinho, avisar, T0 + 1, 'd1')).toEqual(primeira);
    expect(avisos).toHaveLength(1);
    await expect(cuidar(db, ana, carinho, avisar, T0 + 1, 'd2')).rejects.toThrow('muito-cedo');
  });

  it('guarda só os últimos ids', async () => {
    await preparar({}, { ossinhos: { ana: 100, beto: 0 } });
    for (let i = 0; i < 15; i++) await comprar(db, ana, item('cenoura'), `c${i}`);
    expect((await ler()).feitos).toHaveLength(12);
  });

  it('os dois comprando a mesma roupa juntos, só um paga', async () => {
    await preparar({}, { ossinhos: { ana: 10, beto: 10 } });
    const r = await Promise.allSettled([comprar(db, ana, item('flor')), comprar(db, beto, item('flor'))]);
    expect(r.filter((x) => x.status === 'fulfilled')).toHaveLength(1);
    const o = (await oCasal()).ossinhos;
    expect(o.ana + o.beto).toBe(10);
  });

  it('veste, tira e muda de cenário só com o que tem', async () => {
    await preparar({ tem: ['sala', 'flor', 'praia'] });
    await vestir(db, ana, 'cabeca', item('flor'));
    expect((await ler()).vestindo).toEqual({ cabeca: 'flor' });
    await expect(vestir(db, ana, 'rosto', item('flor'))).rejects.toThrow('lugar-errado');
    await expect(vestir(db, ana, 'cabeca', item('biscoito'))).rejects.toThrow('lugar-errado');
    await expect(vestir(db, ana, 'cabeca', item('coroa'))).rejects.toThrow('nao-tem');
    await vestir(db, beto, 'cabeca', null);
    expect((await ler()).vestindo).toEqual({});

    await morarEm(db, ana, 'praia');
    expect((await ler()).cenario).toBe('praia');
    await expect(morarEm(db, ana, 'neve')).rejects.toThrow('nao-tem');
  });

  it('batiza com nome aparado e recusa o que não é nome', async () => {
    await preparar();
    await batizar(db, ana, '  Pão de Mel ');
    expect((await ler()).nome).toBe('Pão de Mel');
    for (const ruim of ['', '   ', 'a'.repeat(21), 'Bo\nb', '123', '<b>']) {
      await expect(batizar(db, ana, ruim)).rejects.toThrow('nome-invalido');
    }
    await batizar(db, ana, 'a'.repeat(20));
  });
});

describe('o widget do outro', () => {
  const ref = db.doc('casais/c/filhote/atual');
  const estado = async () => (await ler()) as Filhote;
  /** Uma mudança como o gatilho a vê: a foto de antes, a de depois, e o que o banco tem quando sossega. */
  async function mudar(fazer: () => Promise<unknown>) {
    const antes = await estado();
    await fazer();
    return [antes, await estado()] as const;
  }

  it('se acerta calado quando a comida mata a fome, no nome de quem deu', async () => {
    await preparar();
    // Oito horas depois ele tem 33 de barriga: o que está gravado ainda diz 60.
    const agora = T0 + 8 * HORA;
    const [antes, depois] = await mudar(() => cuidar(db, beto, { acao: 'comer', comida: item('racao') }, avisar, agora));
    await acertarWidget(ref, antes, depois, avisar, 0, agora);
    expect(avisos).toEqual([{ autor: 'beto', aviso: { tipo: 'retrato' } }]);
  });

  it('se acerta quando o pedido do balão vira outro, mesmo sem ninguém melhorar de faixa', async () => {
    const baixas = { barriga: { valor: 5, em: T0 }, banho: { valor: 15, em: T0 } };
    await preparar({ necessidades: { ...novoFilhote(T0).necessidades, ...baixas }, mochila: { cenoura: 1 } });
    // A cenoura leva a barriga de 5 a 25: ele ainda está triste, só que agora quer banho.
    const [antes, depois] = await mudar(() => cuidar(db, ana, { acao: 'comer', comida: item('cenoura') }, avisar, T0));
    await acertarWidget(ref, antes, depois, avisar, 0, T0);
    expect(avisos).toEqual([{ autor: 'ana', aviso: { tipo: 'retrato' } }]);
  });

  it('para de chamar para o tesouro que alguém já cavou', async () => {
    await preparar();
    const [antes, depois] = await mudar(() => acharTesouro(db, ana, avisar, 'cavada', T0, () => 0));
    await acertarWidget(ref, antes, depois, avisar, 0, T0);
    expect(avisos).toEqual([{ autor: 'ana', aviso: { tipo: 'retrato' } }]);
  });

  it('não gasta aviso com o que ele não mostra', async () => {
    await preparar({ necessidades: { ...novoFilhote(T0).necessidades, carinho: { valor: 70, em: T0 } } }, { ossinhos: { ana: 9, beto: 0 } });
    for (const fazer of [() => cuidar(db, ana, carinho, avisar, T0), () => comprar(db, ana, item('cenoura'))]) {
      const [antes, depois] = await mudar(fazer);
      await acertarWidget(ref, antes, depois, avisar, 0, T0);
    }
    expect(avisos).toEqual([]);
  });

  it('fica sabendo da mudança uma vez, com ele antes e depois', async () => {
    await preparar({ tem: ['sala', 'flor'] }, { ossinhos: { ana: 9, beto: 0 } });
    const vistas: unknown[] = [];
    filhotes.on('mudou', (de, antes, depois) => vistas.push([de.path, antes.vestindo, depois.vestindo, depois.mochila.cenoura]));
    try {
      await vestir(db, ana, 'cabeca', item('flor'));
      // Repetida porque a resposta se perdeu, e recusada: nenhuma muda nada.
      for (let i = 0; i < 2; i++) await comprar(db, ana, item('cenoura'), 'a mesma');
      await expect(vestir(db, ana, 'rosto', item('oculos'))).rejects.toThrow('nao-tem');
    } finally {
      filhotes.removeAllListeners();
    }
    const com = { cabeca: 'flor' };
    expect(vistas).toEqual([[ref.path, {}, com, undefined], [ref.path, com, com, 1]]);
  });

  it('três roupas seguidas dão um aviso só, mesmo com uma compra no meio', async () => {
    await preparar({ tem: ['sala', 'flor', 'laco', 'oculos'] }, { ossinhos: { ana: 9, beto: 0 } });
    const mudancas = [
      await mudar(() => vestir(db, ana, 'cabeca', item('flor'))),
      await mudar(() => vestir(db, ana, 'cabeca', item('laco'))),
      await mudar(() => vestir(db, ana, 'rosto', item('oculos'))),
      await mudar(() => comprar(db, ana, item('cenoura'))),
    ];
    for (const [antes, depois] of mudancas) await acertarWidget(ref, antes, depois, avisar, 0);
    expect(avisos).toEqual([{ autor: 'ana', aviso: { tipo: 'retrato' } }]);
  });
});

it('recusa entrada malformada antes de tocar no banco', async () => {
  const casos: [keyof typeof chamaveis, Record<string, unknown>][] = [
    ['cuidar', {}],
    ['cuidar', { acao: 'voar' }],
    ['cuidar', { acao: 'toString' }],
    ['cuidar', { acao: 'comer' }],
    ['cuidar', { acao: 'tesouro', id: 'a' }],
    ['acharTesouro', {}],
    ['cuidar', { acao: 'comer', item: 'flor' }],
    ['cuidar', { acao: 'truque', item: 'voar' }],
    ['comprar', { item: 7 }],
    ['vestir', { lugar: 'pata', item: null }],
    ['vestir', { lugar: 'cabeca', item: 'nada' }],
    ['morarEm', { cenario: 'flor' }],
    ['morarEm', { lugar: 'praia' }],
    ['juntar', { id: 'a', peca: 'castelo', quanto: 1 }],
    ['juntar', { id: 'a', peca: 'casinha', quanto: 0 }],
    ['juntar', { id: 'a', peca: 'casinha', quanto: 1.5 }],
    ['juntar', { id: 'a', peca: 'casinha', quanto: '3' }],
    ['juntar', { peca: 'casinha', quanto: 1 }],
    ['batizar', { nome: 3 }],
  ];
  for (const [nome, data] of casos) {
    await expect((async () => chamaveis[nome].acao(ana, data))(), `${nome} ${JSON.stringify(data)}`).rejects.toThrow(Invalido);
  }
});
