import { addDoc, collection, getDocs, serverTimestamp } from 'firebase/firestore';

// vale [preco] [titulo...]: oferece um vale. vale comprar: compra o primeiro da outra pessoa.
// vale usar: usa o primeiro guardado. vale cumprir: cumpre o primeiro que a outra pessoa cobrou.
export default async ({ db, uid, casalId, chamar, args }) => {
  const ler = async (nome) => (await getDocs(collection(db, `casais/${casalId}/${nome}`))).docs;
  if (args[0] === 'comprar') {
    const vale = (await ler('vales')).find((d) => d.get('de') !== uid)?.id;
    return vale ? chamar('comprarVale', { vale }) : 'nenhum vale para comprar';
  }
  if (args[0] === 'usar') {
    const guardado = (await ler('guardados')).find((d) => d.get('para') === uid && !d.get('usadoEm'))?.id;
    return guardado ? chamar('usarVale', { guardado }) : 'nada guardado';
  }
  if (args[0] === 'cumprir') {
    const guardado = (await ler('guardados')).find((d) => d.get('de') === uid && d.get('cumpridoEm') === null)?.id;
    return guardado ? chamar('cumprirVale', { guardado }) : 'nada cobrado';
  }
  const d = await addDoc(collection(db, `casais/${casalId}/vales`), {
    de: uid,
    preco: Number(args[0] ?? 30),
    titulo: args.slice(1).join(' ') || 'Massagem',
    em: serverTimestamp(),
  });
  return d.id;
};
