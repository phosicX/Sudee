<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'

import { ordersApi } from '@/api/orders'
import PaginationBar from '@/components/PaginationBar.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import { usePagedList } from '@/composables/usePagedList'
import {
  ITEM_CATEGORY_LABELS,
  ORDER_STATUS_OPTIONS,
  formatAmount,
} from '@/utils/format'

const route = useRoute()

const initialStatus = ORDER_STATUS_OPTIONS.some(
  (option) => option.value === route.query.status,
)
  ? route.query.status
  : ''

const status = ref(initialStatus)
const { items, page, loading, error, totalPages, rangeText, load, goPage, reloadFromFirstPage } =
  usePagedList(
    (params) =>
      ordersApi.list({
        ...params,
        ...(status.value ? { status: status.value } : {}),
      }),
    { errorMessage: '配送订单加载失败' },
  )

function onFilterChange() {
  reloadFromFirstPage()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <h1 class="page-title">我的配送</h1>
        <p class="page-subtitle">查看已抢到的订单，并完成取件与送达。</p>
      </div>
      <RouterLink class="btn btn-primary" :to="{ name: 'rider-hall' }">
        去订单大厅
      </RouterLink>
    </div>

    <section class="card">
      <div
        class="btn-row"
        style="justify-content: space-between; align-items: flex-end; margin-bottom: 14px"
      >
        <div class="field" style="flex: 1 1 190px; max-width: 260px">
          <label for="rider-order-status-filter">订单状态</label>
          <select
            id="rider-order-status-filter"
            v-model="status"
            class="select"
            @change="onFilterChange"
          >
            <option value="">全部状态</option>
            <option
              v-for="option in ORDER_STATUS_OPTIONS"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </option>
          </select>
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

      <p v-if="loading" class="muted">配送订单加载中…</p>
      <div v-else-if="error" class="alert alert-error" role="alert">
        {{ error }}
        <button class="btn btn-secondary btn-sm" type="button" @click="load">
          重试
        </button>
      </div>
      <div v-else-if="items.length === 0" class="empty">
        <div class="empty-title">暂无配送订单</div>
        <p>去订单大厅抢一单，开始你的第一笔配送。</p>
        <RouterLink
          class="btn btn-primary"
          style="margin-top: 14px"
          :to="{ name: 'rider-hall' }"
        >
          去订单大厅
        </RouterLink>
      </div>
      <template v-else>
        <div class="list">
          <article v-for="order in items" :key="order.id" class="order-card">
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
              <div class="muted small">接单时间 {{ order.acceptedAt || '—' }}</div>
            </div>
            <div class="order-card-side">
              <span class="amount">{{ formatAmount(order.totalAmount) }}</span>
              <RouterLink
                class="btn btn-secondary btn-sm"
                :to="{ name: 'rider-order-detail', params: { id: order.id } }"
              >
                查看详情
              </RouterLink>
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
    </section>
  </div>
</template>
