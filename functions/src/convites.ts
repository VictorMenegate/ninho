import { randomInt } from 'node:crypto';
import { FieldValue, Timestamp, type Firestore } from 'firebase-admin/firestore';

export const VALIDADE_MS = 10 * 60_000;
export const MAX_ERROS = 8;
export const JANELA_ERROS_MS = 60 * 60_000;

export type Motivo = 'ja-tem-casal' | 'codigo-invalido' | 'proprio-codigo' | 'muitas-tentativas';

export class ErroDeConvite extends Error {
  constructor(readonly motivo: Motivo) {
    super(motivo);
  }
}

export interface Pessoa {
  uid: string;
  nome: string;
}

const sortear = () => String(randomInt(0, 1_000_000)).padStart(6, '0');

export async function criarConvite(db: Firestore, eu: Pessoa, agora = Date.now(), gerar = sortear) {
  const usuario = db.doc(`usuarios/${eu.uid}`);

  for (let i = 0; i < 10; i++) {
    const codigo = gerar();
    const convite = db.doc(`convites/${codigo}`);
    const criado = await db.runTransaction(async (tx) => {
      const [u, c] = await tx.getAll(usuario, convite);
      if (u!.get('casalId')) throw new ErroDeConvite('ja-tem-casal');
      if (c!.exists && c!.get('expira').toMillis() > agora) return false;

      const anterior = u!.get('convite') as string | undefined;
      if (anterior && anterior !== codigo) tx.delete(db.doc(`convites/${anterior}`));
      tx.set(convite, { dono: eu.uid, nome: eu.nome, expira: Timestamp.fromMillis(agora + VALIDADE_MS) });
      tx.set(usuario, { nome: eu.nome, convite: codigo }, { merge: true });
      return true;
    });
    if (criado) return { codigo, expiraEm: agora + VALIDADE_MS };
  }
  throw new Error('nenhum código livre');
}

export async function aceitarConvite(db: Firestore, eu: Pessoa, codigo: string, agora = Date.now()) {
  const meu = db.doc(`usuarios/${eu.uid}`);
  const minhasTentativas = db.doc(`tentativas/${eu.uid}`);
  const convite = db.doc(`convites/${codigo}`);

  // O erro volta como valor: lançar dentro da transação desfaria a contagem de tentativas.
  const r = await db.runTransaction(async (tx): Promise<{ casalId: string } | { motivo: Motivo }> => {
    const [u, t, c] = await tx.getAll(meu, minhasTentativas, convite);
    if (u!.get('casalId')) return { motivo: 'ja-tem-casal' };

    const desde: number = t!.get('desde') ?? 0;
    const naJanela = agora - desde < JANELA_ERROS_MS;
    const erros: number = naJanela ? (t!.get('erros') ?? 0) : 0;
    if (erros >= MAX_ERROS) return { motivo: 'muitas-tentativas' };

    if (!c!.exists || c!.get('expira').toMillis() <= agora) {
      tx.set(minhasTentativas, { erros: erros + 1, desde: naJanela ? desde : agora });
      return { motivo: 'codigo-invalido' };
    }

    const dono: string = c!.get('dono');
    if (dono === eu.uid) return { motivo: 'proprio-codigo' };

    const outro = db.doc(`usuarios/${dono}`);
    const o = await tx.get(outro);
    if (o.get('casalId')) return { motivo: 'codigo-invalido' };

    const casal = db.collection('casais').doc();
    const meuConvite = u!.get('convite') as string | undefined;
    tx.create(casal, {
      membros: [dono, eu.uid],
      nomes: { [dono]: c!.get('nome'), [eu.uid]: eu.nome },
      criadoEm: FieldValue.serverTimestamp(),
    });
    tx.set(outro, { casalId: casal.id, convite: FieldValue.delete() }, { merge: true });
    tx.set(meu, { nome: eu.nome, casalId: casal.id, convite: FieldValue.delete() }, { merge: true });
    tx.delete(convite);
    if (meuConvite) tx.delete(db.doc(`convites/${meuConvite}`));
    tx.delete(minhasTentativas);
    return { casalId: casal.id };
  });

  if ('motivo' in r) throw new ErroDeConvite(r.motivo);
  return r;
}
