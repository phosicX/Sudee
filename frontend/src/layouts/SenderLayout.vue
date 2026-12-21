<script setup>
import AppLayout from '@/layouts/AppLayout.vue'

const nav = [
  { to: '/sender', label: '工作台', match: ['sender-home'] },
  { to: '/sender/orders/new', label: '发起寄件', match: ['sender-order-new'] },
  {
    to: '/sender/orders',
    label: '我的订单',
    match: ['sender-orders', 'sender-order-detail'],
  },
]
</script>

<template>
  <AppLayout :nav="nav">
    <RouterView />
  </AppLayout>
</template>
