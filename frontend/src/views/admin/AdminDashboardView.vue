<script setup>
import { computed, onMounted, ref } from 'vue'

import { adminApi } from '@/api/admin'
import { ORDER_STATUS_LABELS, formatAmount } from '@/utils/format'

const stats = ref(null)
const loading = ref(true)
const error = ref('')

const completionRateText = computed(() => {
  const value = Number(stats.value?.completionRate ?? 0)
  if (!Number.isFinite(value)) return '0.00%'
  return `${(value * 100).toFixed(2)}%`
})

const statusCounts = computed(() => {
  const counts = stats.value?.orderStatusCounts ?? {}
  return Object.entries(ORDER_STATUS_LABELS).map(([value, label]) => ({
    value,
    label,
    count: counts[value] ?? 0,
  }))
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    stats.value = await adminApi.getStats()
  } catch (err) {
    error.value = err.message || '统计加载失败'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <h1 class="page-title">统计看板</h1>
        <p class="page-subtitle">平台账号、骑手审核与订单交易概览。</p>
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

    <p v-if="loading" class="muted">统计加载中…</p>
    <div v-else-if="error" class="alert alert-error" role="alert">
      {{ error }}
      <button class="btn btn-secondary btn-sm" type="button" @click="load">
        重试
      </button>
    </div>

    <template v-else-if="stats">
      <section class="card">
        <h2 class="card-title">平台概览</h2>
        <div class="stats-grid">
          <div class="stat-card">
            <span class="stat-label">寄件人账号</span>
            <span class="stat-value">{{ stats.senderCount }}</span>
          </div>
          <div class="stat-card">
            <span class="stat-label">已通过骑手</span>
            <span class="stat-value">{{ stats.riderApprovedCount }}</span>
          </div>
          <div class="stat-card">
            <span class="stat-label">待审核骑手</span>
            <span class="stat-value">{{ stats.riderPendingCount }}</span>
          </div>
          <div class="stat-card">
            <span class="stat-label">订单总数</span>
            <span class="stat-value">{{ stats.orderTotalCount }}</span>
          </div>
          <div class="stat-card">
            <span class="stat-label">完成率</span>
            <span class="stat-value">{{ completionRateText }}</span>
          </div>
          <div class="stat-card">
            <span class="stat-label">交易总额</span>
            <span class="stat-value">
              {{ formatAmount(stats.totalTransactionAmount) }}
            </span>
          </div>
        </div>
        <p class="muted small" style="margin-top: 12px">
          交易总额只统计支付状态为已支付的订单金额；完成率 = 已完成订单数 / 全部订单数。
        </p>
      </section>

      <section class="card">
        <h2 class="card-title">订单状态分布</h2>
        <div class="stats-grid">
          <div v-for="item in statusCounts" :key="item.value" class="stat-card">
            <span class="stat-label">{{ item.label }}</span>
            <span class="stat-value">{{ item.count }}</span>
          </div>
        </div>
      </section>

      <section class="card">
        <h2 class="card-title">快速入口</h2>
        <div class="quick-grid">
          <RouterLink class="quick-card" :to="{ name: 'admin-riders' }">
            <span class="quick-card-title">骑手审核</span>
            <span class="quick-card-desc">
              处理待审核骑手：{{ stats.riderPendingCount }} 人
            </span>
          </RouterLink>
          <RouterLink class="quick-card" :to="{ name: 'admin-users' }">
            <span class="quick-card-title">用户管理</span>
            <span class="quick-card-desc">筛选账号，启用或禁用非管理员账号</span>
          </RouterLink>
          <RouterLink class="quick-card" :to="{ name: 'admin-orders' }">
            <span class="quick-card-title">订单管理</span>
            <span class="quick-card-desc">查看全部订单，取消异常未完成订单</span>
          </RouterLink>
        </div>
      </section>
    </template>
  </div>
</template>
