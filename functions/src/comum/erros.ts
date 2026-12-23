/** Regra do app que não deixou: o motivo vai para o aparelho, que decide o texto. */
export class ErroDeRegra<M extends string = string> extends Error {
  constructor(readonly motivo: M) {
    super(motivo);
  }
}
