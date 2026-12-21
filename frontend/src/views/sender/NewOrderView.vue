<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'

import { districtsApi } from '@/api/districts'
import { ordersApi } from '@/api/orders'
import {
  ITEM_CATEGORY_OPTIONS,
  formatAmount,
} from '@/utils/format'

const router = useRouter()

const districts = ref([])
const districtsLoading = ref(true)
const districtsError = ref('')

const form = reactive({
  pickupDistrictId: '',
  pickupAddress: '',
  pickupContact: '',
  pickupPhone: '',
  deliveryDistrictId: '',
  deliveryAddress: '',
  receiverName: '',
  receiverPhone: '',
  itemCategory: 'DOCUMENT',
  itemDescription: '',
  weightKg: '',
  expectedPickupTime: '',
  note: '',
})

const quote = ref(null)
const quoting = ref(false)
const submitting = ref(false)
const error = ref('')

const PHONE_PATTERN = /^1[3-9]\d{9}$/

watch(
  () => [form.pickupDistrictId, form.deliveryDistrictId, form.weightKg],
  () => {
    quote.value = null
  },
)

onMounted(async () => {
  try {
    districts.value = await districtsApi.list()
  } catch (err) {
    districtsError.value = err.message || '区域加载失败'
  } finally {
    districtsLoading.value = false
  }
})

function hasValue(value) {
  return value !== '' && value !== null && value !== undefined
}

function buildQuotePayload() {
  if (!hasValue(form.pickupDistrictId) || !hasValue(form.deliveryDistrictId)) {
    throw new Error('请先选择取件区域和收件区域')
  }
  const weightKg = Number(form.weightKg)
  if (!hasValue(form.weightKg) || !Number.isFinite(weightKg)) {
    throw new Error('请填写物品重量')
  }
  return {
    pickupDistrictId: Number(form.pickupDistrictId),
    deliveryDistrictId: Number(form.deliveryDistrictId),
    weightKg,
  }
}

async function handleQuote() {
  error.value = ''
  let payload
  try {
    payload = buildQuotePayload()
  } catch (err) {
    error.value = err.message
    return
  }
  quoting.value = true
  try {
    quote.value = await ordersApi.quote(payload)
  } catch (err) {
    quote.value = null
    error.value = err.message || '询价失败'
  } finally {
    quoting.value = false
  }
}

function buildCreatePayload() {
  const pickupDistrictId = Number(form.pickupDistrictId)
  const deliveryDistrictId = Number(form.deliveryDistrictId)
  if (!Number.isInteger(pickupDistrictId) || !Number.isInteger(deliveryDistrictId)) {
    throw new Error('请选择取件区域和收件区域')
  }
  const pickupAddress = form.pickupAddress.trim()
  const pickupContact = form.pickupContact.trim()
  const pickupPhone = form.pickupPhone.trim()
  const deliveryAddress = form.deliveryAddress.trim()
  const receiverName = form.receiverName.trim()
  const receiverPhone = form.receiverPhone.trim()
  const itemDescription = form.itemDescription.trim()
  const weightKg = Number(form.weightKg)

  if (!pickupAddress) throw new Error('请填写取件地址')
  if (!pickupContact) throw new Error('请填写取件联系人')
  if (!PHONE_PATTERN.test(pickupPhone)) throw new Error('取件电话格式不正确')
  if (!deliveryAddress) throw new Error('请填写收件地址')
  if (!receiverName) throw new Error('请填写收件人姓名')
  if (!PHONE_PATTERN.test(receiverPhone)) throw new Error('收件人电话格式不正确')
  if (!itemDescription) throw new Error('请填写物品描述')
  if (
    !hasValue(form.weightKg) ||
    !Number.isFinite(weightKg) ||
    weightKg < 0.1 ||
    weightKg > 50
  ) {
    throw new Error('物品重量需在 0.1–50 kg 之间')
  }

  const payload = {
    pickupDistrictId,
    pickupAddress,
    pickupContact,
    pickupPhone,
    deliveryDistrictId,
    deliveryAddress,
    receiverName,
    receiverPhone,
    itemCategory: form.itemCategory,
    itemDescription,
    weightKg,
  }
  if (form.expectedPickupTime) {
    payload.expectedPickupTime = `${form.expectedPickupTime.replace('T', ' ')}:00`
  }
  if (form.note.trim()) payload.note = form.note
  return payload
}

