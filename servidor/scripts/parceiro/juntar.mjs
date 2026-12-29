// juntar [peça] [quantos]: juntar casinha 5
export default ({ chamar, args }) => chamar('juntar', { peca: args[0] ?? 'casinha', quanto: Number(args[1] ?? 1), id: crypto.randomUUID() });
