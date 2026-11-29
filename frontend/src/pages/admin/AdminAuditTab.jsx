import { useCallback } from 'react'
import LoadMoreTrigger from '../../components/common/LoadMoreTrigger.jsx'
import { usePaginatedPosts } from '../../hooks/usePaginatedPosts.js'
import { getAuditLogs } from '../../services/adminService.js'

// Nome de cada ação registrada pelo AuditAspect do backend.
const actionLabels = {
  ALTERAR_PAPEL_USUARIO: 'Alterou o papel de um usuário',
  ALTERAR_STATUS_USUARIO: 'Alterou o status de um usuário',
  EXCLUIR_USUARIO: 'Excluiu um usuário',
  EXCLUIR_PROPRIA_CONTA: 'Excluiu a própria conta',
  EXPORTAR_USUARIOS_CSV: 'Exportou os usuários (CSV)',
  EXPORTAR_DENUNCIAS_CSV: 'Exportou as denúncias (CSV)',
  EXPORTAR_USUARIOS_PDF: 'Exportou os usuários (PDF)',
  EXPORTAR_DENUNCIAS_PDF: 'Exportou as denúncias (PDF)',
  CRIAR_FAQ: 'Criou uma pergunta do FAQ',
  EDITAR_FAQ: 'Editou uma pergunta do FAQ',
  EXCLUIR_FAQ: 'Excluiu uma pergunta do FAQ',
  RESPONDER_TICKET: 'Respondeu um ticket',
  FECHAR_TICKET: 'Fechou um ticket',
  ANALISAR_DENUNCIA: 'Analisou uma denúncia',
  EXCLUIR_DUVIDA: 'Excluiu uma dúvida',
  EXCLUIR_RESPOSTA: 'Excluiu uma resposta',
  EXCLUIR_COMENTARIO: 'Excluiu um comentário',
}

const targetLabels = {
  USUARIO: 'Usuário',
  FAQ: 'FAQ',
  TICKET: 'Ticket',
  DENUNCIA: 'Denúncia',
  DUVIDA: 'Dúvida',
  RESPOSTA: 'Resposta',
  COMENTARIO: 'Comentário',
}

function formatDate(value) {
  return new Date(value).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'medium' })
}

// Registro de auditoria: quem fez cada ação sensível, sobre o quê, quando e
// se deu certo. Gravado no backend por um aspecto (POA), sem código de
// auditoria nas telas nem nos controllers.
function AdminAuditTab() {
  const fetchPage = useCallback((page) => getAuditLogs(page), [])
  const {
    posts: logs,
    isLoading,
    error,
    hasMore,
    loadMore,
    retry,
  } = usePaginatedPosts(fetchPage, 'Não foi possível carregar a auditoria.')

  if (isLoading && logs.length === 0) {
    return (
      <p role="status" className="py-16 text-center text-lg font-semibold text-companion-muted">
        Carregando auditoria...
      </p>
    )
  }

  return (
    <section aria-label="Auditoria">
      <p className="mb-4 text-sm text-companion-muted">
        Ações sensíveis feitas no Companion (alterar contas, excluir conteúdo, exportar dados),
        incluindo as que falharam.
      </p>

      {logs.length === 0 && !error ? (
        <p role="status" className="py-16 text-center text-lg font-semibold text-companion-muted">
          Nenhuma ação registrada ainda.
        </p>
      ) : (
        <ul className="overflow-hidden rounded-2xl border border-companion-border/70 bg-companion-surface shadow-sm">
          {logs.map((log) => (
            <li key={log.id} className="border-b border-companion-border/70 px-5 py-4 last:border-b-0">
              <AuditEntry log={log} />
            </li>
          ))}
        </ul>
      )}

      {error ? (
        <div role="alert" className="mt-4 flex flex-col items-center gap-3 py-4 text-center">
          <p className="text-sm font-semibold text-red-700">{error}</p>
          <button
            type="button"
            onClick={retry}
            className="rounded-xl bg-companion-orange px-4 py-2 text-sm font-bold text-white transition hover:bg-companion-orange-hover"
          >
            Tentar de novo
          </button>
        </div>
      ) : (
        hasMore &&
        logs.length > 0 && (
          <LoadMoreTrigger onLoadMore={loadMore} isLoading={isLoading} label="Carregar mais registros" />
        )
      )}
    </section>
  )
}

function AuditEntry({ log }) {
  const who = log.actor ? `${log.actor.name ?? 'Usuário'}${log.actor.username ? ` (@${log.actor.username})` : ''}` : 'Sem login'
  const target = log.targetType
    ? `${targetLabels[log.targetType] ?? log.targetType}${log.targetId != null ? ` #${log.targetId}` : ''}${
        log.targetUsername ? ` - @${log.targetUsername}` : ''
      }`
    : null

  return (
    <div className="flex flex-wrap items-start gap-x-4 gap-y-1">
      <span
        className={`mt-0.5 inline-flex items-center gap-1 rounded-md px-2 py-0.5 text-xs font-bold ${
          log.success ? 'bg-green-600/10 text-green-700' : 'bg-red-600/10 text-red-700'
        }`}
      >
        <i className={`bi ${log.success ? 'bi-check-lg' : 'bi-x-lg'}`} aria-hidden="true" />
        {log.success ? 'Concluída' : 'Falhou'}
      </span>

      <div className="min-w-0 flex-1">
        <p className="text-sm text-companion-text">
          <span className="font-bold">{who}</span> · {actionLabels[log.action] ?? log.action}
          {target && <span className="text-companion-muted"> · {target}</span>}
        </p>
        {log.details && (
          <p className="mt-1 break-words font-mono text-xs text-companion-muted">{log.details}</p>
        )}
        {!log.success && log.error && (
          <p className="mt-1 break-words text-xs text-red-700">{log.error}</p>
        )}
      </div>

      <time dateTime={log.createdAt} className="text-xs text-companion-muted">
        {formatDate(log.createdAt)} · {log.durationMs} ms
      </time>
    </div>
  )
}

export default AdminAuditTab
