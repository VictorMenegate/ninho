import { describe, expect, it } from 'vitest';
import { ateMeiaNoite, diaAnterior, diaEm, fusoValido, somarDias } from '../src/comum/dias.js';

describe('dias', () => {
  it('usa o fuso do casal, não o do servidor', () => {
    const agora = Date.parse('2026-12-24T01:30:00Z');
    expect(diaEm('America/Sao_Paulo', agora)).toBe('2026-12-23');
    expect(diaEm('Europe/Lisbon', agora)).toBe('2026-12-24');
  });

  it('conta quanto falta para o dia virar, no fuso do casal', () => {
    const agora = Date.parse('2026-12-24T01:30:00Z');
    expect(ateMeiaNoite('America/Sao_Paulo', agora)).toBe(1.5 * 3_600_000);
    expect(ateMeiaNoite('Europe/Lisbon', agora)).toBe(22.5 * 3_600_000);
    expect(ateMeiaNoite('America/Sao_Paulo', Date.parse('2026-12-24T03:00:00Z'))).toBe(24 * 3_600_000);
  });

  it('volta um dia por cima de mês, ano e bissexto', () => {
    expect(diaAnterior('2027-01-01')).toBe('2026-12-31');
    expect(diaAnterior('2028-03-01')).toBe('2028-02-29');
  });

  it('soma dias por cima de mês, ano e bissexto', () => {
    expect(somarDias('2026-12-28', 7)).toBe('2027-01-04');
    expect(somarDias('2028-02-28', 1)).toBe('2028-02-29');
  });

  it('troca fuso inventado pelo padrão', () => {
    expect(fusoValido('Asia/Tokyo')).toBe('Asia/Tokyo');
    for (const ruim of ['Marte/Base', '', null, 3]) expect(fusoValido(ruim)).toBe('America/Sao_Paulo');
  });
});
