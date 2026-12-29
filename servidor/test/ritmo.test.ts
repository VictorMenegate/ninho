import { describe, expect, it } from 'vitest';
import contrato from '../src/contrato/filhote.json' with { type: 'json' };
import { ACOES, ITENS, LUGARES, PECAS, TRUQUES, type Acao } from '../src/filhote/contrato.ts';
import { custoDoNivel, premioDoNivel } from '../src/filhote/nivel.ts';

/**
 * Quanto tempo o jogo dura, em conta de papel. Mudar um preço ou um prêmio mexe aqui: é a hora de ver se ele ficou
 * curto demais ou se a primeira peça ficou longe demais.
 */
const JOGOS: Acao[] = ['bolinha', 'cabo', 'esconde', 'petiscos', 'copinhos', 'bolhas', 'danca', 'passeio'];
const TESOURO_POR_DIA = 0.6 * 4.5;

/** Uma pessoa num dia: as vezes de cada ação. */
interface Rotina {
  vezes: Partial<Record<Acao, number>>;
  /** Do casal, por dia: pedidos e programas a dois. */
  aDois: number;
}
const tudo: Rotina = { vezes: Object.fromEntries(Object.entries(ACOES).filter(([a]) => a !== 'tesouro').map(([a, r]) => [a, r.porDia])), aDois: 6 };
const leve: Rotina = { vezes: { bolinha: 1, copinhos: 1, passeio: 1, carinho: 5, comer: 1 }, aDois: 3 };

const rende = ({ vezes }: Rotina, oque: 'xp' | 'ossinhos') =>
  Object.entries(vezes).reduce((soma, [a, n]) => soma + ACOES[a as Acao][oque] * Math.min(n, ACOES[a as Acao].porDia), 0);

/** Joga dia a dia, gastando na peça seguinte e depois na loja, e diz em que dia cada coisa aconteceu. */
function jogar(rotina: Rotina) {
  const fila = [...PECAS.map((p) => ({ ...p, peca: true })), ...ITENS.filter((i) => i.tipo !== 'comida' && i.preco > 0).map((i) => ({ ...i, nivel: i.nivel ?? 1, peca: false }))]
    .sort((a, b) => a.nivel - b.nivel || a.preco - b.preco);
  const pronto: Record<string, number> = {};
  const niveis: number[] = [];
  let [nivel, pontos, ossinhos] = [1, 0, 0];
  for (let dia = 1; dia < 2000 && (fila.length || nivel < 50); dia++) {
    ossinhos += 2 * rende(rotina, 'ossinhos') + TESOURO_POR_DIA + rotina.aDois;
    pontos += 2 * rende(rotina, 'xp') + ACOES.tesouro.xp;
    for (let i = fila.findIndex((x) => x.nivel <= nivel); i >= 0 && fila[i]!.preco <= ossinhos; i = fila.findIndex((x) => x.nivel <= nivel)) {
      const [comprado] = fila.splice(i, 1);
      ossinhos -= comprado!.preco;
      if (comprado!.peca) pontos += comprado!.preco;
      pronto[comprado!.id] = dia;
    }
    while (pontos >= custoDoNivel(nivel)) {
      pontos -= custoDoNivel(nivel);
      ossinhos += 2 * premioDoNivel(++nivel);
      niveis[nivel] = dia;
    }
  }
  return { pronto, niveis, ultimo: Math.max(...Object.values(pronto), niveis[50] ?? Infinity) };
}

describe('o jogo dura', () => {
  const muito = jogar(tudo);
  const pouco = jogar(leve);

  it('meses, mesmo para quem faz tudo todo dia', () => {
    expect(muito.ultimo).toBeGreaterThan(100);
    expect(muito.ultimo).toBeLessThan(200);
    expect(pouco.ultimo).toBeGreaterThan(200);
    expect(pouco.ultimo).toBeLessThan(500);
  });

  it('e o começo é rápido: a primeira peça no primeiro dia, o jardim todo em semanas', () => {
    for (const casal of [muito, pouco]) {
      expect(casal.pronto.casinha).toBe(1);
      expect(casal.niveis[2]).toBe(1);
      expect(casal.pronto.balanco).toBeLessThan(60);
    }
  });

  it('sempre tem um lugar novo antes de o jogo esfriar', () => {
    for (const { nivel } of LUGARES.slice(1)) {
      expect(muito.niveis[nivel]).toBeLessThan(45);
      expect(pouco.niveis[nivel]).toBeLessThan(120);
    }
  });
});

it('só um punhado de ossinhos por dia sai de brincar', () => {
  expect(rende({ vezes: Object.fromEntries(JOGOS.map((j) => [j, 9])), aDois: 0 }, 'ossinhos')).toBe(9);
  expect(rende(tudo, 'ossinhos')).toBe(10);
});

describe('o contrato fecha', () => {
  it('ids únicos, e o que é de nível está em ordem', () => {
    const ids = [...ITENS, ...PECAS].map((x) => x.id);
    expect(new Set(ids).size).toBe(ids.length);
    for (const lista of [TRUQUES, LUGARES]) {
      const niveis = lista.map((x) => x.nivel);
      expect(niveis).toEqual([...niveis].sort((a, b) => a - b));
    }
  });

  it('o que não se compra tem nível, e o que tem preço cabe na loja', () => {
    for (const i of ITENS) {
      if (i.premio) expect([i.preco, i.nivel! > 1], i.id).toEqual([0, true]);
      else if (i.tipo === 'roupa') expect(i.preco, i.id).toBeGreaterThan(0);
    }
  });

  it('nenhum nível até o 50 passa muito tempo sem novidade', () => {
    const novidades = new Set([...ITENS.map((i) => i.nivel ?? 1), ...TRUQUES.map((t) => t.nivel), ...LUGARES.map((l) => l.nivel)]);
    let seca = 0;
    for (let n = 2; n <= 50; n++) {
      seca = novidades.has(n) || n % contrato.nivel.marco === 0 ? 0 : seca + 1;
      expect(seca, `nível ${n}`).toBeLessThan(5);
    }
  });
});
