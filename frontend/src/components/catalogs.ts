// Estrutura visual baseada em backend/docs/modelagem-dados.md.
// Não são DTOs REST: o checkout ainda não publica contratos para estes cadastros.
export interface CatalogPresentation {
  kind: 'centers' | 'resources' | 'coordinators'
  title: string
  description: string
  listTitle: string
  formTitle: string
  searchLabel: string
  columns: string[]
  fields: { key: string; label: string; type: 'text' | 'email' | 'number'; placeholder: string; hint?: string }[]
  emptyDescription: string
}

export const centersPresentation: CatalogPresentation = {
  kind: 'centers',
  title: 'Centros de apoio',
  description: 'Consulte os pontos de apoio e organize o cadastro dos centros da rede.',
  listTitle: 'Centros da rede',
  formTitle: 'Cadastrar centro',
  searchLabel: 'Buscar por nome ou região',
  columns: ['Nome do centro', 'Região'],
  fields: [
    { key: 'name', label: 'Nome do centro', type: 'text', placeholder: 'Nome do ponto de apoio' },
    { key: 'region', label: 'Região', type: 'text', placeholder: 'Região atendida pelo centro' },
  ],
  emptyDescription: 'Os centros serão exibidos aqui quando a consulta estiver disponível.',
}

export const resourcesPresentation: CatalogPresentation = {
  kind: 'resources',
  title: 'Recursos',
  description: 'Organize os tipos de recursos utilizados no abastecimento dos centros de apoio.',
  listTitle: 'Catálogo de recursos',
  formTitle: 'Cadastrar recurso',
  searchLabel: 'Buscar por nome ou unidade',
  columns: ['Nome do recurso', 'Unidade', 'Peso estimado por unidade'],
  fields: [
    { key: 'name', label: 'Nome do recurso', type: 'text', placeholder: 'Nome do item de abastecimento' },
    { key: 'unit', label: 'Unidade', type: 'text', placeholder: 'Unidade de medida' },
    { key: 'estimated_unit_weight_kg', label: 'Peso estimado por unidade (kg)', type: 'number', placeholder: 'Peso em quilogramas', hint: 'Usado no planejamento da capacidade de transporte.' },
  ],
  emptyDescription: 'Os recursos serão exibidos aqui quando a consulta estiver disponível.',
}

export const coordinatorsPresentation: CatalogPresentation = {
  kind: 'coordinators',
  title: 'Coordenadores',
  description: 'Consulte os responsáveis pela coordenação das operações da rede.',
  listTitle: 'Coordenadores da rede',
  formTitle: 'Cadastrar coordenador',
  searchLabel: 'Buscar por nome ou e-mail',
  columns: ['Nome', 'E-mail'],
  fields: [
    { key: 'name', label: 'Nome', type: 'text', placeholder: 'Nome do coordenador' },
    { key: 'email', label: 'E-mail', type: 'email', placeholder: 'E-mail de contato' },
  ],
  emptyDescription: 'Os coordenadores serão exibidos aqui quando a consulta estiver disponível.',
}
