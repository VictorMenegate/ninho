// pedir [tamanho] [titulo...]: pedir grande Buscar o bolo
export default ({ chamar, args }) =>
  chamar('criarPedido', { id: crypto.randomUUID(), tamanho: args[0] ?? 'medio', titulo: args.slice(1).join(' ') || 'Buscar o bolo' });
