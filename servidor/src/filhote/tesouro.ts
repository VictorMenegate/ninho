import type { Firestore } from 'firebase-admin/firestore';
import type { Pessoa } from '../comum/chamada.ts';
import { diaEm, fusoValido } from '../comum/dias.ts';
import { ErroDeRegra } from '../comum/erros.ts';
import { mexerOssinhos } from '../comum/ossinhos.ts';
import { ACOES, ITENS, type Filhote } from './contrato.ts';
import { comFilhote, contar, registrar, type Avisar, type Motivo } from './filhote.ts';

/** De 0 a quase 1, como `Math.random`: o teste escolhe o que sai. */
export type Sorteio = () => number;

/** A ração não entra: ela já é de graça. */
const COMIDAS = ITENS.filter((i) => i.tipo === 'comida' && i.preco > 0);
/** Os exclusivos não entram: são o presente de chegar no nível. */
const ROUPAS = ITENS.filter((i) => i.tipo === 'roupa' && !i.premio);
const GUARDA_ROUPA_CHEIO = 10;

function sortear(f: Filhote, sorteio: Sorteio): { ossinhos: number; item: string | null } {
  const um = <T>(lista: T[]) => lista[Math.floor(sorteio() * lista.length)]!;
  const sorte = sorteio();
  if (sorte < 0.6) return { ossinhos: 3 + Math.floor(sorteio() * 4), item: null };
  if (sorte < 0.95) return { ossinhos: 0, item: um(COMIDAS).id };
  const faltam = ROUPAS.filter((r) => !f.tem.includes(r.id) && (r.nivel ?? 1) <= f.nivel);
  return faltam.length ? { ossinhos: 0, item: um(faltam).id } : { ossinhos: GUARDA_ROUPA_CHEIO, item: null };
}

/** Um por dia para o casal: quem cavar primeiro leva, e o outro vê o que era. */
export async function acharTesouro(
  db: Firestore,
  eu: Pessoa,
  avisar: Avisar,
  id: string,
  agora = Date.now(),
  sorteio: Sorteio = Math.random,
) {
  let repetido = true;
  const r = await comFilhote(
    db,
    eu.uid,
    (f, casal, tx) => {
      repetido = false;
      const dia = diaEm(fusoValido(casal.doc.get('fuso')), agora);
      if (f.tesouro?.dia === dia) throw new ErroDeRegra<Motivo>('ja-achou');

      const achado = sortear(f, sorteio);
      const item = ITENS.find((i) => i.id === achado.item);
      if (item?.tipo === 'comida') f.mochila[item.id] = (f.mochila[item.id] ?? 0) + 1;
      else if (item) f.tem.push(item.id);
      if (achado.ossinhos) mexerOssinhos(tx, casal.doc, eu.uid, achado.ossinhos);
      f.tesouro = { dia, quem: eu.uid, ...achado };
      return { ...registrar(f, casal, tx, eu.uid, 'tesouro', ACOES.tesouro, agora), ...achado };
    },
    id,
  );
  if (!repetido) await contar(r, eu.uid, avisar);
  const { xp, ossinhos, item, subiu, nivel, premio, ganhou } = r;
  return { xp, ossinhos, item, subiu, nivel, premio, ganhou };
}
