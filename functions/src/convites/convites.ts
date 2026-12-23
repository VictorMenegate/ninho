import { randomInt } from 'node:crypto';
import { FieldValue, Timestamp, type Firestore } from 'firebase-admin/firestore';
import { meuCasal, type Pessoa } from '../comum/chamada.js';
import { fusoValido } from '../comum/dias.js';
import { ErroDeRegra } from '../comum/erros.js';
import { novoFilhote } from '../filhote/contrato.js';

export const VALIDADE_MS = 10 * 60_000;
export const MAX_ERROS = 8;
export const JANELA_ERROS_MS = 60 * 60_000;

export type Motivo = 'ja-tem-casal' | 'codigo-invalido' | 'proprio-codigo' | 'muitas-tentativas';

export type Cor = 'azul' | 'roxo';

const sortear = () => String(randomInt(0, 1_000_000)).padStart(6, '0');

export async function criarConvite(db: Firestore, eu: Pessoa, agora = Date.now(), gerar = sortear) {
  const usuario = db.doc(`usuarios/${eu.uid}`);

  for (let i = 0; i < 10; i++) {
    const codigo = gerar();
    const convite = db.doc(`convites/${codigo}`);
    const criado = await db.runTransaction(async (tx) => {
      const [u, c] = await tx.getAll(usuario, convite);
      if (u!.get('casalId')) throw new ErroDeRegra<Motivo>('ja-tem-casal');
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

export async function aceitarConvite(db: Firestore, eu: Pessoa, codigo: string, fuso?: unknown, agora = Date.now()) {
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
      // Quem convida começa azul; os dois trocam nos ajustes.
      cores: { [dono]: 'azul', [eu.uid]: 'roxo' },
      ossinhos: { [dono]: 0, [eu.uid]: 0 },
      sequencia: { dias: 0, ultimoDia: null },
      fuso: fusoValido(fuso),
      criadoEm: FieldValue.serverTimestamp(),
    });
    tx.create(casal.collection('filhote').doc('atual'), novoFilhote(agora));
    tx.set(outro, { casalId: casal.id, convite: FieldValue.delete() }, { merge: true });
    tx.set(meu, { nome: eu.nome, casalId: casal.id, convite: FieldValue.delete() }, { merge: true });
    tx.delete(convite);
    if (meuConvite) tx.delete(db.doc(`convites/${meuConvite}`));
    tx.delete(minhasTentativas);
    return { casalId: casal.id };
  });

  if ('motivo' in r) throw new ErroDeRegra<Motivo>(r.motivo);
  return r;
}

/** Com [quero], repetir um pedido que ficou sem resposta não desfaz a troca. Sem ele, só inverte. */
export async function trocarCores(db: Firestore, eu: Pessoa, quero?: Cor) {
  await db.runTransaction(async (tx) => {
    const { ref, doc, outro } = await meuCasal(db, tx, eu.uid);
    const nova = quero ?? (doc.get(`cores.${eu.uid}`) === 'roxo' ? 'azul' : 'roxo');
    tx.update(ref, { cores: { [eu.uid]: nova, [outro]: nova === 'azul' ? 'roxo' : 'azul' } });
  });
}
