import { useCallback, useEffect, useState } from 'react'
import { getUnreadNotificationCount } from '../services/notificationService.js'

// Quantidade de notificações não lidas, para o aviso na navegação. Atualiza a
// cada 30 segundos e quando a aba volta a ficar visível; refresh() força a
// atualização (ex.: depois de marcar como lida).
export function useUnreadNotifications(enabled) {
  const [count, setCount] = useState(0)

  const refresh = useCallback(async () => {
    if (!enabled) return
    try {
      setCount(await getUnreadNotificationCount())
    } catch {
      // Sem o número, o aviso só não aparece.
    }
  }, [enabled])

  useEffect(() => {
    if (!enabled) return undefined
    refresh()
    const timer = window.setInterval(refresh, 30000)
    function handleVisibility() {
      if (document.visibilityState === 'visible') refresh()
    }
    document.addEventListener('visibilitychange', handleVisibility)
    return () => {
      window.clearInterval(timer)
      document.removeEventListener('visibilitychange', handleVisibility)
    }
  }, [enabled, refresh])

  return { count: enabled ? count : 0, refresh }
}
