import { setTimeout as esperar } from 'node:timers/promises';
import type { DocumentReference } from 'firebase-admin/firestore';
import { HORAS_ATE_ZERO, type Filhote, type Necessidade } from './contrato.js';
import { caiuAte, type Avisar } from './filhote.js';

/** O que o widget mostra dele. Cada necessidade conta só pela faixa: a cara e o balão mudam em 30 e em 60. */
function aparencia(f: Filhote, agora: number) {
  const faixas = (Object.keys(HORAS_ATE_ZERO) as Necessidade[]).map((n) => {
    const quanto = caiuAte(n, f.necessidades[n], agora);
    return quanto < 30 ? 0 : quanto < 60 ? 1 : 2;
  });
  const { cabeca, rosto, pescoco } = f.vestindo;
  return JSON.stringify([f.nome, f.cenario, cabeca, rosto, pescoco, faixas]);
}

/**
 * Acerta o widget do outro quando ele ficou diferente de se ver. Espera quem mexe sossegar e só avisa se o que
 * mudou ainda vale: provar três chapéus seguidos dá um aviso, e dez carinhos em quem já está feliz, nenhum.
 */
export async function acertarWidget(
  ref: DocumentReference,
  antes: Filhote,
  depois: Filhote,
  avisar: Avisar,
  sossegoMs = 15_000,
  agora = Date.now(),
) {
  const mudou = aparencia(depois, agora);
  if (!depois.mexeu || mudou === aparencia(antes, agora)) return;
  await esperar(sossegoMs);
  const ultimo = (await ref.get()).data() as Filhote;
  if (aparencia(ultimo, agora) !== mudou) return;
  await avisar(ref.parent.parent!.id, depois.mexeu, () => ({ tipo: 'retrato' }));
}
