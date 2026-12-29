import { getAuth } from 'firebase-admin/auth';
import { getFirestore } from 'firebase-admin/firestore';
import { avisar, avisarDono } from '../comum/avisos.ts';
import { chamavel, invalido } from '../comum/chamada.ts';
import * as contas from './contas.ts';

const MOTIVOS: Record<contas.Motivo, string> = {
  ofensa: 'Ofensa ou ameaça',
  sexual: 'Conteúdo sexual',
  crianca: 'Envolve criança',
  outro: 'Outra coisa',
};

export const separar = chamavel((eu) => contas.separar(getFirestore(), eu, avisar));

export const apagarConta = chamavel(async (eu) => {
  await contas.apagarConta(getFirestore(), eu, avisar);
  // Por último: sem o login a pessoa não conseguiria pedir de novo se algo acima falhasse.
  await getAuth().deleteUser(eu.uid).catch((e) => {
    if (e.code !== 'auth/user-not-found') throw e;
  });
});

export const denunciar = chamavel(async (eu, { motivo, texto }) => {
  if (typeof motivo !== 'string' || !Object.hasOwn(MOTIVOS, motivo)) throw invalido('motivo');
  if (typeof texto !== 'string' || texto.length > 500) throw invalido('texto de até 500 letras');
  await contas.denunciar(getFirestore(), eu, motivo as contas.Motivo, texto.trim());
  await avisarDono('Denúncia nova', MOTIVOS[motivo as contas.Motivo]).catch((e) => console.warn('aviso da denúncia', e));
});
