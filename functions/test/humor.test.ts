import { describe, expect, it } from 'vitest';
import { montarAvisoDoHumor } from '../src/humor/aviso.js';

describe('aviso do humor', () => {
  it('leva o nome, o humor e a frase', () => {
    expect(montarAvisoDoHumor('Ana', 'apaixonado', '  saudade  ')).toEqual({
      tipo: 'humor', tela: 'humor', titulo: 'Ana está amando', texto: 'saudade',
    });
  });

  it('sem frase não manda texto', () => {
    expect(montarAvisoDoHumor('Beto', 'bravo', '')).toStrictEqual({ tipo: 'humor', tela: 'humor', titulo: 'Beto está com raiva' });
  });

  it('humor desconhecido não avisa', () => {
    expect(montarAvisoDoHumor('Ana', 'sumido', 'oi')).toBeNull();
    expect(montarAvisoDoHumor('Ana', 'toString', 'oi')).toBeNull();
  });
});
