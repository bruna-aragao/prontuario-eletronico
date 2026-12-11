import React, { useState } from 'react';
import { Printer } from 'lucide-react';
import { Modal } from '../molecules/Modal';
import { Button } from '../atoms/Button';
import type { MeResponse, PacienteResponse, RegistroResponse, SinalHistoricoResponse } from '../../types';
import { calcularIdade, formatarData, formatarDataHora, formatarPerfil, formatarTipoRegistro } from '../../utils/formatters';

export type TipoDocumentoImpresso =
  | 'RECEITA'
  | 'ATESTADO'
  | 'SOLICITACAO_EXAMES'
  | 'RELATORIO_CLINICO'
  | 'RELATORIO_UNIDADE';

interface PrintableDocumentModalProps {
  open: boolean;
  onClose: () => void;
  tipoInicial?: TipoDocumentoImpresso;
  profissional: MeResponse;
  paciente?: PacienteResponse | null;
  registros?: RegistroResponse[];
  sinais?: SinalHistoricoResponse[];
  tituloReceitaInicial?: string;
  detalheReceitaInicial?: string;
  resumoUnidadeTexto?: string;
}

export const PrintableDocumentModal: React.FC<PrintableDocumentModalProps> = ({
  open,
  onClose,
  tipoInicial = 'RECEITA',
  profissional,
  paciente,
  registros = [],
  sinais = [],
  tituloReceitaInicial = '',
  detalheReceitaInicial = '',
  resumoUnidadeTexto = '',
}) => {
  const [tipo, setTipo] = useState<TipoDocumentoImpresso>(tipoInicial);
  const [titulo, setTitulo] = useState(tituloReceitaInicial);
  const [conteudo, setConteudo] = useState(detalheReceitaInicial);
  const [diasAtestado, setDiasAtestado] = useState('2');
  const [cidOpcional, setCidOpcional] = useState('');

  React.useEffect(() => {
    setTipo(tipoInicial);
    setTitulo(tituloReceitaInicial);
    setConteudo(detalheReceitaInicial);
  }, [tipoInicial, tituloReceitaInicial, detalheReceitaInicial, open]);

  const imprimir = () => window.print();
  const idade = calcularIdade(paciente?.dataNascimento);
  const ultimoSinal = sinais[0];

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Gerador de Documentos e Relatórios"
      subtitle="Configure os campos e clique em Imprimir / Salvar PDF"
      maxWidth="max-w-4xl"
    >
      <div className="no-print mb-5 space-y-3 rounded-xl border border-slate-200 bg-slate-50 p-4">
        <div className="flex flex-wrap gap-2">
          {(
            [
              ['RECEITA', 'Receituário Médico'],
              ['ATESTADO', 'Atestado Médico'],
              ['SOLICITACAO_EXAMES', 'Solicitação de Exames'],
              ['RELATORIO_CLINICO', 'Relatório Clínico do Paciente'],
              ['RELATORIO_UNIDADE', 'Relatório Gerencial'],
            ] as const
          ).map(([val, label]) => (
            <button
              key={val}
              type="button"
              onClick={() => setTipo(val)}
              className={`tap-feedback rounded-lg px-3 py-1.5 text-xs font-semibold ${
                tipo === val
                  ? 'bg-[#0D5C63] text-white'
                  : 'bg-white text-slate-600 border border-slate-200 hover:bg-slate-100'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        {(tipo === 'RECEITA' || tipo === 'ATESTADO' || tipo === 'SOLICITACAO_EXAMES') && (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">
                {tipo === 'RECEITA'
                  ? 'Medicamento / Prescrição'
                  : tipo === 'SOLICITACAO_EXAMES'
                    ? 'Exame(s) solicitado(s)'
                    : 'Finalidade / Motivo'}
              </label>
              <input
                value={titulo}
                onChange={(e) => setTitulo(e.target.value)}
                placeholder={
                  tipo === 'RECEITA'
                    ? 'Ex: Losartana Potássica 50mg'
                    : tipo === 'SOLICITACAO_EXAMES'
                      ? 'Ex: Hemograma completo, Glicemia de jejum, HbA1c'
                      : 'Ex: Repouso domiciliar'
                }
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              />
            </div>
            {tipo === 'ATESTADO' ? (
              <div className="grid grid-cols-2 gap-2">
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-600">Dias de afastamento</label>
                  <input
                    value={diasAtestado}
                    onChange={(e) => setDiasAtestado(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-600">CID-10 (opcional)</label>
                  <input
                    value={cidOpcional}
                    onChange={(e) => setCidOpcional(e.target.value)}
                    placeholder="Ex: J06.9"
                    className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                  />
                </div>
              </div>
            ) : (
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-600">
                  {tipo === 'SOLICITACAO_EXAMES' ? 'Indicação clínica / Preparo' : 'Posologia / Orientações'}
                </label>
                <input
                  value={conteudo}
                  onChange={(e) => setConteudo(e.target.value)}
                  placeholder={
                    tipo === 'SOLICITACAO_EXAMES'
                      ? 'Ex: Jejum de 8 a 12 horas · Investigação metabólica'
                      : 'Tomar 1 comprimido via oral a cada 12h por 7 dias'
                  }
                  className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
                />
              </div>
            )}
          </div>
        )}

        <div className="flex justify-end">
          <Button variant="lime" onClick={imprimir}>
            <Printer className="h-4 w-4" />
            Imprimir / Exportar PDF
          </Button>
        </div>
      </div>

      {/* Área visualizada e impressa */}
      <div className="print-document rounded-xl border border-slate-300 bg-white p-8 text-slate-900 shadow-sm">
        <div className="flex items-start justify-between border-b-2 border-[#0D5C63] pb-4">
          <div>
            <h2 className="text-xl font-bold text-[#08474D]">+saúde — Unidade Integrada</h2>
            <p className="text-xs text-slate-500">Prontuário Eletrônico Padrão SUS · Documento Oficial</p>
          </div>
          <div className="text-right text-xs text-slate-600">
            <p className="font-semibold">Emitido em {formatarDataHora(new Date().toISOString())}</p>
            <p>{profissional.nomeExibicao || profissional.login}</p>
            {profissional.registroProfissional && <p>{profissional.registroProfissional}</p>}
          </div>
        </div>

        {paciente && tipo !== 'RELATORIO_UNIDADE' && (
          <div className="mt-4 rounded-lg bg-slate-50 p-3.5 text-xs">
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
              <div>
                <span className="font-semibold text-slate-500">Paciente:</span>{' '}
                <span className="font-bold text-slate-900">{paciente.nomeSocial || paciente.nome}</span>
              </div>
              <div>
                <span className="font-semibold text-slate-500">Nascimento:</span>{' '}
                {formatarData(paciente.dataNascimento)} {idade !== null ? `(${idade} anos)` : ''}
              </div>
              <div>
                <span className="font-semibold text-slate-500">CPF / CNS:</span>{' '}
                {paciente.cpf || '—'} / {paciente.cns || '—'}
              </div>
              <div>
                <span className="font-semibold text-slate-500">Tipo Sanguíneo:</span>{' '}
                {paciente.tipoSanguineo || 'Não informado'}
              </div>
              <div className="col-span-2">
                <span className="font-semibold text-red-700">Alergias declaradas:</span>{' '}
                <span className="font-semibold text-red-800">{paciente.alergias || 'Nenhuma informada'}</span>
              </div>
            </div>
          </div>
        )}

        <div className="mt-6 min-h-[240px] space-y-4 text-sm leading-relaxed">
          {tipo === 'RECEITA' && (
            <>
              <h3 className="text-center text-base font-bold uppercase tracking-wider text-[#08474D]">
                Receituário Médico
              </h3>
              <div className="rounded-lg border border-slate-200 p-5">
                <p className="text-base font-bold text-slate-900">1) {titulo || 'Prescrição médica'}</p>
                <p className="mt-2 whitespace-pre-wrap text-slate-700">
                  {conteudo || 'Uso conforme orientação médica.'}
                </p>
              </div>
              {registros.filter((r) => r.tipo === 'RECEITA').length > 0 && (
                <div>
                  <p className="mb-2 text-xs font-semibold uppercase text-slate-500">
                    Receitas registradas neste prontuário
                  </p>
                  <ul className="space-y-1.5 text-xs text-slate-700">
                    {registros
                      .filter((r) => r.tipo === 'RECEITA')
                      .slice(0, 6)
                      .map((r) => (
                        <li key={r.id} className="border-b border-slate-100 pb-1">
                          <strong>{r.titulo}</strong> — {r.detalhe} ({formatarDataHora(r.criadoEm)})
                        </li>
                      ))}
                  </ul>
                </div>
              )}
            </>
          )}

          {tipo === 'SOLICITACAO_EXAMES' && (
            <>
              <h3 className="text-center text-base font-bold uppercase tracking-wider text-[#08474D]">
                Guia de Solicitação de Exames
              </h3>
              <div className="rounded-lg border border-slate-200 p-5 space-y-3">
                <div>
                  <p className="text-xs font-semibold uppercase text-slate-500">Exames Solicitados</p>
                  <p className="mt-1 text-base font-bold text-slate-900">
                    {titulo || 'Hemograma completo · Glicemia em jejum · Creatinina sérica'}
                  </p>
                </div>
                <div>
                  <p className="text-xs font-semibold uppercase text-slate-500">Indicação Clínica e Preparo</p>
                  <p className="mt-1 whitespace-pre-wrap text-slate-700">
                    {conteudo || 'Avaliação clínica ambulatorial. Comparecer com jejum conforme orientação laboratorial.'}
                  </p>
                </div>
              </div>
            </>
          )}

          {tipo === 'ATESTADO' && (
            <>
              <h3 className="text-center text-base font-bold uppercase tracking-wider text-[#08474D]">
                Atestado Médico
              </h3>
              <p className="mt-6 text-justify">
                Atesto para os devidos fins que o(a) paciente{' '}
                <strong>{paciente?.nome || '__________________________________'}</strong>{' '}
                {paciente?.cpf ? `(CPF ${paciente.cpf}) ` : ''}
                esteve sob atendimento médico nesta unidade de saúde, necessitando de{' '}
                <strong>{diasAtestado || '1'} dia(s)</strong> de afastamento de suas atividades a partir desta data.
              </p>
              {titulo && (
                <p>
                  <strong>Observação clínica:</strong> {titulo}
                </p>
              )}
              {cidOpcional && (
                <p>
                  <strong>CID-10 (com autorização expressa do paciente):</strong> {cidOpcional}
                </p>
              )}
            </>
          )}

          {tipo === 'RELATORIO_CLINICO' && (
            <>
              <h3 className="text-center text-base font-bold uppercase tracking-wider text-[#08474D]">
                Relatório Clínico Resumido
              </h3>
              <div className="grid grid-cols-1 gap-3 text-xs sm:grid-cols-2">
                <div className="rounded-lg border border-slate-200 p-3">
                  <p className="font-bold text-[#08474D]">Comorbidades & Uso Contínuo</p>
                  <p className="mt-1">Comorbidades: {paciente?.comorbidades || 'Nenhuma'}</p>
                  <p>Medicações: {paciente?.medicamentosUsoContinuo || 'Nenhuma informada'}</p>
                </div>
                <div className="rounded-lg border border-slate-200 p-3">
                  <p className="font-bold text-[#08474D]">Últimos Sinais Vitais</p>
                  {ultimoSinal ? (
                    <p className="mt-1">
                      FC {ultimoSinal.frequenciaCardiaca ?? '—'} bpm · SpO₂ {ultimoSinal.saturacaoO2 ?? '—'}% ·
                      Temp {ultimoSinal.temperaturaC ?? '—'}°C · PA {ultimoSinal.pressaoSistolica ?? '—'}/
                      {ultimoSinal.pressaoDiastolica ?? '—'} mmHg · IMC {ultimoSinal.imc ?? '—'}
                    </p>
                  ) : (
                    <p className="mt-1 text-slate-500">Sem leituras registradas.</p>
                  )}
                </div>
              </div>
              <div>
                <p className="mb-2 text-xs font-bold uppercase text-slate-500">Histórico Recente</p>
                <div className="space-y-2 text-xs">
                  {registros.slice(0, 8).map((r) => (
                    <div key={r.id} className="rounded border border-slate-200 p-2">
                      <span className="font-bold text-[#0D5C63]">[{formatarTipoRegistro(r.tipo)}]</span>{' '}
                      <strong>{r.titulo}</strong> — {r.detalhe} ({formatarDataHora(r.criadoEm)})
                    </div>
                  ))}
                </div>
              </div>
            </>
          )}

          {tipo === 'RELATORIO_UNIDADE' && (
            <>
              <h3 className="text-center text-base font-bold uppercase tracking-wider text-[#08474D]">
                Relatório Gerencial da Unidade
              </h3>
              <pre className="whitespace-pre-wrap rounded-lg border border-slate-200 bg-slate-50 p-4 font-sans text-xs text-slate-700">
                {resumoUnidadeTexto || 'Relatório consolidado dos atendimentos e agendamentos ativos na unidade.'}
              </pre>
            </>
          )}
        </div>

        <div className="mt-12 border-t border-slate-300 pt-4 text-center text-xs text-slate-600">
          <div className="mx-auto mb-1 w-64 border-b border-slate-400" />
          <p className="font-semibold text-slate-800">{profissional.nomeExibicao || profissional.login}</p>
          <p>
            {profissional.especialidade || formatarPerfil(profissional.perfil)}
            {profissional.registroProfissional ? ` · ${profissional.registroProfissional}` : ''}
          </p>
        </div>
      </div>
    </Modal>
  );
};
