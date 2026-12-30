import { addDoc, collection, serverTimestamp } from 'firebase/firestore';

export function coracao(semente) {
  const cores = ['ffe8655a', 'ff3f8fd2', 'ff8a5bb8', 'ff4f9d5b'];
  const pontos = [];
  for (let i = 0; i <= 60; i++) {
    const t = (i / 60) * 2 * Math.PI;
    const x = 16 * Math.sin(t) ** 3;
    const y = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
    pontos.push(Math.round(500 + x * 20), Math.round(470 - y * 20));
  }
  return `${cores[semente % cores.length]}|48|${pontos.join(' ')}`;
}

export default async ({ db, uid, casalId, args }) => {
  const d = await addDoc(collection(db, `casais/${casalId}/desenhos`), {
    autor: uid,
    papel: 0xfffff1d2 | 0,
    tracos: coracao(Number(args[0] ?? 1)),
    criadoEm: serverTimestamp(),
  });
  return d.id;
};
