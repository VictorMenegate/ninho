import type { Firestore } from 'firebase-admin/firestore';
import type { Pessoa } from '../comum/chamada.ts';
import { ErroDeRegra } from '../comum/erros.ts';
import { mexerOssinhos } from '../comum/ossinhos.ts';
import type { Peca } from './contrato.ts';
import { aindaRende, comFilhote, contar, type Avisar, type Motivo } from './filhote.ts';
import { crescer } from './nivel.ts';

/**
 * Cada peça do ninho é uma vaquinha dos dois. Leva só o que falta: quem põe o último ossinho não paga a mais, e os
 * dois pondo juntos também não. Pronta, ela rende de experiência o que custou.
 */
export async function juntar(db: Firestore, eu: Pessoa, peca: Peca, quanto: number, avisar: Avisar, id: string, agora = Date.now()) {
  let repetido = true;
  const r = await comFilhote(
    db,
    eu.uid,
    (f, casal, tx) => {
      repetido = false;
      if (f.nivel < peca.nivel) throw new ErroDeRegra<Motivo>('nivel-baixo');
      if (f.pecas?.includes(peca.id)) throw new ErroDeRegra<Motivo>('ja-tem');
      const postos = { ...f.vaquinhas?.[peca.id] };
      const falta = peca.preco - Object.values(postos).reduce((a, b) => a + b, 0);
      const pos = Math.min(quanto, falta);
      mexerOssinhos(tx, casal.doc, eu.uid, -pos);
      postos[eu.uid] = (postos[eu.uid] ?? 0) + pos;
      f.vaquinhas = { ...f.vaquinhas, [peca.id]: postos };

      const pronta = pos === falta;
      if (pronta) f.pecas = [...(f.pecas ?? []), peca.id];
      const xp = pronta ? peca.preco : 0;
      return {
        casalId: casal.ref.id,
        nome: f.nome,
        pos,
        pronta,
        // Pôr aos poucos não enche o outro de avisos: um por dia, e o da peça pronta.
        conta: aindaRende(f, casal, eu.uid, 'juntar', 1, agora) || pronta,
        texto: `${peca.nome}: ${peca.preco - falta + pos} de ${peca.preco}`,
        xp,
        ...crescer(f, casal, tx, xp),
      };
    },
    id,
  );

  if (!repetido && r.conta) {
    const aviso = (deNome: string) =>
      r.pronta
        ? { titulo: 'O ninho cresceu', texto: `${peca.nome}. Venha ver!` }
        : { titulo: `${deNome} pôs ${r.pos} ${r.pos === 1 ? 'ossinho' : 'ossinhos'}`, texto: r.texto };
    // Os ossinhos já estão lá: push que falha não pode virar erro na tela.
    await avisar(r.casalId, eu.uid, (deNome) => ({ tipo: 'filhote', ...aviso(deNome), tela: 'ninho' })).catch((e) =>
      console.warn('aviso do ninho', e),
    );
    await contar(r, eu.uid, avisar);
  }
  const { pos, pronta, xp, subiu, nivel, premio, ganhou } = r;
  return { pos, pronta, xp, subiu, nivel, premio, ganhou };
}
