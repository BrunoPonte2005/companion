import { useState } from 'react'
import { Link, useOutletContext } from 'react-router'
import LoadMoreTrigger from '../../components/common/LoadMoreTrigger.jsx'
import { usePaginatedPosts } from '../../hooks/usePaginatedPosts.js'
import { useToast } from '../../hooks/useToast.js'
import { getApiErrorMessage } from '../../services/apiError.js'
import {
  getNotifications,
  markAllNotificationsRead,
  markNotificationRead,
} from '../../services/notificationService.js'
import { rememberUserName } from '../../services/userNames.js'

// Texto e ícone de cada tipo de notificação (o backend manda só o tipo).
const notificationKinds = {
  POST_ANSWERED: { icon: 'bi-chat-left-text-fill', text: 'respondeu sua dúvida' },
  REPLY_COMMENTED: { icon: 'bi-chat-dots-fill', text: 'comentou na sua resposta em' },
  POST_LIKED: { icon: 'bi-heart-fill', text: 'curtiu sua dúvida' },
  USER_FOLLOWED: { icon: 'bi-person-plus-fill', text: 'começou a seguir você' },
}

function initials(name = '') {
  return name
    .split(' ')
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
}

function formatRelativeTime(dateValue) {
  const elapsedMinutes = Math.max(
    1,
    Math.floor((Date.now() - new Date(dateValue).getTime()) / 60000),
  )
  if (elapsedMinutes < 60) return `há ${elapsedMinutes} min`
  const elapsedHours = Math.floor(elapsedMinutes / 60)
  if (elapsedHours < 24) return `${elapsedHours}h atrás`
  return `${Math.floor(elapsedHours / 24)}d atrás`
}

// Para onde a notificação leva: a dúvida (em janela por cima da lista) ou o
// perfil de quem passou a seguir.
function notificationTarget(notification) {
  if (notification.postId != null) {
    return { to: `?duvida=${notification.postId}`, state: { postModal: true } }
  }
  return { to: `/feed/users/${notification.actor.id}`, state: undefined }
}

// Avisos de quem está logado: respostas, comentários, curtidas e novos
// seguidores. São gerados pelo backend a partir dos eventos do RabbitMQ.
function NotificationsPage() {
  const { onNotificationsChanged } = useOutletContext()
  const showToast = useToast()
  const {
    posts: notifications,
    isLoading,
    error,
    hasMore,
    loadMore,
    retry,
  } = usePaginatedPosts(getNotifications, 'Não foi possível carregar as notificações.')
  // Lidas nesta tela (a lista vinda do servidor não é recarregada).
  const [readIds, setReadIds] = useState(() => new Set())
  const [allRead, setAllRead] = useState(false)
  const [isMarkingAll, setIsMarkingAll] = useState(false)

  const isRead = (notification) => allRead || notification.read || readIds.has(notification.id)
  const hasUnread = notifications.some((notification) => !isRead(notification))
  const isFirstLoad = isLoading && notifications.length === 0

  function handleOpen(notification) {
    rememberUserName(notification.actor)
    if (isRead(notification)) return
    setReadIds((current) => new Set(current).add(notification.id))
    markNotificationRead(notification.id)
      .then(() => onNotificationsChanged?.())
      // Se falhar, ela só volta a aparecer como não lida depois.
      .catch(() => {})
  }

  async function handleMarkAll() {
    setIsMarkingAll(true)
    try {
      await markAllNotificationsRead()
      setAllRead(true)
      onNotificationsChanged?.()
    } catch (markError) {
      showToast(getApiErrorMessage(markError, 'Não foi possível marcar as notificações.'), {
        type: 'error',
      })
    } finally {
      setIsMarkingAll(false)
    }
  }

  return (
    <section aria-labelledby="notifications-title">
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <h1
          id="notifications-title"
          className="text-2xl font-bold tracking-tight text-companion-text sm:text-3xl"
        >
          Notificações
        </h1>
        {hasUnread && (
          <button
            type="button"
            onClick={handleMarkAll}
            disabled={isMarkingAll}
            className="inline-flex items-center gap-2 rounded-xl border border-companion-border bg-companion-panel px-4 py-2 text-sm font-bold text-companion-text transition hover:bg-companion-orange/5 disabled:opacity-60"
          >
            <i className="bi bi-check2-all" aria-hidden="true" />
            Marcar todas como lidas
          </button>
        )}
      </div>

      {isFirstLoad ? (
        <p role="status" className="py-16 text-center text-lg font-semibold text-companion-muted">
          Carregando notificações...
        </p>
      ) : notifications.length === 0 && !error ? (
        <div role="status" className="flex flex-col items-center gap-3 py-16 text-center">
          <i className="bi bi-bell text-4xl text-companion-muted" aria-hidden="true" />
          <p className="text-lg font-semibold text-companion-muted">Nenhuma notificação por enquanto.</p>
          <p className="max-w-sm text-sm text-companion-muted">
            Quando alguém responder, curtir suas dúvidas ou começar a seguir você, o aviso aparece aqui.
          </p>
        </div>
      ) : (
        <ul className="overflow-hidden rounded-2xl border border-companion-border/70 bg-companion-surface shadow-sm">
          {notifications.map((notification) => (
            <li key={notification.id} className="border-b border-companion-border/70 last:border-b-0">
              <NotificationItem
                notification={notification}
                read={isRead(notification)}
                onOpen={handleOpen}
              />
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
        notifications.length > 0 && (
          <LoadMoreTrigger onLoadMore={loadMore} isLoading={isLoading} label="Carregar mais notificações" />
        )
      )}
    </section>
  )
}

function NotificationItem({ notification, read, onOpen }) {
  const kind = notificationKinds[notification.type] ?? { icon: 'bi-bell-fill', text: '' }
  const { actor } = notification
  const target = notificationTarget(notification)

  return (
    <Link
      to={target.to}
      state={target.state}
      onClick={() => onOpen(notification)}
      className={`flex items-start gap-4 px-5 py-4 transition-colors hover:bg-companion-orange/5 focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-companion-orange ${
        read ? '' : 'bg-companion-orange/5'
      }`}
    >
      <span className="relative shrink-0">
        {actor.avatarUrl ? (
          <img src={actor.avatarUrl} alt="" className="size-11 rounded-full object-cover" />
        ) : (
          <span
            aria-hidden="true"
            className="grid size-11 place-items-center rounded-full bg-companion-orange/10 text-sm font-bold text-companion-brand"
          >
            {initials(actor.name)}
          </span>
        )}
        <span
          aria-hidden="true"
          className="absolute -bottom-1 -right-1 grid size-6 place-items-center rounded-full border-2 border-companion-surface bg-companion-orange text-[0.7rem] text-white"
        >
          <i className={`bi ${kind.icon}`} />
        </span>
      </span>

      <span className="min-w-0 flex-1">
        <span className="block text-sm text-companion-text">
          <span className="font-bold">{actor.name ?? 'Alguém'}</span> {kind.text}
          {notification.postTitle && (
            <>
              {' '}
              <span className="font-semibold">“{notification.postTitle}”</span>
            </>
          )}
        </span>
        <time dateTime={notification.createdAt} className="mt-1 block text-xs text-companion-muted">
          {formatRelativeTime(notification.createdAt)}
        </time>
      </span>

      {!read && (
        <span className="mt-2 size-2.5 shrink-0 rounded-full bg-companion-orange">
          <span className="sr-only">Não lida</span>
        </span>
      )}
    </Link>
  )
}

export default NotificationsPage
