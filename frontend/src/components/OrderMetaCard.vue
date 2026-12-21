<script setup>
defineProps({
  order: { type: Object, required: true },
})
</script>

<template>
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
      <template v-if="order.cancelledBy">
        <dt>取消操作人</dt>
        <dd>账号 #{{ order.cancelledBy }}</dd>
      </template>
    </dl>
  </section>
</template>
