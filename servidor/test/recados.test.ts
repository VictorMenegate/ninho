import { afterAll, beforeEach, describe, expect, it } from 'vitest';
import type { Aviso } from '../src/comum/avisos.ts';
import { Invalido } from '../src/comum/erros.ts';
import * as chamaveis from '../src/recados/index.ts';
import { fotoDe } from '../src/recados/foto.ts';
import { mandarRecado, verRecado } from '../src/recados/recados.ts';
import { ana, banco, beto, caio } from './banco.ts';

const { db, limpar, fechar, casal } = banco('recados');
beforeEach(limpar);
afterAll(fechar);

const recados = () => db.collection('casais/c/recados').get();

const foto = {
  pose: 'PATA',
  moldura: 'CORACOES',
  legenda: 'Nosso bebê',
  dia: '2026-12-23',
  cenario: 'praia',
  vestindo: { cabeca: 'gorro', pescoco: 'gravata' },
  x: 0.4,
  y: 0.9,
  zoom: 1.5,
};

describe('recados', () => {
  it('guarda o recado, avisa o outro e só quem recebeu marca como visto', async () => {
    await casal();
    let aviso: Aviso | undefined;
    await mandarRecado(db, ana, 'r', 'Volta logo', async (casalId, autor, montar) => {
      expect([casalId, autor]).toEqual(['c', 'ana']);
      aviso = montar('Ana');
    });
    expect(aviso).toEqual({ tipo: 'recado', titulo: 'Ana mandou um recado', tela: 'casa' });

    const [r] = (await recados()).docs;
    expect(r!.data()).toMatchObject({ autor: 'ana', texto: 'Volta logo', visto: false });
    expect(r!.get('em').toMillis()).toBeGreaterThan(0);

    await expect(verRecado(db, ana, r!.id)).rejects.toThrow('nao-tem');
    await expect(verRecado(db, beto, 'outro')).rejects.toThrow('nao-tem');
    await expect(verRecado(db, caio, r!.id)).rejects.toThrow('sem-casal');
    await verRecado(db, beto, r!.id);
    await verRecado(db, beto, r!.id);
    expect((await r!.ref.get()).get('visto')).toBe(true);
  });

  it('a chamada repetida com o mesmo id não manda nem avisa de novo', async () => {
    await casal();
    let avisos = 0;
    const contar = async () => void avisos++;
    await mandarRecado(db, ana, 'r', 'Volta logo', contar);
    await verRecado(db, beto, 'r');
    await mandarRecado(db, ana, 'r', 'Volta logo', contar);
    const { docs } = await recados();
    expect(docs.map((d) => d.get('visto'))).toEqual([true]);
    expect(avisos).toBe(1);
    await expect(mandarRecado(db, beto, 'r', 'Oi', contar)).rejects.toThrow('ja-foi');
  });

  it('não vira erro quando o push falha', async () => {
    await casal();
    await mandarRecado(db, ana, 'r', 'Oi', async () => Promise.reject(new Error('sem rede')));
    expect((await recados()).size).toBe(1);
  });

  it('a foto vai junto, sem precisar de texto, e o aviso diz que é foto', async () => {
    await casal();
    let aviso: Aviso | undefined;
    await mandarRecado(db, ana, 'r', '', async (_c, _a, montar) => void (aviso = montar('Ana')), fotoDe(foto));
    expect(aviso?.titulo).toBe('Ana mandou uma foto');
    expect((await recados()).docs[0]!.data()).toMatchObject({ autor: 'ana', texto: '', foto });
  });

  it('a foto tirada no ninho leva o lugar e as peças que havia lá', () => {
    const noNinho = { ...foto, mora: 'jardim', pecas: ['casinha', 'horta'] };
    expect(fotoDe(noNinho)).toEqual(noNinho);
  });

  it('da foto só passa o que o app sabe revelar', () => {
    expect(fotoDe(undefined)).toBeNull();
    expect(fotoDe({ ...foto, vestindo: undefined, sobra: 'x' })).toEqual({ ...foto, vestindo: {} });
    const ruins: Record<string, unknown>[] = [
      { cenario: 'vulcao' },
      { cenario: 'gorro' },
      { mora: 'jardim' },
      { mora: 'jardim', pecas: ['patinhos'] },
      { mora: 'vulcao', pecas: [] },
      { vestindo: { cabeca: 'gravata' } },
      { vestindo: { mao: 'gorro' } },
      { legenda: '' },
      { legenda: 'a'.repeat(29) },
      { pose: '../x' },
      { dia: 'ontem' },
      { zoom: 40 },
      { x: Number.NaN },
    ];
    for (const ruim of ruins) expect(() => fotoDe({ ...foto, ...ruim }), JSON.stringify(ruim)).toThrow('foto');
    expect(() => fotoDe('foto')).toThrow('foto');
  });

  it('recusa entrada malformada', async () => {
    const casos: [keyof typeof chamaveis, Record<string, unknown>][] = [
      ['mandarRecado', {}],
      ['mandarRecado', { texto: 'Oi' }],
      ['mandarRecado', { id: 'r', texto: '   ' }],
      ['mandarRecado', { id: 'r', texto: 'a'.repeat(141) }],
      ['mandarRecado', { id: 'r', texto: 5 }],
      ['mandarRecado', { id: 'r', texto: '', foto: {} }],
      ['verRecado', { recado: 'a/b' }],
      ['verRecado', {}],
    ];
    for (const [nome, data] of casos) {
      await expect((async () => chamaveis[nome].acao(ana, data))(), `${nome} ${JSON.stringify(data)}`).rejects.toThrow(Invalido);
    }
  });
});
