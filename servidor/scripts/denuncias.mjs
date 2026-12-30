// Para quem cuida do Ninho: ler as denúncias, ver o que foi mandado e fechar uma conta.
//   node scripts/denuncias.mjs                    as que esperam, da mais velha para a mais nova
//   node scripts/denuncias.mjs ver <denúncia>     o que a pessoa denunciada escreveu e desenhou, numa página para abrir no navegador
//   node scripts/denuncias.mjs fechar <conta>     ela não entra mais; o ninho continua para o par
//   node scripts/denuncias.mjs reabrir <conta>
//   node scripts/denuncias.mjs resolver <denúncia>    sai da lista; o servidor a apaga 180 dias depois de feita
// Para o banco de verdade, CHAVE=conta.json na frente. Sem ela, os emuladores.
import { mkdtempSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { FieldValue } from 'firebase-admin/firestore';
import { auth, db } from './banco.mjs';

const MOTIVOS = { ofensa: 'Ofensa ou ameaça', sexual: 'Conteúdo sexual', crianca: 'ENVOLVE CRIANÇA', outro: 'Outra coisa' };
/** Onde um casal escreve, e o campo que diz quem foi. */
const TEXTOS = { recados: 'autor', pedidos: 'de', vales: 'de', datas: 'autor', afazeres: 'autor', mercado: 'autor' };
const quando = (t) => t.toDate().toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short', timeZone: 'America/Sao_Paulo' });
const seguro = (t) => String(t).replace(/[&<>"]/g, (c) => `&#${c.charCodeAt(0)};`);

async function conta(uid) {
  const u = await auth.getUser(uid).catch(() => null);
  return u ? `${u.displayName ?? 'sem nome'} <${u.email ?? 'sem e-mail'}>${u.disabled ? ', FECHADA' : ''} [${uid}]` : `conta apagada [${uid}]`;
}

/** Cada linha é `cor|largura|x y x y`, a cor em ARGB, num papel de 1000 por 1000. */
const desenho = (tracos) => tracos.split('\n').map((linha) => {
  const [cor, largura, pontos] = linha.split('|');
  return `<polyline points="${seguro(pontos)}" fill="none" stroke="#${seguro(cor.slice(-6))}" stroke-width="${Number(largura)}" stroke-linecap="round" stroke-linejoin="round"/>`;
}).join('');

async function buscar(id) {
  const d = await db.doc(`denuncias/${id}`).get();
  if (!d.exists) throw new Error('não achei essa denúncia');
  return d;
}

const acoes = {
  async listar() {
    const espera = (await db.collection('denuncias').orderBy('em').get()).docs.filter((d) => !d.get('resolvidaEm'));
    for (const d of espera) {
      console.log(`\n${d.id}  ${quando(d.get('em'))}  ${MOTIVOS[d.get('motivo')]}`);
      if (d.get('texto')) console.log(`  “${d.get('texto')}”`);
      console.log(`  de      ${await conta(d.get('de'))}\n  contra  ${await conta(d.get('contra'))}`);
    }
    console.log(`\n${espera.length} esperando`);
  },
  async ver(id) {
    const d = await buscar(id);
    const { casalId, contra } = d.data();
    const dela = async (colecao, campo) => (await db.collection(`casais/${casalId}/${colecao}`).where(campo, '==', contra).get()).docs;
    const desenhos = await dela('desenhos', 'autor');
    const textos = (await Promise.all(Object.entries(TEXTOS).map(([colecao, campo]) => dela(colecao, campo)))).flat()
      .map((x) => [x.get('em'), x.get('texto') || x.get('titulo') || x.get('foto')?.legenda]).sort(([a], [b]) => b - a);
    const pagina = join(mkdtempSync(join(tmpdir(), 'denuncia-')), 'ver.html');
    writeFileSync(pagina, `<!doctype html><meta charset="utf-8"><title>Denúncia</title><style>body{font:1rem system-ui;margin:2rem}svg{width:16rem;border:1px solid #999;margin:.5rem}</style>
<h1>${seguro(MOTIVOS[d.get('motivo')])}</h1><p>${seguro(d.get('texto'))}</p>
<h2>Escreveu</h2><ul>${textos.map(([em, t]) => `<li>${quando(em)}: ${seguro(t)}</li>`).join('')}</ul>
<h2>Desenhou</h2>${desenhos.map((x) => `<svg viewBox="0 0 1000 1000" style="background:#${(x.get('papel') & 0xffffff).toString(16).padStart(6, '0')}">${desenho(x.get('tracos'))}</svg>`).join('')}`, { mode: 0o600 });
    console.log(`${pagina}\nApague depois de ver.`);
  },
  async fechar(uid) {
    await auth.updateUser(uid, { disabled: true });
    await auth.revokeRefreshTokens(uid);
    console.log(`fechada: ${await conta(uid)}\nQuem está com o app aberto ainda o usa por até uma hora.`);
  },
  async reabrir(uid) {
    await auth.updateUser(uid, { disabled: false });
    console.log(`reaberta: ${await conta(uid)}`);
  },
  async resolver(id) {
    await (await buscar(id)).ref.update({ resolvidaEm: FieldValue.serverTimestamp() });
    console.log('resolvida');
  },
};

const [acao = 'listar', alvo] = process.argv.slice(2);
if (!Object.hasOwn(acoes, acao) || (acao !== 'listar' && !alvo)) {
  console.error('ações: listar, ver <denúncia>, fechar <conta>, reabrir <conta>, resolver <denúncia>');
  process.exit(1);
}
await acoes[acao](alvo);
process.exit(0);
