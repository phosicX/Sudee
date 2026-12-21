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
  usePagedList((params) =>
    ordersApi.list({
      ...params,
      ...(status.value ? { status: status.value } : {}),
    }),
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
        <h1 class="page-title">我的订单</h1>
        <p class="page-subtitle">查看订单状态、支付、取消与确认签收。</p>
      </div>
      <RouterLink class="btn btn-primary" :to="{ name: 'sender-order-new' }">
        发起寄件
      </RouterLink>
    </div>

    <section class="card">
      <div
        class="btn-row"
        style="justify-content: space-between; align-items: flex-end; margin-bottom: 14px"
      >
        <div class="field" style="flex: 1 1 190px; max-width: 260px">
          <label for="order-status-filter">订单状态</label>
          <select
            id="order-status-filter"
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

      <p v-if="loading" class="muted">订单加载中…</p>
      <div v-else-if="error" class="alert alert-error">
        {{ error }}
        <button class="btn btn-secondary btn-sm" type="button" @click="load">
          重试
        </button>
      </div>
      <div v-else-if="items.length === 0" class="empty">
        <div class="empty-title">暂无符合条件的订单</div>
        <p>可以调整筛选条件，或发起一笔新的寄件。</p>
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
