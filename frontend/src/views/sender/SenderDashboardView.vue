<script setup>
import { computed, onMounted, ref } from 'vue'

import { ordersApi } from '@/api/orders'
import StatusBadge from '@/components/StatusBadge.vue'
import { useAuthStore } from '@/stores/auth'
import {
  ITEM_CATEGORY_LABELS,
  SENDER_TYPE_LABELS,
  formatAmount,
} from '@/utils/format'

const auth = useAuthStore()

const orders = ref([])
const total = ref(0)
const loading = ref(true)
const error = ref('')

const senderTypeLabel = computed(
  () => SENDER_TYPE_LABELS[auth.user?.senderType] ?? '寄件人',
)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await ordersApi.list({ page: 1, size: 5 })
    orders.value = data.items
    total.value = data.total
  } catch (err) {
    error.value = err.message || '订单加载失败'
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
        <h1 class="page-title">你好，{{ auth.user?.nickname }}</h1>
        <p class="page-subtitle">
          欢迎使用 Sudee 速递 · {{ senderTypeLabel }}
        </p>
      </div>
      <RouterLink class="btn btn-primary" :to="{ name: 'sender-order-new' }">
        发起寄件
      </RouterLink>
    </div>

    <div class="quick-grid">
      <RouterLink class="quick-card" :to="{ name: 'sender-order-new' }">
        <span class="quick-card-title">发起寄件</span>
        <span class="quick-card-desc">填写取件与收件信息，询价后下单并模拟支付</span>
      </RouterLink>
      <RouterLink class="quick-card" :to="{ name: 'sender-orders' }">
        <span class="quick-card-title">我的订单</span>
        <span class="quick-card-desc">查看全部订单、取消未接单订单或确认签收</span>
      </RouterLink>
    </div>

    <section class="card" style="margin-top: 16px">
      <div class="page-header" style="margin-bottom: 14px">
        <div>
          <h2 class="card-title" style="margin-bottom: 0">最近订单</h2>
          <p class="card-subtitle" style="margin: 4px 0 0">
            共 {{ total }} 笔订单
          </p>
        </div>
        <RouterLink class="btn btn-secondary btn-sm" :to="{ name: 'sender-orders' }">
          查看全部
        </RouterLink>
      </div>

      <p v-if="loading" class="muted">订单加载中…</p>
      <div v-else-if="error" class="alert alert-error">
        {{ error }}
        <button class="btn btn-secondary btn-sm" type="button" @click="load">
          重试
        </button>
      </div>
      <div v-else-if="orders.length === 0" class="empty">
        <div class="empty-title">还没有订单</div>
        <p>发起第一笔寄件，体验从下单到签收的完整流程。</p>
        <RouterLink
          class="btn btn-primary"
          style="margin-top: 14px"
          :to="{ name: 'sender-order-new' }"
        >
          发起寄件
        </RouterLink>
      </div>
      <div v-else class="list">
        <article v-for="order in orders" :key="order.id" class="order-card">
          <div class="order-card-main">
            <div class="order-card-top">
              <span class="order-id">#{{ order.id }}</span>
              <StatusBadge kind="order" :value="order.status" />
            </div>
            <div class="order-route">
              {{ order.pickupDistrict?.name }} → {{ order.deliveryDistrict?.name }}
            </div>
            <div class="order-desc">
              {{ ITEM_CATEGORY_LABELS[order.itemCategory] }} ·
              {{ order.itemDescription }}
            </div>
            <div class="muted small">下单时间 {{ order.createdAt }}</div>
          </div>
          <div class="order-card-side">
            <span class="amount">{{ formatAmount(order.totalAmount) }}</span>
            <RouterLink
              class="btn btn-secondary btn-sm"
              :to="{ name: 'sender-order-detail', params: { id: order.id } }"
            >
              查看详情
            </RouterLink>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>