async function handleCreate() {
  error.value = ''
  let payload
  try {
    payload = buildCreatePayload()
  } catch (err) {
    error.value = err.message
    return
  }
  submitting.value = true
  try {
    const order = await ordersApi.create(payload)
    await router.push({
      name: 'sender-order-detail',
      params: { id: order.id },
    })
  } catch (err) {
    error.value = err.message || '创建订单失败'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <h1 class="page-title">发起寄件</h1>
        <p class="page-subtitle">
          填写取件与收件信息，获取报价后创建订单并完成模拟支付。
        </p>
      </div>
      <RouterLink class="btn btn-secondary" :to="{ name: 'sender-orders' }">
        我的订单
      </RouterLink>
    </div>

    <p v-if="districtsError" class="alert alert-error" role="alert">
      {{ districtsError }}
    </p>
    <p v-if="error" class="alert alert-error" role="alert">{{ error }}</p>

    <form class="form-stack" style="margin-top: 16px" @submit.prevent="handleCreate">
      <section class="card">
        <h2 class="card-title">取件信息</h2>
        <div class="form-grid">
          <div class="field">
            <label for="pickup-district">取件区域</label>
            <select
              id="pickup-district"
              v-model.number="form.pickupDistrictId"
              class="select"
              :disabled="districtsLoading"
              required
            >
              <option value="" disabled>
                {{ districtsLoading ? '加载中…' : '请选择取件区域' }}
              </option>
              <option v-for="district in districts" :key="district.id" :value="district.id">
                {{ district.name }}
              </option>
            </select>
          </div>
          <div class="field">
            <label for="pickup-address">取件地址</label>
            <input
              id="pickup-address"
              v-model="form.pickupAddress"
              class="input"
              type="text"
              maxlength="200"
              placeholder="街道、门牌号等详细地址"
              required
            />
          </div>
          <div class="field">
            <label for="pickup-contact">取件联系人</label>
            <input
              id="pickup-contact"
              v-model="form.pickupContact"
              class="input"
              type="text"
              maxlength="50"
              placeholder="联系人姓名"
              required
            />
          </div>
          <div class="field">
            <label for="pickup-phone">取件电话</label>
            <input
              id="pickup-phone"
              v-model="form.pickupPhone"
              class="input"
              type="tel"
              inputmode="numeric"
              maxlength="11"
              pattern="1[3-9][0-9]{9}"
              placeholder="11 位手机号"
              required
            />
          </div>
        </div>
      </section>

      <section class="card">
        <h2 class="card-title">收件信息</h2>
        <div class="form-grid">
          <div class="field">
            <label for="delivery-district">收件区域</label>
            <select
              id="delivery-district"
              v-model.number="form.deliveryDistrictId"
              class="select"
              :disabled="districtsLoading"
              required
            >
              <option value="" disabled>
                {{ districtsLoading ? '加载中…' : '请选择收件区域' }}
              </option>
              <option v-for="district in districts" :key="district.id" :value="district.id">
                {{ district.name }}
              </option>
            </select>
          </div>
          <div class="field">
            <label for="delivery-address">收件地址</label>
            <input
              id="delivery-address"
              v-model="form.deliveryAddress"
              class="input"
              type="text"
              maxlength="200"
              placeholder="街道、门牌号等详细地址"
              required
            />
          </div>
          <div class="field">
            <label for="receiver-name">收件人姓名</label>
            <input
              id="receiver-name"
              v-model="form.receiverName"
              class="input"
              type="text"
              maxlength="50"
              placeholder="收件人姓名"
              required
            />
          </div>
          <div class="field">
            <label for="receiver-phone">收件人电话</label>
            <input
              id="receiver-phone"
              v-model="form.receiverPhone"
              class="input"
              type="tel"
              inputmode="numeric"
              maxlength="11"
              pattern="1[3-9][0-9]{9}"
              placeholder="11 位手机号"
              required
            />
          </div>
        </div>
      </section>

      <section class="card">
        <h2 class="card-title">物品信息</h2>
        <div class="form-grid">
          <div class="field">
            <label for="item-category">物品类别</label>
            <select id="item-category" v-model="form.itemCategory" class="select" required>
              <option
                v-for="option in ITEM_CATEGORY_OPTIONS"
                :key="option.value"
                :value="option.value"
              >
                {{ option.label }}
              </option>
            </select>
          </div>
          <div class="field">
            <label for="weight-kg">重量（kg）</label>
            <input
              id="weight-kg"
              v-model="form.weightKg"
              class="input"
              type="number"
              inputmode="decimal"
              min="0.1"
              max="50"
              step="0.01"
              placeholder="0.10–50.00"
              required
            />
            <span class="hint">5 kg 以内不收重量费，超出部分按整公斤加收。</span>
          </div>
          <div class="field field-full">
            <label for="item-description">物品描述</label>
            <input
              id="item-description"
              v-model="form.itemDescription"
              class="input"
              type="text"
              maxlength="200"
              placeholder="例如：合同文件一份"
              required
            />
          </div>
        </div>
      </section>

      <section class="card">
        <h2 class="card-title">预约与备注</h2>
        <div class="form-grid">
          <div class="field">
            <label for="expected-pickup-time">预约取件时间</label>
            <input
              id="expected-pickup-time"
              v-model="form.expectedPickupTime"
              class="input"
              type="datetime-local"
              step="60"
            />
            <span class="hint">可选，不填表示尽快取件；填写时必须晚于当前时间。</span>
          </div>
          <div class="field">
            <label for="order-note">备注</label>
            <input
              id="order-note"
              v-model="form.note"
              class="input"
              type="text"
              maxlength="200"
              placeholder="可选，最多 200 个字符"
            />
          </div>
        </div>
      </section>

      <section class="card">
        <h2 class="card-title">费用预估</h2>
        <div class="btn-row">
          <button
            class="btn btn-secondary"
            type="button"
            :disabled="quoting"
            @click="handleQuote"
          >
            {{ quoting ? '询价中…' : '获取报价' }}
          </button>
          <span class="muted small">询价只计算费用，不会创建订单。</span>
        </div>

        <div v-if="quote" class="quote-card" style="margin-top: 14px">
          <div class="quote-item">
            <span class="quote-item-label">模拟距离</span>
            <span class="quote-item-value">{{ quote.distanceKm }} km</span>
          </div>
          <div class="quote-item">
            <span class="quote-item-label">距离费</span>
            <span class="quote-item-value">{{ formatAmount(quote.distanceFee) }}</span>
          </div>
          <div class="quote-item">
            <span class="quote-item-label">重量费</span>
            <span class="quote-item-value">{{ formatAmount(quote.weightFee) }}</span>
          </div>
          <div class="quote-total">
            <span>订单金额</span>
            <span class="quote-total-value">{{ formatAmount(quote.totalAmount) }}</span>
          </div>
        </div>
        <p v-else class="muted small" style="margin-top: 10px">
          选择区域并填写重量后点击“获取报价”，查看模拟距离与运费。
        </p>
        <p class="muted small" style="margin-top: 8px">
          创建订单时服务端会按同一规则重新计算并冻结报价。
        </p>
      </section>

      <div class="btn-row">
        <button class="btn btn-primary" type="submit" :disabled="submitting">
          {{ submitting ? '创建中…' : '创建订单' }}
        </button>
        <RouterLink class="btn btn-secondary" :to="{ name: 'sender-orders' }">
          取消
        </RouterLink>
      </div>
    </form>
  </div>
</template>
