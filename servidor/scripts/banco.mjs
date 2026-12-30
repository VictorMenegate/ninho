// O banco de verdade com CHAVE=conta.json, a mesma chave do servidor. Sem ela, os emuladores.
import { readFileSync } from 'node:fs';
import { cert, initializeApp } from 'firebase-admin/app';
import { getAuth } from 'firebase-admin/auth';
import { getFirestore } from 'firebase-admin/firestore';

const { CHAVE } = process.env;
if (!CHAVE) {
  process.env.FIRESTORE_EMULATOR_HOST ??= 'localhost:8080';
  process.env.FIREBASE_AUTH_EMULATOR_HOST ??= 'localhost:9099';
}
initializeApp(CHAVE ? { credential: cert(JSON.parse(readFileSync(CHAVE, 'utf8'))) } : { projectId: 'demo-ninho' });

export const db = getFirestore();
export const auth = getAuth();
