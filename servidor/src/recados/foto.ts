import { invalido } from '../comum/chamada.ts';
import { ITENS, LUGARES, PECAS, type Lugar } from '../filhote/contrato.ts';

/** A polaroide dele vai como descrição, e o celular de quem recebe a revela igual: nenhuma imagem sobe. */
export interface Foto {
  pose: string;
  moldura: string;
  legenda: string;
  /** No fuso do casal, como `2026-12-23`. */
  dia: string;
  cenario: string;
  /** Tirada num lugar do ninho: qual, e as peças que havia lá. O `cenario` fica para o app de antes, que não o conhece. */
  mora?: string;
  pecas?: string[];
  vestindo: Partial<Record<Lugar, string>>;
  /** Onde ele pisa, em fração da janela da foto, e quanto foi aproximado. */
  x: number;
  y: number;
  zoom: number;
}

const casa = (v: unknown, forma: RegExp): v is string => typeof v === 'string' && forma.test(v);
const medida = (v: unknown): v is number => typeof v === 'number' && v >= -1 && v <= 4;
const daLoja = (tipo: 'cenario' | 'roupa', id: unknown, lugar?: string) =>
  ITENS.some((i) => i.tipo === tipo && i.id === id && i.lugar === lugar);

const doNinho = (mora: unknown, pecas: unknown): pecas is string[] =>
  LUGARES.some((l) => l.id === mora) && Array.isArray(pecas) && pecas.every((id) => PECAS.some((p) => p.lugar === mora && p.id === id));

/** Pose e moldura só o app conhece; a que ele não souber revelar não aparece. */
export function fotoDe(dado: unknown): Foto | null {
  if (dado === undefined || dado === null) return null;
  const { pose, moldura, legenda, dia, cenario, mora, pecas, vestindo, x, y, zoom } = dado as Record<string, unknown>;
  const roupas = Object.entries((vestindo ?? {}) as Record<string, unknown>);
  if (
    !casa(pose, /^[A-Z]{3,12}$/) ||
    !casa(moldura, /^[A-Z]{3,12}$/) ||
    !casa(legenda, /^.{1,28}$/) ||
    !casa(dia, /^\d{4}-\d{2}-\d{2}$/) ||
    !daLoja('cenario', cenario) ||
    (mora !== undefined && !doNinho(mora, pecas)) ||
    !roupas.every(([lugar, id]) => daLoja('roupa', id, lugar)) ||
    !medida(x) ||
    !medida(y) ||
    !medida(zoom)
  ) {
    throw invalido('foto');
  }
  return {
    pose,
    moldura,
    legenda,
    dia,
    cenario: cenario as string,
    ...(mora === undefined ? {} : { mora: mora as string, pecas: pecas as string[] }),
    vestindo: Object.fromEntries(roupas) as Foto['vestindo'],
    x,
    y,
    zoom,
  };
}
