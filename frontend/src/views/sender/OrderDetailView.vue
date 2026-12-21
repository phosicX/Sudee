<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'

import { ordersApi } from '@/api/orders'
import StatusBadge from '@/components/StatusBadge.vue'
import { USE_MOCK } from '@/config'
import {
  ITEM_CATEGORY_LABELS,
  ORDER_STATUS_LABELS,
  formatAmount,
  formatWeight,
} from '@/utils/format'

const route = useRoute()
const isMock = USE_MOCK

const order = ref(null)
const loading = ref(true)
const error = ref('')
const actionError = ref('')
const actionMessage = ref('')
const acting = ref('')
const cancelOpen = ref(false)
const cancelReason = ref('')

const STEPS = [
  { key: 'PENDING_PAYMENT', timeField: 'createdAt' },
  { key: 'WAITING_RIDER', timeField: 'paidAt' },
  { key: 'ACCEPTED', timeField: 'acceptedAt' },
  { key: 'PICKED_UP', timeField: 'pickedUpAt' },
  { key: 'DELIVERED', timeField: 'deliveredAt' },
  { key: 'COMPLETED', timeField: 'completedAt' },
].map((step) => ({ ...step, label: ORDER_STATUS_LABELS[step.key] }))

const STATUS_INDEX = {
  PENDING_PAYMENT: 0,
  WAITING_RIDER: 1,
  ACCEPTED: 2,
  PICKED_UP: 3,
  DELIVERED: 4,
  COMPLETED: 5,
}

const currentStep = computed(() =>
  order.value ? (STATUS_INDEX[order.value.status] ?? -1) : -1,
)

const steps = computed(() => {
  if (!order.value) return []
  const current = currentStep.value
  return STEPS.map((step, index) => {
    let state = 'pending'
    if (current >= 0) {
      if (index < current) state = 'done'
      else if (index === current) state = 'current'
    }
    return {
      ...step,
      state,
      time: index === 0 ? order.value.createdAt : order.value[step.timeField],
    }
  })
})

const canPay = computed(() => order.value?.status === 'PENDING_PAYMENT')
const canCancel = computed(
  () =>
    order.value?.status === 'PENDING_PAYMENT' ||
    order.value?.status === 'WAITING_RIDER',
)
const canConfirm = computed(() => order.value?.status === 'DELIVERED')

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
    cancelOpen.value = false
    cancelReason.value = ''
    actionError.value = ''
    actionMessage.value = ''
    load()
  },
)

function resetFeedback() {
  actionError.value = ''
  actionMessage.value = ''
}

async function pay() {
  resetFeedback()
  acting.value = 'pay'
  try {
    order.value = await ordersApi.pay(order.value.id)
    actionMessage.value = '支付成功，订单已进入待接单状态'
  } catch (err) {
    actionError.value = err.message || '支付失败'
  } finally {
    acting.value = ''
  }
}

function toggleCancel() {
  actionError.value = ''
  cancelOpen.value = !cancelOpen.value
}

