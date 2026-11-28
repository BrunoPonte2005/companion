import api from '../api/api.js'

// Notificações de quem está logado. Cada item vem como
// { id, type, actor: { id, name, username, avatarUrl }, postId, postTitle,
//   replyId, createdAt, read }.
// type: 'POST_ANSWERED' | 'REPLY_COMMENTED' | 'POST_LIKED' | 'USER_FOLLOWED'.
export async function getNotifications({ page = 0, size = 20 } = {}) {
  const response = await api.get('/notifications', { params: { page, size } })
  return response.data
}

export async function getUnreadNotificationCount() {
  const response = await api.get('/notifications/unread-count')
  return response.data.count
}

export async function markNotificationRead(id) {
  await api.patch(`/notifications/${id}/read`)
}

export async function markAllNotificationsRead() {
  await api.patch('/notifications/read-all')
}
