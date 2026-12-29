import { setTimeout as esperar } from 'node:timers/promises';
import type { DocumentReference } from 'firebase-admin/firestore';
import { HORAS_ATE_ZERO, type Filhote, type Necessidade } from './contrato.ts';
import { caiuAte, pecasDaCasa, type Avisar } from './filhote.ts';

/**
 * O que o widget mostra dele. A cara muda em 30 e em 60, e abaixo de 30 o balão pede a necessidade mais baixa.
 * Com ele bem, o balão chama para o tesouro do dia até alguém cavar.
 */
function aparencia(f: Filhote, agora: number) {
  const quanto = (Object.keys(HORAS_ATE_ZERO) as Necessidade[]).map((n) => Math.floor(caiuAte(n, f.necessidades[n], agora)));
  const faixas = quanto.map((v) => (v < 30 ? 0 : v < 60 ? 1 : 2));
  const pior = Math.min(...quanto);
  const pede = pior < 30 ? quanto.indexOf(pior) : null;
  const { cabeca, rosto, pescoco } = f.vestindo;
  return JSON.stringify([f.nome, f.mora ?? f.cenario, pecasDaCasa(f), cabeca, rosto, pescoco, faixas, pede, f.tesouro?.dia]);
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
  const ultimo = (await ref.get()).data() as Filhote | undefined;
  if (!ultimo || aparencia(ultimo, agora) !== mudou) return;
  await avisar(ref.parent.parent!.id, depois.mexeu, () => ({ tipo: 'retrato' }));
}