async function submitCancel() {
  resetFeedback()
  acting.value = 'cancel'
  try {
    const reason = cancelReason.value.trim()
    order.value = await ordersApi.cancel(
      order.value.id,
      reason ? { reason } : {},
    )
    cancelOpen.value = false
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

async function confirmReceipt() {
  resetFeedback()
  acting.value = 'confirm'
  try {
    order.value = await ordersApi.confirm(order.value.id)
    actionMessage.value = '已确认签收，订单完成'
  } catch (err) {
    actionError.value = err.message || '签收失败'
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

async function simulate(action) {
  resetFeedback()
  acting.value = 'simulate'
  try {
    const { simulateRiderAction } = await import('@/mock')
    order.value = await simulateRiderAction(order.value.id, action)
    actionMessage.value =
      action === 'grab'
        ? '已模拟骑手抢单'
        : action === 'pickup'
          ? '已模拟骑手取件'
          : '已模拟骑手送达，请确认签收'
  } catch (err) {
    actionError.value = err.message || '模拟操作失败'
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
        <RouterLink class="btn btn-secondary btn-sm" :to="{ name: 'sender-orders' }">
          返回我的订单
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
              v-else-if="order.status === 'PENDING_PAYMENT'"
              class="alert alert-warning"
              style="margin-top: 12px"
            >
              订单尚未支付，支付后骑手才能看到订单。
            </p>
            <p
              v-else-if="order.status === 'DELIVERED'"
              class="alert alert-success"
              style="margin-top: 12px"
            >
              骑手已送达，请确认签收。
            </p>

            <div v-if="canPay || canCancel || canConfirm" class="action-bar">
              <button
                v-if="canPay"
                class="btn btn-primary"
                type="button"
                :disabled="Boolean(acting)"
                @click="pay"
              >
                {{
                  acting === 'pay'
                    ? '支付中…'
                    : `模拟支付 ${formatAmount(order.totalAmount)}`
                }}
              </button>
              <button
                v-if="canConfirm"
                class="btn btn-primary"
                type="button"
                :disabled="Boolean(acting)"
                @click="confirmReceipt"
              >
                {{ acting === 'confirm' ? '签收中…' : '确认签收' }}
              </button>
              <button
                v-if="canCancel"
                class="btn btn-danger"
                type="button"
                :disabled="Boolean(acting)"
                @click="toggleCancel"
              >
                {{ cancelOpen ? '收起取消面板' : '取消订单' }}
              </button>
            </div>

            <div v-if="cancelOpen" class="cancel-panel">
              <div class="field">
                <label for="cancel-reason">取消原因（可选）</label>
                <textarea
                  id="cancel-reason"
                  v-model="cancelReason"
                  class="textarea"
                  maxlength="200"
                  placeholder="例如：不需要了"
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
                  {{ acting === 'cancel' ? '取消中…' : '确认取消订单' }}
                </button>
                <button
                  class="btn btn-secondary"
                  type="button"
                  :disabled="acting === 'cancel'"
                  @click="cancelOpen = false"
                >
                  再想想
                </button>
              </div>
            </div>
          </section>

          <section v-if="order.status !== 'CANCELLED'" class="card">
            <h2 class="card-title">订单进度</h2>
            <ol class="steps">
              <li
                v-for="step in steps"
                :key="step.key"
                class="step"
                :class="`step-${step.state}`"
              >
                <span class="step-dot" aria-hidden="true"></span>
                <div class="step-body">
                  <div class="step-title">
                    <span>{{ step.label }}</span>
                    <span v-if="step.time" class="step-time">{{ step.time }}</span>
                  </div>
                </div>
              </li>
            </ol>
          </section>

          <section class="card">
            <h2 class="card-title">取件信息</h2>
            <dl class="kv">
              <dt>取件区域</dt>
              <dd>{{ order.pickupDistrict?.name }}</dd>
              <dt>取件地址</dt>
              <dd>{{ order.pickupAddress }}</dd>
              <dt>联系人</dt>
              <dd>{{ order.pickupContact }}</dd>
              <dt>联系电话</dt>
              <dd>{{ order.pickupPhone }}</dd>
            </dl>
          </section>

          <section class="card">
            <h2 class="card-title">收件信息</h2>
            <dl class="kv">
              <dt>收件区域</dt>
              <dd>{{ order.deliveryDistrict?.name }}</dd>
              <dt>收件地址</dt>
              <dd>{{ order.deliveryAddress }}</dd>
              <dt>收件人</dt>
              <dd>{{ order.receiverName }}</dd>
              <dt>联系电话</dt>
              <dd>{{ order.receiverPhone }}</dd>
            </dl>
          </section>

          <section class="card">
            <h2 class="card-title">物品与费用</h2>
            <dl class="kv">
              <dt>物品类别</dt>
              <dd>{{ ITEM_CATEGORY_LABELS[order.itemCategory] }}</dd>
              <dt>物品描述</dt>
              <dd>{{ order.itemDescription }}</dd>
              <dt>重量</dt>
              <dd>{{ formatWeight(order.weightKg) }}</dd>
              <dt>预约取件</dt>
              <dd>{{ order.expectedPickupTime || '尽快取件' }}</dd>
              <dt>备注</dt>
              <dd>{{ order.note || '—' }}</dd>
            </dl>
            <div class="fee-list">
              <div class="fee-row">
                <span class="muted">模拟距离</span>
                <span>{{ order.distanceKm }} km</span>
              </div>
              <div class="fee-row">
                <span class="muted">距离费</span>
                <span>{{ formatAmount(order.distanceFee) }}</span>
              </div>
              <div class="fee-row">
                <span class="muted">重量费</span>
                <span>{{ formatAmount(order.weightFee) }}</span>
              </div>
              <div class="fee-row fee-row-total">
                <span>订单金额</span>
                <span>{{ formatAmount(order.totalAmount) }}</span>
              </div>
            </div>
          </section>
        </div>

        <div class="detail-column">
          <section class="card">
            <h2 class="card-title">骑手信息</h2>
            <dl v-if="order.riderId" class="kv">
              <dt>骑手</dt>
              <dd>{{ order.riderNickname }}（{{ order.riderPhone }}）</dd>
              <dt>接单时间</dt>
              <dd>{{ order.acceptedAt || '—' }}</dd>
              <template v-if="order.pickedUpAt">
                <dt>取件时间</dt>
                <dd>{{ order.pickedUpAt }}</dd>
              </template>
              <template v-if="order.deliveredAt">
                <dt>送达时间</dt>
                <dd>{{ order.deliveredAt }}</dd>
              </template>
            </dl>
            <p v-else class="muted">
              暂未有骑手接单{{
                order.status === 'WAITING_RIDER' ? '，请耐心等待' : ''
              }}。
            </p>
          </section>

          <section class="card">
            <h2 class="card-title">订单信息</h2>
            <dl class="kv">
              <dt>订单号</dt>
              <dd>#{{ order.id }}</dd>
              <dt>寄件人</dt>
              <dd>{{ order.senderNickname }}（{{ order.senderPhone }}）</dd>
              <dt>下单时间</dt>
              <dd>{{ order.createdAt }}</dd>
              <dt>更新时间</dt>
              <dd>{{ order.updatedAt }}</dd>
              <template v-if="order.paidAt">
                <dt>支付时间</dt>
                <dd>{{ order.paidAt }}</dd>
              </template>
              <template v-if="order.refundedAt">
                <dt>退款时间</dt>
                <dd>{{ order.refundedAt }}</dd>
              </template>
              <template v-if="order.completedAt">
                <dt>完成时间</dt>
                <dd>{{ order.completedAt }}</dd>
              </template>
              <template v-if="order.cancelledAt">
                <dt>取消时间</dt>
                <dd>{{ order.cancelledAt }}</dd>
              </template>
            </dl>
          </section>

          <section v-if="isMock" class="card mock-panel">
            <h2 class="card-title">模拟骑手操作（Mock 演示）</h2>
            <p class="muted small">
              无需切换账号，直接模拟已通过审核的骑手推进订单。
            </p>
            <div
              v-if="order.status === 'WAITING_RIDER'"
              class="btn-row"
              style="margin-top: 12px"
            >
              <button
                class="btn btn-secondary"
                type="button"
                :disabled="Boolean(acting)"
                @click="simulate('grab')"
              >
                模拟骑手抢单
              </button>
            </div>
            <div
              v-else-if="order.status === 'ACCEPTED'"
              class="btn-row"
              style="margin-top: 12px"
            >
              <button
                class="btn btn-secondary"
                type="button"
                :disabled="Boolean(acting)"
                @click="simulate('pickup')"
              >
                模拟骑手取件
              </button>
            </div>
            <div
              v-else-if="order.status === 'PICKED_UP'"
              class="btn-row"
              style="margin-top: 12px"
            >
              <button
                class="btn btn-secondary"
                type="button"
                :disabled="Boolean(acting)"
                @click="simulate('deliver')"
              >
                模拟骑手送达
              </button>
            </div>
            <p v-else class="muted small" style="margin-top: 10px">
              当前订单状态无需模拟骑手操作。
            </p>
          </section>
        </div>
      </div>
    </template>
  </div>
</template>
