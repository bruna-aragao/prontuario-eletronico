const GRUPOS_CRUZADOS: Record<string, string[]> = {
  penicilina: ['penicilina', 'amoxicilina', 'ampicilina', 'benzilpenicilina', 'piperacilina', 'cefalexina', 'ceftriaxona'],
  amoxicilina: ['penicilina', 'amoxicilina', 'ampicilina', 'clavulanato'],
  dipirona: ['dipirona', 'metamizol', 'novalgina', 'lisador', 'neosaldina', 'buscopan composto'],
  sulfa: ['sulfa', 'sulfametoxazol', 'bactrim', 'sulfadiazina', 'trimetoprima'],
  contraste: ['contraste', 'iodo', 'iodado'],
  aine: ['ibuprofeno', 'diclofenaco', 'nimesulida', 'cetoprofeno', 'naproxeno', 'aas', 'aspirina'],
};

function normalizar(texto: string): string {
  return texto
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
}

/** Detecta conflito direto ou reação cruzada entre as alergias do paciente e a prescrição digitada. */
export function detectarConflitoAlergia(
  alergiasPaciente: string | null | undefined,
  tituloReceita: string,
  detalheReceita: string,
): string[] {
  if (!alergiasPaciente || !alergiasPaciente.trim()) return [];
  const textoPrescricao = normalizar(`${tituloReceita} ${detalheReceita}`);
  if (!textoPrescricao.trim()) return [];

  const tokensAlergia = alergiasPaciente
    .split(/[,;.\n/]+/)
    .map((t) => normalizar(t).trim())
    .filter((t) => t.length >= 3);

  const avisos: string[] = [];
  for (const alergia of tokensAlergia) {
    if (textoPrescricao.includes(alergia)) {
      avisos.push(`Correspondência direta com alergia registrada: "${alergia}"`);
      continue;
    }
    for (const [chave, relacionados] of Object.entries(GRUPOS_CRUZADOS)) {
      if (alergia.includes(chave)) {
        const achado = relacionados.find((med) => textoPrescricao.includes(med));
        if (achado) {
          avisos.push(`Risco de reação cruzada (${alergia} ↔ ${achado})`);
        }
      }
    }
  }
  return Array.from(new Set(avisos));
}
