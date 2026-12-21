<script setup>
defineProps({
  title: { type: String, default: '功能建设中' },
  description: { type: String, default: '' },
})
</script>

<template>
  <div>
    <div class="page-header">
      <div>
        <h1 class="page-title">{{ title }}</h1>
        <p v-if="description" class="page-subtitle">{{ description }}</p>
      </div>
    </div>
    <section class="card">
      <div class="empty">
        <div class="empty-title">{{ title }}</div>
        <p>该页面将在后续迭代中接入，当前已完成路由与权限守卫。</p>
      </div>
    </section>
  </div>
</template>
