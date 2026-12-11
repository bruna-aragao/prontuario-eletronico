import React, { useState } from 'react';
import { MapPin, Search } from 'lucide-react';
import { api, ApiError, buscarEnderecoPorCep } from '../../services/api';
import type { PacientePayload, PacienteResponse } from '../../types';
import { Modal } from '../molecules/Modal';
import { Button } from '../atoms/Button';

interface PacienteSusModalProps {
  open: boolean;
  onClose: () => void;
  pacienteEdicao?: PacienteResponse | null;
  onSaved: (p: PacienteResponse) => void;
}

/**
 * Formulário modal em três abas (Identificação SUS, Endereço com busca de CEP e Dados Clínicos)
 * para cadastrar um novo paciente ou atualizar um cadastro existente.
 */
export const PacienteSusModal: React.FC<PacienteSusModalProps> = ({
  open,
  onClose,
  pacienteEdicao,
  onSaved,
}) => {
  const [aba, setAba] = useState<'SUS' | 'ENDERECO' | 'CLINICO'>('SUS');
  const [salvando, setSalvando] = useState(false);
  const [buscandoCep, setBuscandoCep] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  const [form, setForm] = useState<PacientePayload>({
    nome: '',
    dataNascimento: '',
    nacionalidade: 'Brasileira',
    gestante: false,
  });

  React.useEffect(() => {
    if (!open) return;
    setErro(null);
    setAba('SUS');
    if (pacienteEdicao) {
      setForm({
        nome: pacienteEdicao.nome,
        dataNascimento: pacienteEdicao.dataNascimento,
        usuario: pacienteEdicao.usuario,
        email: pacienteEdicao.email ?? '',
        telefone: pacienteEdicao.telefone ?? '',
        tipoSanguineo: pacienteEdicao.tipoSanguineo ?? '',
        alergias: pacienteEdicao.alergias ?? '',
        comorbidades: pacienteEdicao.comorbidades ?? '',
        contatoEmergencia: pacienteEdicao.contatoEmergencia ?? '',
        endereco: pacienteEdicao.endereco ?? '',
        nomeSocial: pacienteEdicao.nomeSocial ?? '',
        cpf: pacienteEdicao.cpf ?? '',
        cns: pacienteEdicao.cns ?? '',
        sexoBiologico: pacienteEdicao.sexoBiologico ?? '',
        identidadeGenero: pacienteEdicao.identidadeGenero ?? '',
        racaCor: pacienteEdicao.racaCor ?? '',
        nomeMae: pacienteEdicao.nomeMae ?? '',
        nomePai: pacienteEdicao.nomePai ?? '',
        nacionalidade: pacienteEdicao.nacionalidade ?? 'Brasileira',
        naturalidade: pacienteEdicao.naturalidade ?? '',
        cep: pacienteEdicao.cep ?? '',
        logradouro: pacienteEdicao.logradouro ?? '',
        numero: pacienteEdicao.numero ?? '',
        complemento: pacienteEdicao.complemento ?? '',
        bairro: pacienteEdicao.bairro ?? '',
        municipio: pacienteEdicao.municipio ?? '',
        uf: pacienteEdicao.uf ?? '',
        medicamentosUsoContinuo: pacienteEdicao.medicamentosUsoContinuo ?? '',
        gestante: pacienteEdicao.gestante ?? false,
        deficiencia: pacienteEdicao.deficiencia ?? '',
      });
    } else {
      setForm({ nome: '', dataNascimento: '', nacionalidade: 'Brasileira', gestante: false });
    }
  }, [open, pacienteEdicao]);

  const set = <K extends keyof PacientePayload>(k: K, v: PacientePayload[K]) =>
    setForm((prev) => ({ ...prev, [k]: v }));

  const handleCep = async () => {
    if (!form.cep) return;
    setBuscandoCep(true);
    const data = await buscarEnderecoPorCep(form.cep);
    setBuscandoCep(false);
    if (!data) {
      setErro('CEP não encontrado ou serviço indisponível. Preencha manualmente.');
      return;
    }
    setErro(null);
    setForm((prev) => ({
      ...prev,
      logradouro: data.logradouro || prev.logradouro,
      bairro: data.bairro || prev.bairro,
      municipio: data.localidade || prev.municipio,
      uf: data.uf || prev.uf,
    }));
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    setSalvando(true);
    try {
      const saved = pacienteEdicao
        ? await api.atualizarPaciente(pacienteEdicao.id, form)
        : await api.criarPaciente(form);
      onSaved(saved);
      onClose();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao salvar paciente.');
    } finally {
      setSalvando(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={pacienteEdicao ? `Editar Ficha SUS — ${pacienteEdicao.nome}` : 'Novo Cadastro de Paciente (Padrão SUS)'}
      subtitle="Identificação completa, Cartão Nacional de Saúde (CNS), filiação, endereço e histórico base"
      maxWidth="max-w-3xl"
    >
      <div className="mb-4 flex flex-wrap gap-2 border-b border-slate-200 pb-3">
        {(
          [
            ['SUS', '1. Identificação SUS & Filiação'],
            ['ENDERECO', '2. Endereço & Contato'],
            ['CLINICO', '3. Dados Clínicos Iniciais'],
          ] as const
        ).map(([key, label]) => (
          <button
            key={key}
            type="button"
            onClick={() => setAba(key)}
            className={`rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
              aba === key ? 'bg-[#0D5C63] text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      {erro && <div className="mb-4 rounded-lg bg-red-50 p-3 text-xs font-medium text-red-700">{erro}</div>}

      <form onSubmit={handleSubmit} className="space-y-4">
        {aba === 'SUS' && (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">Nome completo (Registro Civil) *</label>
              <input
                required
                value={form.nome}
                onChange={(e) => set('nome', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Nome Social</label>
              <input
                value={form.nomeSocial ?? ''}
                onChange={(e) => set('nomeSocial', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Data de Nascimento *</label>
              <input
                type="date"
                required
                value={form.dataNascimento}
                onChange={(e) => set('dataNascimento', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">CPF</label>
              <input
                value={form.cpf ?? ''}
                onChange={(e) => set('cpf', e.target.value)}
                placeholder="000.000.000-00"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Cartão Nacional de Saúde (CNS)</label>
              <input
                value={form.cns ?? ''}
                onChange={(e) => set('cns', e.target.value)}
                placeholder="15 dígitos do Cartão SUS"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Sexo Biológico</label>
              <select
                value={form.sexoBiologico ?? ''}
                onChange={(e) => set('sexoBiologico', e.target.value)}
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="">Selecione...</option>
                <option value="Feminino">Feminino</option>
                <option value="Masculino">Masculino</option>
                <option value="Intersexo">Intersexo</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Identidade de Gênero</label>
              <input
                value={form.identidadeGenero ?? ''}
                onChange={(e) => set('identidadeGenero', e.target.value)}
                placeholder="Ex: Cis, Trans, Não-binário..."
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Raça / Cor (IBGE / SUS)</label>
              <select
                value={form.racaCor ?? ''}
                onChange={(e) => set('racaCor', e.target.value)}
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="">Selecione...</option>
                <option value="Branca">Branca</option>
                <option value="Preta">Preta</option>
                <option value="Parda">Parda</option>
                <option value="Amarela">Amarela</option>
                <option value="Indígena">Indígena</option>
                <option value="Não declarada">Não declarada</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Nacionalidade / Naturalidade</label>
              <div className="grid grid-cols-2 gap-2">
                <input
                  value={form.nacionalidade ?? ''}
                  onChange={(e) => set('nacionalidade', e.target.value)}
                  placeholder="Nacionalidade"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <input
                  value={form.naturalidade ?? ''}
                  onChange={(e) => set('naturalidade', e.target.value)}
                  placeholder="Cidade/UF"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Nome da Mãe</label>
              <input
                value={form.nomeMae ?? ''}
                onChange={(e) => set('nomeMae', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Nome do Pai</label>
              <input
                value={form.nomePai ?? ''}
                onChange={(e) => set('nomePai', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
        )}

        {aba === 'ENDERECO' && (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Telefone / WhatsApp</label>
              <input
                value={form.telefone ?? ''}
                onChange={(e) => set('telefone', e.target.value)}
                placeholder="(79) 99999-0000"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">E-mail</label>
              <input
                type="email"
                value={form.email ?? ''}
                onChange={(e) => set('email', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="sm:col-span-3">
              <label className="mb-1 block text-xs font-medium text-slate-700">Contato de Emergência</label>
              <input
                value={form.contatoEmergencia ?? ''}
                onChange={(e) => set('contatoEmergencia', e.target.value)}
                placeholder="Nome, parentesco e telefone"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">CEP (busca automática)</label>
              <div className="flex gap-1.5">
                <input
                  value={form.cep ?? ''}
                  onChange={(e) => set('cep', e.target.value)}
                  placeholder="49000-000"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
                <Button type="button" variant="secondary" size="sm" onClick={() => void handleCep()} loading={buscandoCep}>
                  <Search className="h-4 w-4" />
                </Button>
              </div>
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">Logradouro (Rua / Av.)</label>
              <input
                value={form.logradouro ?? ''}
                onChange={(e) => set('logradouro', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Número</label>
              <input
                value={form.numero ?? ''}
                onChange={(e) => set('numero', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Complemento</label>
              <input
                value={form.complemento ?? ''}
                onChange={(e) => set('complemento', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Bairro</label>
              <input
                value={form.bairro ?? ''}
                onChange={(e) => set('bairro', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">Município</label>
              <input
                value={form.municipio ?? ''}
                onChange={(e) => set('municipio', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">UF</label>
              <input
                maxLength={2}
                value={form.uf ?? ''}
                onChange={(e) => set('uf', e.target.value.toUpperCase())}
                placeholder="SE"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm uppercase"
              />
            </div>
            <div className="sm:col-span-3 flex items-center gap-1.5 text-[11px] text-slate-500">
              <MapPin className="h-3.5 w-3.5 text-[#0D5C63]" />
              O endereço resumido será montado automaticamente se deixado em branco.
            </div>
          </div>
        )}

        {aba === 'CLINICO' && (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Tipo Sanguíneo</label>
              <select
                value={form.tipoSanguineo ?? ''}
                onChange={(e) => set('tipoSanguineo', e.target.value)}
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="">Não informado</option>
                {['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'].map((t) => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Deficiência / Necessidade Especial</label>
              <input
                value={form.deficiencia ?? ''}
                onChange={(e) => set('deficiencia', e.target.value)}
                placeholder="Nenhuma ou especificar"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">Alergias conhecidas</label>
              <input
                value={form.alergias ?? ''}
                onChange={(e) => set('alergias', e.target.value)}
                placeholder="Ex: Dipirona, Penicilina, Contraste iodado..."
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">Comorbidades / Doenças Crônicas</label>
              <input
                value={form.comorbidades ?? ''}
                onChange={(e) => set('comorbidades', e.target.value)}
                placeholder="Ex: Hipertensão arterial, Diabetes Mellitus..."
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">Medicamentos de Uso Contínuo</label>
              <textarea
                rows={2}
                value={form.medicamentosUsoContinuo ?? ''}
                onChange={(e) => set('medicamentosUsoContinuo', e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <label className="flex items-center gap-2 text-xs font-medium text-slate-700">
              <input
                type="checkbox"
                checked={Boolean(form.gestante)}
                onChange={(e) => set('gestante', e.target.checked)}
                className="h-4 w-4 rounded border-slate-300 text-[#0D5C63]"
              />
              Gestante em acompanhamento
            </label>
          </div>
        )}

        <div className="flex justify-end gap-2 border-t border-slate-200 pt-4">
          <Button type="button" variant="ghost" onClick={onClose}>Cancelar</Button>
          <Button type="submit" loading={salvando}>
            {pacienteEdicao ? 'Salvar Alterações SUS' : 'Cadastrar Paciente'}
          </Button>
        </div>
      </form>
    </Modal>
  );
};
