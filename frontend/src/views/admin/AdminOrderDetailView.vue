<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'

import { adminApi } from '@/api/admin'
import { ordersApi } from '@/api/orders'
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
const cancelReason = ref('')

const canCancel = computed(
  () =>
    Boolean(order.value) &&
    order.value.status !== 'COMPLETED' &&
    order.value.status !== 'CANCELLED',
)

async function load(showLoading = true) {
  if (showLoading) loading.value = true
  error.value = ''
  try {
    order.value = await ordersApi.get(route.params.id)
  } catch (err) {
    error.value = err.message || '订单加载失败'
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
    cancelReason.value = ''
    load()
  },
)

function resetFeedback() {
  actionError.value = ''
  actionMessage.value = ''
}

async function submitCancel() {
  resetFeedback()
  const reason = cancelReason.value.trim()
  if (!reason) {
    actionError.value = '请填写取消原因'
    return
  }
  acting.value = 'cancel'
  try {
    order.value = await adminApi.cancelOrder(order.value.id, { reason })
    cancelReason.value = ''
    actionMessage.value =
      order.value.paymentStatus === 'REFUNDED'
        ? '订单已取消，已支付金额已全额模拟退款'
        : '订单已取消'
  } catch (err) {
    actionError.value = err.message || '取消失败'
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
        <h1 class="page-title">订单详情</h1>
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
        <RouterLink class="btn btn-secondary btn-sm" :to="{ name: 'admin-orders' }">
          返回订单管理
        </RouterLink>
      </div>
    </div>

    <p v-if="loading" class="muted">订单加载中…</p>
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
              <template v-if="order.paymentStatus === 'REFUNDED'">
                · 已支付金额已全额模拟退款
              </template>
            </p>
            <p
              v-else-if="order.status === 'COMPLETED'"
              class="alert alert-success"
              style="margin-top: 12px"
            >
              订单已完成，终态订单不可取消。
            </p>
            <p v-else class="alert alert-warning" style="margin-top: 12px">
              管理员可取消未完成订单，取消原因必填；已支付订单会全额模拟退款。
            </p>

            <div v-if="canCancel" class="cancel-panel">
              <div class="field">
                <label for="admin-cancel-reason">取消原因（必填，1–200 字符）</label>
                <textarea
                  id="admin-cancel-reason"
                  v-model="cancelReason"
                  class="textarea"
                  maxlength="200"
                  placeholder="例如：骑手长时间未取件，平台取消"
                ></textarea>
              </div>
              <p
                v-if="order.paymentStatus === 'PAID'"
                class="muted small"
                style="margin-top: 8px"
              >
                取消后已支付金额将全额模拟退款。
              </p>
              <div class="btn-row">
                <button
                  class="btn btn-danger"
                  type="button"
                  :disabled="acting === 'cancel'"
                  @click="submitCancel"
                >
                  {{ acting === 'cancel' ? '取消中…' : '取消订单' }}
                </button>
              </div>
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
