<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'

import { ordersApi } from '@/api/orders'
import { ridersApi } from '@/api/riders'
import OrderInfoSections from '@/components/OrderInfoSections.vue'
import OrderMetaCard from '@/components/OrderMetaCard.vue'
import OrderProgressSteps from '@/components/OrderProgressSteps.vue'
import OrderRiderCard from '@/components/OrderRiderCard.vue'
import StatusBadge from '@/components/StatusBadge.vue'

const route = useRoute()

const order = ref(null)
const loading = ref(true)
const error = ref('')
const actionError = ref('')
const actionMessage = ref('')
const acting = ref('')

const canPickup = computed(() => order.value?.status === 'ACCEPTED')
const canDeliver = computed(() => order.value?.status === 'PICKED_UP')

async function load(showLoading = true) {
  if (showLoading) loading.value = true
  error.value = ''
  try {
    order.value = await ordersApi.get(route.params.id)
  } catch (err) {
    error.value = err.message || '配送订单加载失败'
    if (showLoading) order.value = null
  } finally {
    if (showLoading) loading.value = false
  }
}

onMounted(() => load())

watch(
  () => route.params.id,
  () => {
    actionError.value = ''
    actionMessage.value = ''
    load()
  },
)

function resetFeedback() {
  actionError.value = ''
  actionMessage.value = ''
}

async function pickup() {
  resetFeedback()
  acting.value = 'pickup'
  try {
    order.value = await ridersApi.pickup(order.value.id)
    actionMessage.value = '已确认取件，订单进入配送中'
  } catch (err) {
    actionError.value = err.message || '取件失败'
  } finally {
    acting.value = ''
  }
}

async function deliver() {
  resetFeedback()
  acting.value = 'deliver'
  try {
    order.value = await ridersApi.deliver(order.value.id)
    actionMessage.value = '已确认送达，等待寄件人签收'
  } catch (err) {
    actionError.value = err.message || '送达失败'
  } finally {
    acting.value = ''
  }
}

async function refresh() {
  resetFeedback()
  acting.value = 'refresh'
  try {
    await load(false)
  } finally {
    acting.value = ''
  }
}
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <h1 class="page-title">配送订单详情</h1>
        <p class="page-subtitle">订单号 #{{ order?.id ?? route.params.id }}</p>
      </div>
      <div class="btn-row">
        <button
          class="btn btn-secondary btn-sm"
          type="button"
          :disabled="loading || acting === 'refresh'"
          @click="refresh"
        >
          刷新
        </button>
        <RouterLink class="btn btn-secondary btn-sm" :to="{ name: 'rider-orders' }">
          返回我的配送
        </RouterLink>
      </div>
    </div>

    <p v-if="loading" class="muted">配送订单加载中…</p>
    <div v-else-if="error" class="alert alert-error" role="alert">
      {{ error }}
      <button class="btn btn-secondary btn-sm" type="button" @click="load()">
        重试
      </button>
    </div>

    <template v-else-if="order">
      <p v-if="actionMessage" class="alert alert-success" role="status">
        {{ actionMessage }}
      </p>
      <p v-if="actionError" class="alert alert-error" role="alert">
        {{ actionError }}
      </p>

      <div class="detail-layout" style="margin-top: 16px">
        <div class="detail-column">
          <section class="card">
            <div class="order-card-top">
              <StatusBadge kind="order" :value="order.status" />
              <StatusBadge kind="payment" :value="order.paymentStatus" />
              <span class="muted small">创建于 {{ order.createdAt }}</span>
            </div>

            <p
              v-if="order.status === 'CANCELLED'"
              class="alert alert-error"
              style="margin-top: 12px"
            >
              订单已取消于 {{ order.cancelledAt }}
              <template v-if="order.cancelReason">
                · 原因：{{ order.cancelReason }}
              </template>
            </p>
            <p
              v-else-if="canPickup"
              class="alert alert-warning"
              style="margin-top: 12px"
            >
              请前往取件地点取件，取件后点击“确认取件”。
            </p>
            <p
              v-else-if="canDeliver"
              class="alert alert-info"
              style="margin-top: 12px"
            >
              请将物品送达收件人，送达后点击“确认送达”。
            </p>
            <p
              v-else-if="order.status === 'DELIVERED'"
              class="alert alert-success"
              style="margin-top: 12px"
            >
              已确认送达，等待寄件人签收。
            </p>
            <p
              v-else-if="order.status === 'COMPLETED'"
              class="alert alert-success"
              style="margin-top: 12px"
            >
              订单已完成，订单金额已计入骑手收益。
            </p>

            <div v-if="canPickup || canDeliver" class="action-bar">
              <button
                v-if="canPickup"
                class="btn btn-primary"
                type="button"
                :disabled="Boolean(acting)"
                @click="pickup"
              >
                {{ acting === 'pickup' ? '取件中…' : '确认取件' }}
              </button>
              <button
                v-if="canDeliver"
                class="btn btn-primary"
                type="button"
                :disabled="Boolean(acting)"
                @click="deliver"
              >
                {{ acting === 'deliver' ? '送达中…' : '确认送达' }}
              </button>
            </div>
          </section>

          <OrderProgressSteps :order="order" />
          <OrderInfoSections :order="order" />
        </div>

        <div class="detail-column">
          <OrderRiderCard :order="order" />
          <OrderMetaCard :order="order" />
        </div>
      </div>
    </template>
  </div>
</template>
