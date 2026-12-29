import { collection, getDocs, query, where } from 'firebase/firestore';

// fazer [id]: sem id, faz o primeiro pedido aberto para o Beto.
export default async ({ db, uid, casalId, chamar, args }) => {
  const abertos = await getDocs(query(collection(db, `casais/${casalId}/pedidos`), where('estado', '==', 'aberto')));
  const pedido = args[0] ?? abertos.docs.find((d) => d.get('para') === uid)?.id;
  if (!pedido) return 'nada para fazer';
  await chamar('fazerPedido', { pedido });
  return pedido;
};
