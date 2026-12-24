import contrato from '../contrato/filhote.json' with { type: 'json' };

/** 100 é satisfeito, 0 é precisando muito. */
export type Necessidade = keyof typeof contrato.horasAteZero;
export type Acao = keyof typeof contrato.acoes;
export type Lugar = 'cabeca' | 'rosto' | 'pescoco';

export interface Item {
  id: string;
  tipo: 'comida' | 'roupa' | 'cenario';
  nome: string;
  preco: number;
  lugar?: Lugar;
  efeito?: Partial<Record<Necessidade, number>>;
}

export const ACOES = contrato.acoes as Record<
  Acao,
  { esperaMin: number; xp: number; ossinhos: number; efeito: Partial<Record<Necessidade, number>> }
>;
export const ITENS = contrato.itens as Item[];
export const HORAS_ATE_ZERO = contrato.horasAteZero;
export const TRUQUES = contrato.truques;
export const XP_POR_NIVEL = contrato.xpPorNivel;
export const BARRIGA_CHEIA = contrato.barrigaCheia;
export const VEZES_PARA_APRENDER = contrato.vezesParaAprender;

/** O do dia: ossinhos para quem achou, ou uma comida ou roupa para o filhote. */
export interface Tesouro {
  /** No fuso do casal, como `2026-12-23`. */
  dia: string;
  quem: string;
  ossinhos: number;
  item: string | null;
}

/** Documento `casais/{casal}/filhote/atual`. As necessidades caem sozinhas: o valor vale em `em`. */
export interface Filhote {
  nome: string;
  nasceu: number;
  xp: number;
  necessidades: Record<Necessidade, { valor: number; em: number }>;
  ultimas: Partial<Record<Acao, number>>;
  /** Só comida comprada. A ração é de graça e não acaba. */
  mochila: Record<string, number>;
  /** Roupas e cenários comprados. */
  tem: string[];
  vestindo: Partial<Record<Lugar, string>>;
  cenario: string;
  /** Quantas vezes cada truque já foi treinado. */
  truques: Record<string, number>;
  /** Quem cuidou por último, para o outro ver. */
  ultimo: { uid: string; acao: Acao; em: number } | null;
  /** Quem fez a última mudança, de roupa e casa também: o widget que precisa se acertar é o do outro. */
  mexeu?: string;
  /** O último achado. O de hoje espera enquanto o dia dele não for hoje. */
  tesouro?: Tesouro;
  /** Os últimos pedidos atendidos: o celular que ficou sem resposta repete o id e recebe a mesma. */
  feitos?: { id: string; resposta: unknown }[];
}

export function novoFilhote(agora: number): Filhote {
  const em = agora;
  return {
    nome: 'Golden',
    nasceu: agora,
    xp: 0,
    necessidades: {
      barriga: { valor: 60, em },
      energia: { valor: 90, em },
      carinho: { valor: 55, em },
      banho: { valor: 80, em },
    },
    ultimas: {},
    mochila: { biscoito: 3 },
    tem: ['sala'],
    vestindo: {},
    cenario: 'sala',
    truques: {},
    ultimo: null,
  };
}
