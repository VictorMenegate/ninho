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
  /** Só a partir deste nível. */
  nivel?: number;
  /** Não se compra: vem de presente ao chegar no nível. */
  premio?: boolean;
}

/** Uma peça do ninho, com o nível em que o lugar dela abre. */
export interface Peca {
  id: string;
  nome: string;
  preco: number;
  lugar: string;
  nivel: number;
}

export const ACOES = contrato.acoes as Record<
  Acao,
  { esperaMin: number; porDia: number; xp: number; ossinhos: number; efeito: Partial<Record<Necessidade, number>> }
>;
export const ITENS = contrato.itens as Item[];
export const HORAS_ATE_ZERO = contrato.horasAteZero;
export const TRUQUES = contrato.truques;
export const TREINOS_POR_DIA = contrato.treinosPorDia;
export const NIVEL = contrato.nivel;
export const BARRIGA_CHEIA = contrato.barrigaCheia;
export const LUGARES = contrato.ninho;
export const PECAS: Peca[] = LUGARES.flatMap(({ id: lugar, nivel, pecas }) => pecas.map((p) => ({ ...p, lugar, nivel })));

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
  /** Tudo o que já ganhou. O nível não sai mais daqui, só o app de antes ainda lê. */
  xp: number;
  nivel: number;
  /** O que já juntou para o próximo nível. */
  pontos: number;
  necessidades: Record<Necessidade, { valor: number; em: number }>;
  ultimas: Partial<Record<Acao, number>>;
  /** Só comida comprada. A ração é de graça e não acaba. */
  mochila: Record<string, number>;
  /** Roupas e cenários comprados. */
  tem: string[];
  vestindo: Partial<Record<Lugar, string>>;
  cenario: string;
  /** O lugar do ninho onde ele mora. O `cenario` fica no último da loja: o app de antes não conhece o ninho e mostra esse. */
  mora?: string;
  /** Quantas vezes cada truque já foi treinado. */
  truques: Record<string, number>;
  /** Quem cuidou por último, para o outro ver. */
  ultimo: { uid: string; acao: Acao; em: number } | null;
  /** Quem fez a última mudança, de roupa e casa também: o widget que precisa se acertar é o do outro. */
  mexeu?: string;
  /** O último achado. O de hoje espera enquanto o dia dele não for hoje. */
  tesouro?: Tesouro;
  /** O que cada um já fez hoje, para o que rende só algumas vezes por dia. */
  hoje?: { dia: string; feitos: Record<string, Record<string, number>> };
  /** As peças prontas do ninho. */
  pecas?: string[];
  /** Quanto cada um pôs em cada peça. */
  vaquinhas?: Record<string, Record<string, number>>;
  /** Os últimos pedidos atendidos: o celular que ficou sem resposta repete o id e recebe a mesma. */
  feitos?: { id: string; resposta: unknown }[];
}

export function novoFilhote(agora: number): Filhote {
  const em = agora;
  return {
    nome: 'Golden',
    nasceu: agora,
    xp: 0,
    nivel: 1,
    pontos: 0,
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
