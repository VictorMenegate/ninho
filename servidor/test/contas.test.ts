import { Timestamp } from 'firebase-admin/firestore';
import { afterAll, beforeEach, describe, expect, it, vi } from 'vitest';
import { apagarConta, denunciar, GUARDADO_MS, separar } from '../src/contas/contas.ts';
import { DENUNCIA_MS, varrer } from '../src/contas/varrer.ts';
import { aceitarConvite, criarConvite, JANELA_ERROS_MS, trocarCores, VALIDADE_MS } from '../src/convites/convites.ts';
import { ana, banco, beto, caio } from './banco.ts';

const { db, limpar, fechar, casal } = banco('contas');
beforeEach(limpar);
afterAll(fechar);

const T0 = 1_000_000_000_000;
const avisar = vi.fn(async (_casal: string, _autor: string, _montar: (nome: string) => unknown) => 1);
beforeEach(() => avisar.mockClear());

const usuario = async (uid: string) => (await db.doc(`usuarios/${uid}`).get()).data();
const existe = async (caminho: string) => (await db.doc(caminho).get()).exists;
const quantos = async (colecao: string) => (await db.collection(colecao).get()).size;

/** Ana e Beto juntos em `casais/c`, com o que os dois já fizeram. */
async function comNinho() {
  await casal({ ossinhos: { ana: 12, beto: 7 } });
  await db.doc('casais/c/filhote/atual').set({ nome: 'Paçoca', xp: 300 });
  await db.doc('casais/c/desenhos/d').set({ autor: 'ana', tracos: 'x' });
  await db.doc('casais/c/recados/r').set({ autor: 'beto', texto: 'oi' });
  await db.doc('usuarios/ana/aparelhos/da-ana').set({ em: 1 });
  await db.doc('usuarios/beto/aparelhos/do-beto').set({ em: 1 });
}

async function juntar(um: typeof ana, outro: typeof ana, agora: number) {
  const { codigo } = await criarConvite(db, um, agora);
  return (await aceitarConvite(db, outro, codigo, undefined, agora)).casalId;
}

describe('separar', () => {
  it('fecha o ninho para os dois, avisa o outro calado e guarda por 30 dias', async () => {
    await comNinho();
    await separar(db, beto, avisar, T0);

    const ate = Timestamp.fromMillis(T0 + GUARDADO_MS);
    expect(await usuario('ana')).toEqual({ nome: 'Ana', antes: { casal: 'c', ate } });
    expect(await usuario('beto')).toEqual({ nome: 'Beto', antes: { casal: 'c', ate } });
    expect((await db.doc('casais/c').get()).get('fim')).toEqual(Timestamp.fromMillis(T0));
    expect(await existe('casais/c/desenhos/d')).toBe(true);
    await expect(trocarCores(db, ana, 'roxo')).rejects.toThrow('sem-casal');

    expect(avisar).toHaveBeenCalledOnce();
    const [onde, autor, montar] = avisar.mock.calls[0]!;
    expect([onde, autor, montar('Beto')]).toEqual(['c', 'beto', { tipo: 'retrato' }]);
  });

  it('repetir a chamada que ficou sem resposta não muda nada', async () => {
    await comNinho();
    await separar(db, beto, avisar, T0);
    await separar(db, beto, avisar, T0 + 5_000);
    await separar(db, ana, avisar, T0 + 5_000);
    expect((await db.doc('casais/c').get()).get('fim')).toEqual(Timestamp.fromMillis(T0));
    expect(avisar).toHaveBeenCalledOnce();
  });

  it('os mesmos dois, a tempo, voltam para o ninho como estava', async () => {
    await comNinho();
    await separar(db, beto, avisar, T0);
    expect(await juntar(beto, ana, T0 + GUARDADO_MS - 1)).toBe('c');

    const c = await db.doc('casais/c').get();
    expect(c.get('ossinhos')).toEqual({ ana: 12, beto: 7 });
    expect(c.get('fim')).toBeUndefined();
    expect((await db.doc('casais/c/filhote/atual').get()).get('xp')).toBe(300);
    for (const uid of ['ana', 'beto']) expect(await usuario(uid)).toMatchObject({ casalId: 'c' });
    expect((await usuario('ana'))!.antes).toBeUndefined();
    await trocarCores(db, ana, 'roxo');
  });

  it('passado o prazo, ou com outra pessoa, começa um ninho novo', async () => {
    await comNinho();
    await separar(db, beto, avisar, T0);
    const novo = await juntar(beto, ana, T0 + GUARDADO_MS);
    expect(novo).not.toBe('c');

    await separar(db, ana, avisar, T0 + GUARDADO_MS);
    const outro = await juntar(caio, ana, T0 + GUARDADO_MS + 1);
    expect(outro).not.toBe(novo);
    expect((await usuario('ana'))!.antes).toBeUndefined();
    // A Ana seguiu em frente: o Beto não reabre sozinho o que era dos dois.
    await separar(db, ana, avisar, T0 + GUARDADO_MS + 2);
    expect(await juntar(beto, ana, T0 + GUARDADO_MS + 3)).not.toBe(novo);
  });
});

