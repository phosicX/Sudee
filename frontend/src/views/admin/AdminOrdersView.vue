<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'

import { adminApi } from '@/api/admin'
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
      adminApi.listOrders({
        ...params,
        ...(status.value ? { status: status.value } : {}),
      }),
    { errorMessage: '订单列表加载失败' },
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
        <h1 class="page-title">订单管理</h1>
        <p class="page-subtitle">
          查看全部订单并筛选状态；取消未完成订单请进入订单详情填写原因。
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

    <section class="card">
      <div
        class="btn-row"
        style="justify-content: space-between; align-items: flex-end; margin-bottom: 14px"
      >
        <div class="field" style="flex: 1 1 190px; max-width: 260px">
          <label for="admin-order-status-filter">订单状态</label>
          <select
            id="admin-order-status-filter"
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
      </div>

      <p v-if="loading" class="muted">订单列表加载中…</p>
      <div v-else-if="error" class="alert alert-error" role="alert">
        {{ error }}
        <button class="btn btn-secondary btn-sm" type="button" @click="load">
          重试
        </button>
      </div>
      <div v-else-if="items.length === 0" class="empty">
        <div class="empty-title">暂无符合条件的订单</div>
        <p>可以调整订单状态筛选，或稍后刷新。</p>
      </div>
      <template v-else>
        <div class="list">
          <article v-for="order in items" :key="order.id" class="card">
            <div class="user-card-head">
              <div class="order-card-top">
                <span class="order-id">#{{ order.id }}</span>
                <StatusBadge kind="order" :value="order.status" />
                <StatusBadge kind="payment" :value="order.paymentStatus" />
              </div>
              <span class="amount">{{ formatAmount(order.totalAmount) }}</span>
            </div>
            <div class="order-route" style="margin-top: 8px">
              {{ order.pickupDistrict?.name }} → {{ order.deliveryDistrict?.name }}
            </div>
            <div class="order-desc">
              {{ ITEM_CATEGORY_LABELS[order.itemCategory] }} ·
              {{ order.itemDescription }}
            </div>
            <dl class="meta-grid">
              <div>
                <dt>寄件人</dt>
                <dd>{{ order.senderNickname }}（{{ order.senderPhone }}）</dd>
              </div>
              <div>
                <dt>骑手</dt>
                <dd>
                  {{ order.riderNickname || '未接单' }}
                  <template v-if="order.riderPhone">
                    （{{ order.riderPhone }}）
                  </template>
                </dd>
              </div>
              <div>
                <dt>下单时间</dt>
                <dd>{{ order.createdAt }}</dd>
              </div>
              <div>
                <dt>接单时间</dt>
                <dd>{{ order.acceptedAt || '—' }}</dd>
              </div>
            </dl>
            <div class="btn-row" style="margin-top: 12px">
              <RouterLink
                class="btn btn-secondary btn-sm"
                :to="{ name: 'admin-order-detail', params: { id: order.id } }"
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
