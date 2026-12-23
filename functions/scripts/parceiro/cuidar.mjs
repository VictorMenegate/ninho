// cuidar [acao] [item]: cuidar carinho, cuidar comer racao, cuidar truque sentar
export default ({ chamar, args }) => chamar('cuidar', { acao: args[0] ?? 'carinho', item: args[1] ?? null, id: crypto.randomUUID() });
