<script setup>
import { computed, onMounted, ref } from 'vue'

import { adminApi } from '@/api/admin'
import StatusBadge from '@/components/StatusBadge.vue'
import { RIDER_STATUS_OPTIONS } from '@/utils/format'
import { createRequestTracker } from '@/utils/request-tracker'

const PAGE_SIZE = 10

const riderStatus = ref('PENDING')
const page = ref(1)
const data = ref({ items: [], total: 0, page: 1, size: PAGE_SIZE })
const loading = ref(true)
const error = ref('')
const actionError = ref('')
const actionMessage = ref('')
const actingId = ref(null)
const tracker = createRequestTracker()

const totalPages = computed(() =>
  Math.max(1, Math.ceil(data.value.total / PAGE_SIZE)),
)
const rangeText = computed(() => {
  if (data.value.total === 0) return '共 0 条'
  const start = (page.value - 1) * PAGE_SIZE + 1
  const end = Math.min(data.value.total, page.value * PAGE_SIZE)
  return `第 ${start}–${end} 条，共 ${data.value.total} 条`
})

async function load() {
  const token = tracker.begin()
  loading.value = true
  error.value = ''
  try {
    const params = {
      role: 'RIDER',
      page: page.value,
      size: PAGE_SIZE,
    }
    if (riderStatus.value) params.riderStatus = riderStatus.value
    const result = await adminApi.listUsers(params)
    if (!tracker.isLatest(token)) return
    data.value = result
  } catch (err) {
    if (!tracker.isLatest(token)) return
    error.value = err.message || '骑手列表加载失败'
  } finally {
    if (tracker.isLatest(token)) loading.value = false
  }
}

function onFilterChange() {
  page.value = 1
  load()
}

async function review(user, decision) {
  actionError.value = ''
  actionMessage.value = ''
  actingId.value = user.id
  try {
    await adminApi.reviewRider(user.id, { decision })
    actionMessage.value =
      decision === 'APPROVED'
        ? `已通过骑手 ${user.nickname} 的审核`
        : `已拒绝骑手 ${user.nickname} 的审核申请`
    await load()
  } catch (err) {
    actionError.value = err.message || '审核失败'
  } finally {
    actingId.value = null
  }
}

function goPage(next) {
  if (next < 1 || next > totalPages.value || next === page.value) return
  page.value = next
  load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <h1 class="page-title">骑手审核</h1>
        <p class="page-subtitle">
          审核待审核骑手；通过后骑手即可进入订单大厅抢单。
        </p>
      </div>
      <button
        class="btn btn-secondary btn-sm"
        type="button"
        :disabled="loading"
        @click="load"
      >
        刷新
      </button>
    </div>

    <p v-if="actionMessage" class="alert alert-success" role="status">
      {{ actionMessage }}
    </p>
    <p v-if="actionError" class="alert alert-error" role="alert">
      {{ actionError }}
    </p>

    <section class="card" style="margin-top: 16px">
      <div
        class="btn-row"
        style="justify-content: space-between; align-items: flex-end; margin-bottom: 14px"
      >
        <div class="field" style="flex: 1 1 190px; max-width: 260px">
          <label for="rider-review-status-filter">审核状态</label>
          <select
            id="rider-review-status-filter"
            v-model="riderStatus"
            class="select"
            @change="onFilterChange"
          >
            <option value="">全部骑手</option>
            <option
              v-for="option in RIDER_STATUS_OPTIONS"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </option>
          </select>
        </div>
      </div>

      <p v-if="loading" class="muted">骑手列表加载中…</p>
      <div v-else-if="error" class="alert alert-error" role="alert">
        {{ error }}
        <button class="btn btn-secondary btn-sm" type="button" @click="load">
          重试
        </button>
      </div>
      <div v-else-if="data.items.length === 0" class="empty">
        <div class="empty-title">暂无符合条件的骑手</div>
        <p>可以调整审核状态筛选，或稍后刷新。</p>
      </div>
      <template v-else>
        <div class="list">
          <article v-for="user in data.items" :key="user.id" class="card">
            <div class="user-card-head">
              <div>
                <div class="strong">{{ user.nickname }}</div>
                <div class="muted small">{{ user.phone }}</div>
              </div>
              <div class="badge-row">
                <StatusBadge kind="rider" :value="user.riderStatus" />
                <StatusBadge kind="user" :value="user.status" />
              </div>
            </div>
            <div class="muted small" style="margin-top: 8px">
              注册时间 {{ user.createdAt }}
            </div>
            <div
              v-if="user.riderStatus === 'PENDING'"
              class="btn-row"
              style="margin-top: 12px"
            >
              <button
                class="btn btn-primary"
                type="button"
                :disabled="actingId === user.id"
                @click="review(user, 'APPROVED')"
              >
                {{ actingId === user.id ? '处理中…' : '通过审核' }}
              </button>
              <button
                class="btn btn-danger"
                type="button"
                :disabled="actingId === user.id"
                @click="review(user, 'REJECTED')"
              >
                拒绝
              </button>
            </div>
            <p v-else class="muted small" style="margin-top: 10px">
              该骑手已审核，无需再次操作。
            </p>
          </article>
        </div>

        <div class="pagination">
          <span>{{ rangeText }} · 第 {{ page }} / {{ totalPages }} 页</span>
          <div class="pagination-actions">
            <button
              class="btn btn-secondary btn-sm"
              type="button"
              :disabled="page <= 1 || loading"
              @click="goPage(page - 1)"
            >
              上一页
            </button>
            <button
              class="btn btn-secondary btn-sm"
              type="button"
              :disabled="page >= totalPages || loading"
              @click="goPage(page + 1)"
            >
              下一页
            </button>
          </div>
        </div>
      </template>
    </section>
  </div>
</template>
