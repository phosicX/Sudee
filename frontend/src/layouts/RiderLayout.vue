<script setup>
import { computed } from 'vue'

import AppLayout from '@/layouts/AppLayout.vue'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()

const nav = computed(() => {
  const items = [{ to: '/rider', label: '工作台', match: ['rider-home'] }]
  if (auth.isApprovedRider) {
    items.push(
      { to: '/rider/hall', label: '订单大厅', match: ['rider-hall'] },
      {
        to: '/rider/orders',
        label: '我的配送',
        match: ['rider-orders', 'rider-order-detail'],
      },
    )
  }
  return items
})
</script>

<template>
  <AppLayout :nav="nav">
    <RouterView />
  </AppLayout>
</template>
