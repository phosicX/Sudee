<script setup>
import {
  ITEM_CATEGORY_LABELS,
  formatAmount,
  formatWeight,
} from '@/utils/format'

defineProps({
  order: { type: Object, required: true },
})
</script>

<template>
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
</template>
