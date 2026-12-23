import type { Aviso } from '../comum/avisos.js';

// "Dia" na frente evita concordar com o gênero de quem contou.
const DIAS: Record<string, string> = {
  apaixonado: 'dia apaixonado',
  feliz: 'dia feliz',
  tranquilo: 'dia tranquilo',
  cansado: 'dia cansado',
  triste: 'dia triste',
  bravo: 'dia bravo',
};

export function montarAvisoDoHumor(nome: string, humor: unknown, frase: unknown): Aviso | null {
  if (typeof humor !== 'string' || !Object.hasOwn(DIAS, humor)) return null;
  const texto = typeof frase === 'string' ? frase.trim() : '';
  return { tipo: 'humor', tela: 'humor', titulo: `${nome}: ${DIAS[humor]}`, ...(texto && { texto }) };
}
