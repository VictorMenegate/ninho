import { getAuth } from 'firebase-admin/auth';
import { getFirestore } from 'firebase-admin/firestore';
import { chamavel, invalido, type Pessoa } from '../comum/chamada.ts';
import * as convites from './convites.ts';

/** O primeiro nome da conta do Google, que é como um aparece para o outro. */
async function comNome({ uid }: Pessoa): Promise<convites.ComNome> {
  const { displayName } = await getAuth().getUser(uid);
  return { uid, nome: convites.primeiroNome(displayName) };
}

export const criarConvite = chamavel(async (eu) => {
  const limite = Number(process.env.LIMITE_DE_CASAIS);
  if (limite) await convites.exigirVaga(getFirestore(), eu, limite);
  return convites.criarConvite(getFirestore(), await comNome(eu));
});

export const aceitarConvite = chamavel(async (eu, dados) => {
  const codigo = String(dados.codigo ?? '');
  if (!/^\d{6}$/.test(codigo)) throw invalido('código de 6 dígitos');
  return convites.aceitarConvite(getFirestore(), await comNome(eu), codigo, dados.fuso);
});

export const trocarCores = chamavel((eu, { minha }) => {
  if (minha !== 'azul' && minha !== 'roxo') throw invalido('cor');
  return convites.trocarCores(getFirestore(), eu, minha);
});
