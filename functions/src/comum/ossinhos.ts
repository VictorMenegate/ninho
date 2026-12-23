import { FieldPath, FieldValue, type DocumentSnapshot, type Transaction } from 'firebase-admin/firestore';
import { ErroDeRegra } from './erros.js';

/** Põe ou tira ossinhos da carteira de uma pessoa. Só as Functions escrevem no casal. */
export function mexerOssinhos(tx: Transaction, casal: DocumentSnapshot, uid: string, quanto: number) {
  const campo = new FieldPath('ossinhos', uid);
  const tem = (casal.get(campo) as number | undefined) ?? 0;
  if (tem + quanto < 0) throw new ErroDeRegra('sem-ossinhos');
  tx.update(casal.ref, campo, FieldValue.increment(quanto));
}
