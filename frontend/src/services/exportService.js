import api from '../api/api.js'

// Exportações em CSV e PDF da administração (só ADMIN). O arquivo vem como
// Blob e é baixado pelo navegador; precisa passar pelo axios para enviar o token.
async function download(path, params, fileName, extension) {
  const response = await api.get(path, { params, responseType: 'blob' })
  const url = URL.createObjectURL(response.data)
  const link = document.createElement('a')
  link.href = url
  link.download = `${fileName}-${new Date().toISOString().slice(0, 10)}.${extension}`
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}

export function exportUsersCsv() {
  return download('/admin/export/users.csv', undefined, 'usuarios', 'csv')
}

export function exportUsersPdf() {
  return download('/admin/export/users.pdf', undefined, 'usuarios', 'pdf')
}

// status opcional: 'PENDING' | 'RESOLVED' | 'DISMISSED'. Sem ele, exporta todas.
export function exportReportsCsv(status) {
  return download('/admin/export/reports.csv', { status }, 'denuncias', 'csv')
}

export function exportReportsPdf(status) {
  return download('/admin/export/reports.pdf', { status }, 'denuncias', 'pdf')
}
