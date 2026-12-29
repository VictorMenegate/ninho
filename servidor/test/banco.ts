import { deleteApp, initializeApp } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';

export const ana = { uid: 'ana', nome: 'Ana' };
export const beto = { uid: 'beto', nome: 'Beto' };
export const caio = { uid: 'caio', nome: 'Caio' };

/** Um projeto do emulador por arquivo de teste: um não apaga os dados do outro. */
export function banco(nome: string) {
  const projectId = `demo-${nome}`;
  const app = initializeApp({ projectId }, nome);
  const db = getFirestore(app);
  return {
    db,
    limpar: async () => {
      const host = process.env.FIRESTORE_EMULATOR_HOST;
      const r = await fetch(`http://${host}/emulator/v1/projects/${projectId}/databases/(default)/documents`, {
        method: 'DELETE',
      });
      if (!r.ok) throw new Error(`limpando o emulador: ${r.status}`);
    },
    fechar: () => deleteApp(app),
    /** Ana e Beto já juntos em `casais/c`. */
    casal: async (extra: Record<string, unknown> = {}) => {
      const casalId = 'c';
      await db.doc(`casais/${casalId}`).set({
        membros: ['ana', 'beto'],
        nomes: { ana: 'Ana', beto: 'Beto' },
        cores: { ana: 'azul', beto: 'roxo' },
        ossinhos: { ana: 0, beto: 0 },
        cuidados: { total: 0, ultimoDia: null },
        sequencia: { dias: 0, ultimoDia: null },
        fuso: 'America/Sao_Paulo',
        ...extra,
      });
      for (const p of [ana, beto]) await db.doc(`usuarios/${p.uid}`).set({ nome: p.nome, casalId });
      return casalId;
    },
  };
}
