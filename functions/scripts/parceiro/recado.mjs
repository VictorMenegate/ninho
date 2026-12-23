export default ({ chamar, args }) => chamar('mandarRecado', { texto: args.join(' ') || 'Saudade de você' });
