<script setup>
defineProps({
  order: { type: Object, required: true },
})
</script>

<template>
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
      暂未有骑手接单{{ order.status === 'WAITING_RIDER' ? '，请耐心等待' : '' }}。
    </p>
  </section>
</template>
