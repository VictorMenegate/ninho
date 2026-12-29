import { describe, expect, it } from 'vitest';
import { eDeHoje, montarAvisoDoHumor } from '../src/humor/aviso.ts';

describe('aviso do humor', () => {
  it('leva o nome, o humor e a frase', () => {
    expect(montarAvisoDoHumor('Ana', 'apaixonado', '  saudade  ')).toEqual({
      tipo: 'humor', tela: 'humor', titulo: 'Ana está amando', texto: 'saudade',
    });
  });

  it('sem frase não manda texto', () => {
    expect(montarAvisoDoHumor('Beto', 'bravo', '')).toStrictEqual({ tipo: 'humor', tela: 'humor', titulo: 'Beto está com raiva' });
  });

  it('o de ontem, que só agora achou internet, não é de hoje', () => {
    const manha = Date.parse('2026-12-24T11:00:00Z');
    expect(eDeHoje('2026-12-24', 'America/Sao_Paulo', manha)).toBe(true);
    expect(eDeHoje('2026-12-23', 'America/Sao_Paulo', manha)).toBe(false);
    // Ainda é dia 23 para o casal quando o servidor já virou.
    expect(eDeHoje('2026-12-23', 'America/Sao_Paulo', Date.parse('2026-12-24T02:00:00Z'))).toBe(true);
  });

  it('humor desconhecido não avisa', () => {
    expect(montarAvisoDoHumor('Ana', 'sumido', 'oi')).toBeNull();
    expect(montarAvisoDoHumor('Ana', 'toString', 'oi')).toBeNull();
  });
});
