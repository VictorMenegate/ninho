export const FUSO_PADRAO = 'America/Sao_Paulo';

export function fusoValido(fuso: unknown): string {
  if (typeof fuso !== 'string' || fuso.length > 60) return FUSO_PADRAO;
  try {
    new Intl.DateTimeFormat('en-CA', { timeZone: fuso });
    return fuso;
  } catch {
    return FUSO_PADRAO;
  }
}

/** Dia do calendário no fuso do casal, como `2026-12-23`. */
export function diaEm(fuso: string, agora: number): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: fuso, year: 'numeric', month: '2-digit', day: '2-digit' }).format(
    agora,
  );
}

export function somarDias(dia: string, quantos: number): string {
  const d = new Date(`${dia}T12:00:00Z`);
  d.setUTCDate(d.getUTCDate() + quantos);
  return d.toISOString().slice(0, 10);
}

export const diaAnterior = (dia: string) => somarDias(dia, -1);

/** Quanto falta, em ms, para o dia virar no fuso do casal. */
export function ateMeiaNoite(fuso: string, agora: number): number {
  const relogio = new Intl.DateTimeFormat('en-GB', { timeZone: fuso, timeStyle: 'medium' }).format(agora);
  const [h, m, s] = relogio.split(':').map(Number) as [number, number, number];
  return (24 * 3600 - (h * 3600 + m * 60 + s)) * 1000;
}