describe('apagar a conta', () => {
  it('some com a pessoa e com o ninho, e solta quem ficou', async () => {
    await comNinho();
    await db.doc('tentativas/ana').set({ erros: 1, desde: T0 });
    await apagarConta(db, ana, avisar);

    for (const caminho of ['usuarios/ana', 'usuarios/ana/aparelhos/da-ana', 'tentativas/ana', 'casais/c', 'casais/c/filhote/atual', 'casais/c/desenhos/d', 'casais/c/recados/r']) {
      expect([caminho, await existe(caminho)]).toEqual([caminho, false]);
    }
    expect(await usuario('beto')).toEqual({ nome: 'Beto', antes: { apagada: true } });
    expect(await existe('usuarios/beto/aparelhos/do-beto')).toBe(true);
    // O aviso sai enquanto o ninho ainda diz quem é o outro.
    expect(avisar).toHaveBeenCalledOnce();
    expect(avisar.mock.calls[0]!.slice(0, 2)).toEqual(['c', 'ana']);
  });

  it('leva também o ninho guardado de antes, e quem já saiu dele não fica sabendo', async () => {
    await comNinho();
    await separar(db, beto, avisar, T0);
    const novo = await juntar(ana, caio, T0 + 1);
    avisar.mockClear();
    await apagarConta(db, ana, avisar);
    expect(await quantos('casais')).toBe(0);
    expect(await usuario('beto')).toEqual({ nome: 'Beto' });
    expect(await usuario('caio')).toEqual({ nome: 'Caio', antes: { apagada: true } });
    expect(avisar.mock.calls.map((c) => c[0])).toEqual([novo]);
  });

  it('de quem ainda não tem par leva o código, e não encosta no que é dos outros', async () => {
    await comNinho();
    const { codigo } = await criarConvite(db, caio, T0);
    await apagarConta(db, caio, avisar);
    expect([await existe(`convites/${codigo}`), await existe('usuarios/caio')]).toEqual([false, false]);
    expect(await usuario('ana')).toMatchObject({ casalId: 'c' });
    expect(await existe('casais/c/desenhos/d')).toBe(true);
    expect(avisar).not.toHaveBeenCalled();
    // Repetir depois de uma queda não pode dar erro: é assim que se termina o que ficou pela metade.
    await apagarConta(db, caio, avisar);
  });

  it('quem ficou se junta com outra pessoa sem carregar o que acabou', async () => {
    await comNinho();
    await apagarConta(db, ana, avisar);
    await juntar(beto, caio, T0);
    expect((await usuario('beto'))!.antes).toBeUndefined();
  });
});

describe('denunciar', () => {
  it('guarda quem, contra quem e onde', async () => {
    await comNinho();
    await denunciar(db, ana, 'ofensa', 'Me xingou no recado');
    const [d] = (await db.collection('denuncias').get()).docs;
    expect(d!.data()).toEqual({ de: 'ana', contra: 'beto', casalId: 'c', motivo: 'ofensa', texto: 'Me xingou no recado', em: expect.any(Timestamp) });
  });

  it('quem já foi desconectado ainda pode, enquanto o ninho está guardado', async () => {
    await comNinho();
    await separar(db, beto, avisar, T0);
    await denunciar(db, ana, 'sexual', '');
    const [d] = (await db.collection('denuncias').get()).docs;
    expect(d!.data()).toMatchObject({ de: 'ana', contra: 'beto', casalId: 'c' });
  });

  it('só de quem tem ou teve par', async () => {
    await expect(denunciar(db, caio, 'outro', '')).rejects.toThrow('sem-casal');
    expect(await quantos('denuncias')).toBe(0);
  });
});

describe('faxina', () => {
  it('leva só o que venceu', async () => {
    await comNinho();
    await separar(db, beto, avisar, T0);
    const agora = T0 + GUARDADO_MS;
    await varrer(db, agora - 1);
    expect(await existe('casais/c/desenhos/d')).toBe(true);

    await db.doc('casais/vivo').set({ membros: ['x', 'y'] });
    await db.doc('convites/111111').set({ dono: 'x', expira: Timestamp.fromMillis(agora) });
    await db.doc('convites/222222').set({ dono: 'y', expira: Timestamp.fromMillis(agora + VALIDADE_MS) });
    await db.doc('tentativas/x').set({ erros: 3, desde: agora - JANELA_ERROS_MS });
    await db.doc('tentativas/y').set({ erros: 3, desde: agora });
    await db.doc('denuncias/velha').set({ em: Timestamp.fromMillis(agora - DENUNCIA_MS) });
    await db.doc('denuncias/nova').set({ em: Timestamp.fromMillis(agora) });
    await varrer(db, agora);

    for (const [caminho, fica] of Object.entries({
      'casais/c': false, 'casais/c/filhote/atual': false, 'casais/c/desenhos/d': false, 'casais/vivo': true,
      'convites/111111': false, 'convites/222222': true, 'tentativas/x': false, 'tentativas/y': true,
      'denuncias/velha': false, 'denuncias/nova': true,
    })) expect([caminho, await existe(caminho)]).toEqual([caminho, fica]);
    expect([await usuario('ana'), await usuario('beto')]).toEqual([{ nome: 'Ana' }, { nome: 'Beto' }]);
  });

  it('termina de apagar o ninho de uma conta que caiu no meio, na primeira passada', async () => {
    await db.doc('casais/c').set({ membros: ['ana', 'beto'], fim: Timestamp.fromMillis(0) });
    await db.doc('casais/c/desenhos/d').set({ autor: 'ana' });
    await varrer(db);
    expect([await existe('casais/c'), await existe('casais/c/desenhos/d')]).toEqual([false, false]);
  });
});
