<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import { ridersApi } from '@/api/riders'
import PaginationBar from '@/components/PaginationBar.vue'
import { usePagedList } from '@/composables/usePagedList'
import {
  ITEM_CATEGORY_LABELS,
  formatAmount,
  formatWeight,
} from '@/utils/format'

const router = useRouter()
const actionError = ref('')
const grabbingId = ref(null)
const { items, page, loading, error, totalPages, rangeText, load, goPage } =
  usePagedList((params) => ridersApi.listHall(params), {
    errorMessage: '订单大厅加载失败',
  })

async function grab(item) {
  actionError.value = ''
  grabbingId.value = item.id
  try {
    await ridersApi.grab(item.id)
    await router.push({
      name: 'rider-order-detail',
      params: { id: item.id },
    })
  } catch (err) {
    actionError.value = err.message || '抢单失败'
    await load()
  } finally {
    grabbingId.value = null
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <h1 class="page-title">订单大厅</h1>
        <p class="page-subtitle">
          浏览待接单订单，先到先得；抢单成功后可查看完整取件与收件信息。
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

    <p v-if="actionError" class="alert alert-error" role="alert">
      {{ actionError }}
    </p>

    <p v-if="loading" class="muted">订单大厅加载中…</p>
    <div v-else-if="error" class="alert alert-error" role="alert">
      {{ error }}
      <button class="btn btn-secondary btn-sm" type="button" @click="load">
        重试
      </button>
    </div>
    <div v-else-if="items.length === 0" class="card empty">
      <div class="empty-title">暂无可抢订单</div>
      <p>有新订单支付后会出现在这里，请稍后刷新。</p>
    </div>
    <template v-else>
      <div class="list">
        <article v-for="item in items" :key="item.id" class="card">
          <div class="hall-card-head">
            <div class="order-card-top">
              <span class="order-id">#{{ item.id }}</span>
              <span class="badge badge-info">
                {{ ITEM_CATEGORY_LABELS[item.itemCategory] }}
              </span>
            </div>
            <span class="amount">{{ formatAmount(item.totalAmount) }}</span>
          </div>

          <div class="order-route" style="margin-top: 8px">
            {{ item.pickupDistrict?.name }} → {{ item.deliveryDistrict?.name }}
          </div>
          <p class="order-desc">{{ item.itemDescription }}</p>

          <dl class="meta-grid">
            <div>
              <dt>模拟距离</dt>
              <dd>{{ item.distanceKm }} km</dd>
            </div>
            <div>
              <dt>重量</dt>
              <dd>{{ formatWeight(item.weightKg) }}</dd>
            </div>
            <div>
              <dt>预约取件</dt>
              <dd>{{ item.expectedPickupTime || '尽快取件' }}</dd>
            </div>
            <div>
              <dt>下单时间</dt>
              <dd>{{ item.createdAt }}</dd>
            </div>
          </dl>

          <div class="btn-row" style="margin-top: 14px">
            <button
              class="btn btn-primary"
              type="button"
              :disabled="grabbingId === item.id"
              @click="grab(item)"
            >
              {{ grabbingId === item.id ? '抢单中…' : '抢单' }}
            </button>
          </div>
        </article>
      </div>

      <PaginationBar
        :page="page"
        :total-pages="totalPages"
        :range-text="rangeText"
        :loading="loading"
        @change="goPage"
      />
    </template>
  </div>
</template>
