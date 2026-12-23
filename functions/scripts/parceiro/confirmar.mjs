import { collection, getDocs, query, where } from 'firebase/firestore';

// confirmar [sim|nao]: responde o primeiro pedido do Beto que foi feito.
export default async ({ db, uid, casalId, chamar, args }) => {
  const feitos = await getDocs(query(collection(db, `casais/${casalId}/pedidos`), where('estado', '==', 'feito')));
  const pedido = feitos.docs.find((d) => d.get('de') === uid)?.id;
  if (!pedido) return 'nada para confirmar';
  await chamar('confirmarPedido', { pedido, ok: args[0] !== 'nao' });
  return pedido;
};
