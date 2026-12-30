import { randomInt } from 'node:crypto';
import { FieldValue, Timestamp, type DocumentSnapshot, type Firestore } from 'firebase-admin/firestore';
import { meuCasal, type Pessoa } from '../comum/chamada.ts';
import { fusoValido } from '../comum/dias.ts';
import { ErroDeRegra } from '../comum/erros.ts';
import { aindaGuardado } from '../contas/contas.ts';
import { novoFilhote } from '../filhote/contrato.ts';

export const VALIDADE_MS = 24 * 60 * 60_000;
export const MAX_ERROS = 8;
export const JANELA_ERROS_MS = 60 * 60_000;

export type Motivo = 'ja-tem-casal' | 'codigo-invalido' | 'proprio-codigo' | 'muitas-tentativas' | 'lotado';

export type Cor = 'azul' | 'roxo';

export interface ComNome extends Pessoa {
  nome: string;
}

export const primeiroNome = (nome = '') => (nome.trim().split(/\s+/)[0] || 'Amor').slice(0, 40);

const sortear = () => String(randomInt(0, 1_000_000)).padStart(6, '0');

/** Todos os casais dividem o mesmo teto diário do banco: passou dele, o app para para todos. Então quem espera é quem chega. */
export async function exigirVaga(db: Firestore, { uid }: Pessoa, limite: number) {
  const casais = await db.collection('casais').count().get();
  if (casais.data().count < limite) return;
  // Quem se separou há pouco ainda tem o ninho guardado, e ele já está na conta.
  const antes = (await db.doc(`usuarios/${uid}`).get()).get('antes.casal');
  if (!antes) throw new ErroDeRegra<Motivo>('lotado');
}

/** Quem já tem um código valendo recebe o mesmo, com o prazo renovado: o que o par tem na mão continua servindo. */
export async function criarConvite(db: Firestore, eu: ComNome, agora = Date.now(), gerar = sortear) {
  const usuario = db.doc(`usuarios/${eu.uid}`);
  const convite = (codigo: string) => db.doc(`convites/${codigo}`);

  for (let i = 0; i < 10; i++) {
    const criado = await db.runTransaction(async (tx) => {
      const u = await tx.get(usuario);
      if (u.get('casalId')) throw new ErroDeRegra<Motivo>('ja-tem-casal');
      const vale = (c: DocumentSnapshot) => c.exists && c.get('expira').toMillis() > agora;

      const ultimo = u.get('convite') as string | undefined;
      const anterior = ultimo ? await tx.get(convite(ultimo)) : undefined;
      // Vencido, o código pode já ser de outra pessoa.
      const meu = anterior?.get('dono') === eu.uid ? anterior : undefined;
      const codigo = meu && vale(meu) ? meu.id : gerar();
      if (codigo !== meu?.id) {
        if (vale(await tx.get(convite(codigo)))) return null;
        if (meu) tx.delete(meu.ref);
      }
      tx.set(convite(codigo), { dono: eu.uid, nome: eu.nome, expira: Timestamp.fromMillis(agora + VALIDADE_MS) });
      tx.set(usuario, { nome: eu.nome, convite: codigo }, { merge: true });
      return codigo;
    });
    if (criado) return { codigo: criado, valeMs: VALIDADE_MS };
  }
  throw new Error('nenhum código livre');
}

export async function aceitarConvite(db: Firestore, eu: ComNome, codigo: string, fuso?: unknown, agora = Date.now()) {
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

    const ultimo = u!.get('convite') as string | undefined;
    const meuConvite = ultimo ? await tx.get(db.doc(`convites/${ultimo}`)) : undefined;
    const antes = u!.get('antes.casal') as string | undefined;
    const guardado = antes && antes === o.get('antes.casal') ? await tx.get(db.doc(`casais/${antes}`)) : undefined;
    const nomes = { [dono]: c!.get('nome'), [eu.uid]: eu.nome };
    const casal = aindaGuardado(guardado, agora) ? guardado.ref : db.collection('casais').doc();
    if (casal.id === guardado?.id) tx.update(casal, { nomes, fim: FieldValue.delete() });
    else {
      tx.create(casal, {
        membros: [dono, eu.uid],
        nomes,
        // Quem convida começa azul; os dois trocam nos ajustes.
        cores: { [dono]: 'azul', [eu.uid]: 'roxo' },
        ossinhos: { [dono]: 0, [eu.uid]: 0 },
        cuidados: { total: 0, ultimoDia: null },
        sequencia: { dias: 0, ultimoDia: null },
        fuso: fusoValido(fuso),
        criadoEm: FieldValue.serverTimestamp(),
      });
      tx.create(casal.collection('filhote').doc('atual'), novoFilhote(agora));
    }
    const juntos = { casalId: casal.id, convite: FieldValue.delete(), antes: FieldValue.delete() };
    tx.set(outro, juntos, { merge: true });
    tx.set(meu, { nome: eu.nome, ...juntos }, { merge: true });
    tx.delete(convite);
    // Vencido, o código pode já ser de outra pessoa.
    if (meuConvite?.get('dono') === eu.uid) tx.delete(meuConvite!.ref);
    tx.delete(minhasTentativas);
    return { casalId: casal.id };
  });

  if ('motivo' in r) throw new ErroDeRegra<Motivo>(r.motivo);
  return r;
}

/** Recebe a cor desejada, e não "inverta": repetir a chamada, ou os dois trocarem juntos, não desfaz a troca. */
export async function trocarCores(db: Firestore, eu: Pessoa, minha: Cor) {
  await db.runTransaction(async (tx) => {
    const { ref, outro } = await meuCasal(db, tx, eu.uid);
    tx.update(ref, { cores: { [eu.uid]: minha, [outro]: minha === 'azul' ? 'roxo' : 'azul' } });
  });
}
