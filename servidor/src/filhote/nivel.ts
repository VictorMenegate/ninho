import type { Transaction } from 'firebase-admin/firestore';
import type { meuCasal } from '../comum/chamada.ts';
import { mexerOssinhos } from '../comum/ossinhos.ts';
import { ITENS, NIVEL, type Filhote } from './contrato.ts';

const EXCLUSIVOS = ITENS.filter((i) => i.premio);

/** Quanto falta juntar do nível [n] ao seguinte: cada um é um pouco mais longo que o anterior. */
export const custoDoNivel = (n: number) => NIVEL.base + NIVEL.passo * n;

export const premioDoNivel = (n: number) => (n % NIVEL.marco === 0 ? NIVEL.premioDoMarco : NIVEL.premio);

/** Filhote de antes dos níveis longos: fica no nível em que estava, com o mesmo tanto da barra. O app faz a mesma conta. */
export function acertarNivel(f: Filhote) {
  if (f.nivel !== undefined) return;
  f.nivel = 1 + Math.floor(f.xp / NIVEL.xpAntes);
  f.pontos = Math.floor(((f.xp % NIVEL.xpAntes) * custoDoNivel(f.nivel)) / NIVEL.xpAntes);
}

/** Soma a experiência. Cada nível que passa paga os dois, e o que é só daquele nível já vem para casa. */
export function crescer(f: Filhote, { doc }: Pick<Awaited<ReturnType<typeof meuCasal>>, 'doc'>, tx: Transaction, xp: number) {
  const antes = f.nivel;
  let premio = 0;
  f.xp += xp;
  f.pontos += xp;
  while (f.pontos >= custoDoNivel(f.nivel)) {
    f.pontos -= custoDoNivel(f.nivel);
    f.nivel += 1;
    premio += premioDoNivel(f.nivel);
  }
  const ganhou = EXCLUSIVOS.filter((i) => i.nivel! <= f.nivel && !f.tem.includes(i.id)).map((i) => i.id);
  f.tem.push(...ganhou);
  if (premio) for (const quem of doc.get('membros') as string[]) mexerOssinhos(tx, doc, quem, premio);
  return { nivel: f.nivel, subiu: f.nivel > antes, premio, ganhou };
}
