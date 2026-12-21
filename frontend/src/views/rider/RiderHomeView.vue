<script setup>
import { computed, onMounted, ref } from 'vue'

import { ridersApi } from '@/api/riders'
import StatusBadge from '@/components/StatusBadge.vue'
import { useAuthStore } from '@/stores/auth'
import { formatAmount } from '@/utils/format'

const auth = useAuthStore()
const status = computed(() => auth.user?.riderStatus)

const earnings = ref({ completedOrderCount: 0, totalEarnings: 0 })
const earningsLoading = ref(true)
const earningsError = ref('')

const statusInfo = computed(() => {
  switch (status.value) {
    case 'PENDING':
      return {
        title: '待审核',
        tone: 'is-warning',
        icon: '…',
        text: '你的骑手申请正在审核中，请等待管理员审核。审核通过后即可进入订单大厅抢单。',
      }
    case 'REJECTED':
      return {
        title: '已拒绝',
        tone: 'is-danger',
        icon: '!',
        text: '很抱歉，你的骑手申请已被拒绝。本期不支持重新申请。',
      }
    case 'APPROVED':
      return {
        title: '已通过',
        tone: 'is-success',
        icon: '✓',
        text: '你已通过审核，可以进入订单大厅抢单，并查看自己的配送订单。',
      }
    default:
      return {
        title: '骑手状态未知',
        tone: '',
        icon: '?',
        text: '未找到审核状态，请联系管理员。',
      }
  }
})

async function loadEarnings() {
  earningsLoading.value = true
  earningsError.value = ''
  try {
    earnings.value = await ridersApi.getMyEarnings()
  } catch (err) {
    earningsError.value = err.message || '收益加载失败'
  } finally {
    earningsLoading.value = false
  }
}

onMounted(loadEarnings)
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <h1 class="page-title">骑手工作台</h1>
        <p class="page-subtitle">
          你好，{{ auth.user?.nickname }}（{{ auth.user?.phone }}）
        </p>
      </div>
      <StatusBadge kind="rider" :value="status" />
    </div>

    <section class="card">
      <div class="status-notice">
        <span class="status-notice-icon" :class="statusInfo.tone">
          {{ statusInfo.icon }}
        </span>
        <div>
          <h2 class="card-title" style="margin-bottom: 6px">
            {{ statusInfo.title }}
          </h2>
          <p class="muted">{{ statusInfo.text }}</p>
          <div
            v-if="status === 'APPROVED'"
            class="btn-row"
            style="margin-top: 14px"
          >
            <RouterLink class="btn btn-primary" :to="{ name: 'rider-hall' }">
              进入订单大厅
            </RouterLink>
            <RouterLink class="btn btn-secondary" :to="{ name: 'rider-orders' }">
              我的配送
            </RouterLink>
          </div>
        </div>
      </div>
    </section>

    <section class="card">
      <div
        class="page-header"
        style="margin-bottom: 14px; align-items: center"
      >
        <h2 class="card-title" style="margin-bottom: 0">骑手收益</h2>
        <button
          class="btn btn-secondary btn-sm"
          type="button"
          :disabled="earningsLoading"
          @click="loadEarnings"
        >
          {{ earningsLoading ? '加载中…' : '刷新收益' }}
        </button>
      </div>
      <p v-if="earningsError" class="alert alert-error" role="alert">
        {{ earningsError }}
      </p>
      <div v-else class="stats-grid">
        <div class="stat-card">
          <span class="stat-label">已完成订单</span>
          <span class="stat-value">{{ earnings.completedOrderCount }}</span>
        </div>
        <div class="stat-card">
          <span class="stat-label">收益合计</span>
          <span class="stat-value">
            {{ formatAmount(earnings.totalEarnings) }}
          </span>
        </div>
      </div>
      <p class="muted small" style="margin-top: 12px">
        收益只统计本人名下已完成订单的订单金额；v0.1 平台不抽成，暂不支持提现。
      </p>
      <p v-if="status !== 'APPROVED'" class="muted small" style="margin-top: 6px">
        通过骑手审核并完成订单后，收益会显示在这里。
      </p>
    </section>

    <section class="card">
      <h2 class="card-title">账号信息</h2>
      <dl class="kv">
        <dt>昵称</dt>
        <dd>{{ auth.user?.nickname }}</dd>
        <dt>手机号</dt>
        <dd>{{ auth.user?.phone }}</dd>
        <dt>审核状态</dt>
        <dd><StatusBadge kind="rider" :value="status" /></dd>
        <dt>注册时间</dt>
        <dd>{{ auth.user?.createdAt }}</dd>
      </dl>
    </section>

    <p v-if="status !== 'APPROVED'" class="muted small" style="margin-top: 14px">
      未通过审核前无法访问订单大厅、我的配送与订单详情。
    </p>
  </div>
</template>
