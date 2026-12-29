/** Regra do app que não deixou: o motivo vai para o aparelho, que decide o texto. */
export class ErroDeRegra<M extends string = string> extends Error {
  readonly motivo: M;

  constructor(motivo: M) {
    super(motivo);
    this.motivo = motivo;
  }
}

/** O aparelho mandou o que o app nunca manda. Não há o que explicar na tela. */
export class Invalido extends Error {}
