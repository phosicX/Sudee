import { computed, ref } from 'vue'

import { createRequestTracker } from '@/utils/request-tracker'

/**
 * 列表页共用的分页、加载与错误状态。
 * fetchPage 接收 { page, size } 并返回 { items, total, page, size }。
 */
export function usePagedList(
  fetchPage,
  { pageSize = 10, errorMessage = '列表加载失败' } = {},
) {
  const items = ref([])
  const total = ref(0)
  const page = ref(1)
  const loading = ref(true)
  const error = ref('')
  const tracker = createRequestTracker()

  const totalPages = computed(() =>
    Math.max(1, Math.ceil(total.value / pageSize)),
  )
  const rangeText = computed(() => {
    if (total.value === 0) return '共 0 条'
    const start = (page.value - 1) * pageSize + 1
    const end = Math.min(total.value, page.value * pageSize)
    return `第 ${start}–${end} 条，共 ${total.value} 条`
  })

  async function load() {
    const token = tracker.begin()
    loading.value = true
    error.value = ''
    try {
      const result = await fetchPage({ page: page.value, size: pageSize })
      if (!tracker.isLatest(token)) return
      items.value = result.items
      total.value = result.total
    } catch (err) {
      if (!tracker.isLatest(token)) return
      error.value = err.message || errorMessage
    } finally {
      if (tracker.isLatest(token)) loading.value = false
    }
  }

  function goPage(next) {
    if (next < 1 || next > totalPages.value || next === page.value) return
    page.value = next
    return load()
  }

  function reloadFromFirstPage() {
    page.value = 1
    return load()
  }

  return {
    items,
    total,
    page,
    loading,
    error,
    totalPages,
    rangeText,
    load,
    goPage,
    reloadFromFirstPage,
  }
}
