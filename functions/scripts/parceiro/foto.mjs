const BASE = { pose: 'PATA', moldura: 'CORACOES', cenario: 'praia', vestindo: { cabeca: 'gorro' }, x: 0.5, y: 0.87, zoom: 1.2 };

export default ({ chamar, args }) =>
  chamar('mandarRecado', {
    id: crypto.randomUUID(),
    texto: '',
    foto: { ...BASE, legenda: args.join(' ').slice(0, 28) || 'Nosso bebê', dia: new Date().toISOString().slice(0, 10) },
  });
