export default ({ chamar, args }) => chamar('mandarRecado', { id: crypto.randomUUID(), texto: args.join(' ') || 'Saudade de você' });
