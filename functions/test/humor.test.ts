import { describe, expect, it } from 'vitest';
import { montarAvisoDoHumor } from '../src/humor/aviso.js';

describe('aviso do humor', () => {
  it('leva o nome, o dia e a frase', () => {
    expect(montarAvisoDoHumor('Ana', 'apaixonado', '  saudade  ')).toEqual({
      tipo: 'humor', tela: 'humor', titulo: 'Ana: dia apaixonado', texto: 'saudade',
    });
  });

  it('sem frase não manda texto', () => {
    expect(montarAvisoDoHumor('Beto', 'bravo', '')).toStrictEqual({ tipo: 'humor', tela: 'humor', titulo: 'Beto: dia bravo' });
  });

  it('humor desconhecido não avisa', () => {
    expect(montarAvisoDoHumor('Ana', 'sumido', 'oi')).toBeNull();
    expect(montarAvisoDoHumor('Ana', 'toString', 'oi')).toBeNull();
  });
});
