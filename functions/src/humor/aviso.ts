import type { Aviso } from '../comum/avisos.js';
import { diaEm } from '../comum/dias.js';

/** Os mesmos nomes do app. Nenhum concorda com o gênero de quem contou. */
const NOMES: Record<string, string> = {
  apaixonado: 'amando',
  feliz: 'feliz',
  tranquilo: 'de boa',
  cansado: 'com sono',
  triste: 'triste',
  bravo: 'com raiva',
};

/** Contado sem internet, o humor só chega ao servidor quando ela volta. Se o dia já virou, não é mais notícia. */
export const eDeHoje = (dia: unknown, fuso: string, agora = Date.now()) => dia === diaEm(fuso, agora);

export function montarAvisoDoHumor(nome: string, humor: unknown, frase: unknown): Aviso | null {
  if (typeof humor !== 'string' || !Object.hasOwn(NOMES, humor)) return null;
  const texto = typeof frase === 'string' ? frase.trim() : '';
  return { tipo: 'humor', tela: 'humor', titulo: `${nome} está ${NOMES[humor]}`, ...(texto && { texto }) };
}
