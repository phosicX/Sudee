<script setup>
import AppLayout from '@/layouts/AppLayout.vue'

const nav = [{ to: '/admin', label: '工作台', match: ['admin-home'] }]
</script>

<template>
  <AppLayout :nav="nav">
    <RouterView />
  </AppLayout>
</template>
