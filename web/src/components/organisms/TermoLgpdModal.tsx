import React, { useState } from 'react';
import { api, ApiError } from '../../services/api';
import { useAuth } from '../../contexts/AuthContext';
import { Button } from '../atoms/Button';
import { Modal } from '../molecules/Modal';

/**
 * Modal exibido automaticamente no primeiro acesso de qualquer paciente ao Portal do Paciente.
 * Exige leitura resumida e aceite formal conforme a Lei Geral de Proteção de Dados (LGPD).
 */
export const TermoLgpdModal: React.FC = () => {
  const { user, refreshMe, logout } = useAuth();
  const [concorda, setConcorda] = useState(false);
  const [salvando, setSalvando] = useState(false);
  const [erro, setErro] = useState<string | null>(null);

  if (!user) return null;

  const handleAceitar = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!concorda) {
      setErro('Marque a caixa de confirmação para aceitar os termos e acessar seu portal.');
      return;
    }
    setErro(null);
    setSalvando(true);
    try {
      await api.aceitarTermoLgpd();
      await refreshMe();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível registrar seu aceite agora.');
    } finally {
      setSalvando(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F4F7F6]">
      <Modal
        open={true}
        onClose={() => {}}
        hideClose
        title="Termos de Uso e Privacidade (LGPD)"
        subtitle="Primeiro acesso ao Portal do Paciente +saúde · Lei nº 13.709/2018"
        maxWidth="max-w-2xl"
      >
        <form onSubmit={handleAceitar} className="space-y-4">
          <div className="rounded-xl border border-[#0D5C63]/20 bg-[#E6F2F3]/50 p-4 text-xs text-[#08474D]">
            <p className="flex items-center gap-2 font-bold">
              <i className="bi bi-shield-lock-fill text-sm" aria-hidden="true" />
              Proteção dos seus Dados Pessoais e Clínicos
            </p>
            <p className="mt-1 text-slate-700">
              Para proteger a sua privacidade antes de exibir exames, receitas e agendamentos, confirme a leitura das condições abaixo:
            </p>
          </div>

          <div className="max-h-44 space-y-2.5 overflow-y-auto rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs leading-relaxed text-slate-700">
            <div>
              <h4 className="font-bold text-slate-900">1. Finalidade do Tratamento (Art. 11, II, alínea &ldquo;f&rdquo;)</h4>
              <p className="mt-0.5">
                Seus dados cadastrais (CPF, Cartão SUS, endereço e contato) e clínicos (sinais vitais, alergias, receitas, atendimentos e exames) são tratados exclusivamente para atendimento médico, triagem assistencial e continuidade do cuidado na unidade.
              </p>
            </div>
            <div>
              <h4 className="font-bold text-slate-900">2. Sigilo, Criptografia e Auditoria</h4>
              <p className="mt-0.5">
                Anotações médicas sigilosas e arquivos de exames anexados são armazenados com criptografia AES-256. Todos os acessos ao seu prontuário ficam registrados em trilha de auditoria e somente profissionais autorizados visualizam suas informações.
              </p>
            </div>
            <div>
              <h4 className="font-bold text-slate-900">3. Direitos do Titular (Art. 18 da LGPD)</h4>
              <p className="mt-0.5">
                Você pode consultar seu histórico clínico liberado, conferir seus agendamentos, atualizar dados pessoais na opção <strong>Minha Conta</strong> ou solicitar revisão cadastral diretamente na recepção da unidade.
              </p>
            </div>
          </div>

          {erro && (
            <div className="animate-popIn rounded-lg border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700">
              <i className="bi bi-exclamation-triangle-fill mr-1.5" aria-hidden="true" />
              {erro}
            </div>
          )}

          <label className="flex cursor-pointer items-start gap-2.5 rounded-xl border border-slate-200 bg-white p-3.5 text-xs text-slate-700 hover:bg-slate-50">
            <input
              type="checkbox"
              checked={concorda}
              onChange={(e) => setConcorda(e.target.checked)}
              className="mt-0.5 h-4 w-4 rounded border-slate-300 text-[#0D5C63] focus:ring-[#0D5C63]"
            />
            <span>
              Declaro que li e concordo com o <strong>Termo de Uso e Política de Privacidade (LGPD)</strong> para acesso ao Portal do Paciente <strong>+saúde</strong>.
            </span>
          </label>

          <div className="flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3">
            <Button type="button" variant="ghost" onClick={logout}>
              <i className="bi bi-box-arrow-left" aria-hidden="true" />
              Sair sem aceitar
            </Button>
            <Button type="submit" loading={salvando}>
              <i className="bi bi-check2-circle" aria-hidden="true" />
              Confirmar Aceite e Acessar Portal
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
};
