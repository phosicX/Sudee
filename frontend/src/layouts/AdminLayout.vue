<script setup>
import AppLayout from '@/layouts/AppLayout.vue'

const nav = [
  { to: '/admin', label: '统计看板', match: ['admin-home'] },
  { to: '/admin/riders', label: '骑手审核', match: ['admin-riders'] },
  { to: '/admin/users', label: '用户管理', match: ['admin-users'] },
  {
    to: '/admin/orders',
    label: '订单管理',
    match: ['admin-orders', 'admin-order-detail'],
  },
]
</script>

<template>
  <AppLayout :nav="nav">
    <RouterView />
  </AppLayout>
</template>
