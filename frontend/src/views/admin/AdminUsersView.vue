<script setup>
import { computed, onMounted, reactive, ref } from 'vue'

import { adminApi } from '@/api/admin'
import StatusBadge from '@/components/StatusBadge.vue'
import {
  RIDER_STATUS_OPTIONS,
  ROLE_OPTIONS,
  USER_STATUS_OPTIONS,
} from '@/utils/format'
import { createRequestTracker } from '@/utils/request-tracker'

const PAGE_SIZE = 10

const filters = reactive({
  role: '',
  status: '',
  riderStatus: '',
  keyword: '',
})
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
    const params = { page: page.value, size: PAGE_SIZE }
    if (filters.role) params.role = filters.role
    if (filters.status) params.status = filters.status
    if (filters.riderStatus) params.riderStatus = filters.riderStatus
    const keyword = filters.keyword.trim()
    if (keyword) params.keyword = keyword
    const result = await adminApi.listUsers(params)
    if (!tracker.isLatest(token)) return
    data.value = result
  } catch (err) {
    if (!tracker.isLatest(token)) return
    error.value = err.message || '用户列表加载失败'
  } finally {
    if (tracker.isLatest(token)) loading.value = false
  }
}

function applyFilters() {
  page.value = 1
  load()
}

function resetFilters() {
  filters.role = ''
  filters.status = ''
  filters.riderStatus = ''
  filters.keyword = ''
  page.value = 1
  load()
}

async function toggleStatus(user) {
  actionError.value = ''
  actionMessage.value = ''
  const nextStatus = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  actingId.value = user.id
  try {
    await adminApi.updateUserStatus(user.id, { status: nextStatus })
    actionMessage.value =
      nextStatus === 'DISABLED'
        ? `已禁用账号 ${user.nickname}`
        : `已启用账号 ${user.nickname}`
    await load()
  } catch (err) {
    actionError.value = err.message || '账号状态更新失败'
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
        <h1 class="page-title">用户管理</h1>
        <p class="page-subtitle">
          筛选寄件人、骑手与管理员账号，启用或禁用非管理员账号。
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
      <form class="filter-grid" @submit.prevent="applyFilters">
        <div class="field">
          <label for="user-role-filter">角色</label>
          <select id="user-role-filter" v-model="filters.role" class="select">
            <option value="">全部角色</option>
            <option
              v-for="option in ROLE_OPTIONS"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </option>
          </select>
        </div>
        <div class="field">
          <label for="user-status-filter">账号状态</label>
          <select id="user-status-filter" v-model="filters.status" class="select">
            <option value="">全部状态</option>
            <option
              v-for="option in USER_STATUS_OPTIONS"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </option>
          </select>
        </div>
        <div class="field">
          <label for="user-rider-status-filter">骑手审核状态</label>
          <select
            id="user-rider-status-filter"
            v-model="filters.riderStatus"
            class="select"
          >
            <option value="">全部审核状态</option>
            <option
              v-for="option in RIDER_STATUS_OPTIONS"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </option>
          </select>
        </div>
        <div class="field">
          <label for="user-keyword-filter">关键词</label>
          <input
            id="user-keyword-filter"
            v-model="filters.keyword"
            class="input"
            type="text"
            maxlength="50"
            placeholder="手机号或昵称"
          />
        </div>
        <div class="field-full btn-row">
          <button class="btn btn-primary" type="submit" :disabled="loading">
            查询
          </button>
          <button
            class="btn btn-secondary"
            type="button"
            :disabled="loading"
            @click="resetFilters"
          >
            重置
          </button>
        </div>
      </form>
    </section>

    <section class="card">
      <p v-if="loading" class="muted">用户列表加载中…</p>
      <div v-else-if="error" class="alert alert-error" role="alert">
        {{ error }}
        <button class="btn btn-secondary btn-sm" type="button" @click="load">
          重试
        </button>
      </div>
      <div v-else-if="data.items.length === 0" class="empty">
        <div class="empty-title">暂无符合条件的账号</div>
        <p>可以调整筛选条件后重新查询。</p>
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
                <StatusBadge kind="role" :value="user.role" />
                <StatusBadge
                  v-if="user.senderType"
                  kind="senderType"
                  :value="user.senderType"
                />
                <StatusBadge
                  v-if="user.riderStatus"
                  kind="rider"
                  :value="user.riderStatus"
                />
                <StatusBadge kind="user" :value="user.status" />
              </div>
            </div>
            <div class="muted small" style="margin-top: 8px">
              注册时间 {{ user.createdAt }}
            </div>
            <div class="btn-row" style="margin-top: 12px">
              <button
                v-if="user.role !== 'ADMIN'"
                class="btn"
                :class="user.status === 'ACTIVE' ? 'btn-danger' : 'btn-primary'"
                type="button"
                :disabled="actingId === user.id"
                @click="toggleStatus(user)"
              >
                {{
                  actingId === user.id
                    ? '处理中…'
                    : user.status === 'ACTIVE'
                      ? '禁用账号'
                      : '启用账号'
                }}
              </button>
              <span v-else class="muted small">管理员账号不可禁用</span>
            </div>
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
